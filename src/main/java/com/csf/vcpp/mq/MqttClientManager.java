package com.csf.vcpp.mq;

import com.csf.vcpp.config.AppConfig;
import lombok.extern.slf4j.Slf4j;
import org.eclipse.paho.mqttv5.client.IMqttMessageListener;
import org.eclipse.paho.mqttv5.client.IMqttToken;
import org.eclipse.paho.mqttv5.client.MqttActionListener;
import org.eclipse.paho.mqttv5.client.MqttAsyncClient;
import org.eclipse.paho.mqttv5.client.MqttCallback;
import org.eclipse.paho.mqttv5.client.MqttConnectionOptions;
import org.eclipse.paho.mqttv5.client.MqttDisconnectResponse;
import org.eclipse.paho.mqttv5.client.persist.MemoryPersistence;
import org.eclipse.paho.mqttv5.common.MqttException;
import org.eclipse.paho.mqttv5.common.MqttMessage;
import org.eclipse.paho.mqttv5.common.MqttSubscription;
import org.eclipse.paho.mqttv5.common.packet.MqttProperties;
import org.springframework.beans.factory.DisposableBean;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.SmartLifecycle;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;

import java.nio.charset.StandardCharsets;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

/**
 * vcpp 侧 MQTT 传输客户端（EMQX / MQTT 5）：连接、自动重连、订阅注册、发布、手动 ack 与退出资源销毁。
 * <ul>
 *   <li>clientId 格式：{@code {client-id-prefix}-{vcpp.id}}，默认前缀 {@code vcpp}；</li>
 *   <li>仅在 {@code vcpp.transfer.type=mqtt} 时生效，与 RabbitMQ 传输互斥；</li>
 *   <li>实例退出时取消重连、断开连接（可按配置清理 broker 会话/订阅）并关闭客户端。</li>
 * </ul>
 */
@Slf4j
@Component
@ConditionalOnProperty(name = "vcpp.transfer.type", havingValue = "mqtt")
public class MqttClientManager implements SmartLifecycle, InitializingBean, DisposableBean {

	@FunctionalInterface
	interface ClientFactory {
		MqttAsyncClient create(String serverUri, String clientId) throws MqttException;
	}

	private final VcppMqProperties properties;
	private final String clientId;
	private final ClientFactory clientFactory;
	private final Map<String, Subscription> subscriptions = new ConcurrentHashMap<>();
	private final AtomicBoolean running = new AtomicBoolean(false);
	private final AtomicBoolean stopped = new AtomicBoolean(false);

	private volatile MqttAsyncClient client;
	private volatile ScheduledExecutorService scheduler;
	private volatile ScheduledFuture<?> reconnectFuture;
	private volatile boolean stopping;
	private volatile boolean connected;
	private volatile boolean connecting;

	@Autowired
	public MqttClientManager(VcppMqProperties properties, AppConfig appConfig) {
		this(properties,
			properties.getMqtt().getClientIdPrefix() + "-" + appConfig.getId(),
			(uri, id) -> new MqttAsyncClient(uri, id, new MemoryPersistence()));
	}

	MqttClientManager(VcppMqProperties properties, String clientId, ClientFactory clientFactory) {
		this.properties = properties;
		this.clientId = clientId;
		this.clientFactory = clientFactory;
	}

	public String getClientId() {
		return clientId;
	}

	@Override
	public void afterPropertiesSet() {
		log.info("【vcpp】MQTT 客户端配置: clientId={}, url={}, topicPrefix={}, clientIdPrefix={}",
			clientId, properties.getMqtt().getUrl(), properties.getMqtt().getTopicPrefix(),
			properties.getMqtt().getClientIdPrefix());
	}

	/**
	 * 注册订阅 topic；连接建立或重连后自动重新订阅。
	 */
	public void registerSubscription(String topic, int qos, IMqttMessageListener listener) {
		Subscription subscription = new Subscription(topic, qos, listener);
		subscriptions.put(topic, subscription);
		if (client != null && client.isConnected()) {
			subscribe(subscription);
		}
	}

	/**
	 * 发布消息；未连接或发布异常只记录日志，不影响设备侧流程。
	 */
	public void publish(String topic, byte[] payload, int qos, long messageExpirySeconds) {
		MqttAsyncClient c = client;
		if (c == null || stopping || !c.isConnected()) {
			log.warn("【vcpp】MQTT 未连接，丢弃发布消息: topic={}, payload={}", topic, new String(payload, StandardCharsets.UTF_8));
			return;
		}
		try {
			MqttMessage message = new MqttMessage(payload);
			message.setQos(qos);
			message.setRetained(false);
			MqttProperties props = new MqttProperties();
			props.setContentType("application/json");
			props.setPayloadFormat(true);
			if (messageExpirySeconds > 0) {
				props.setMessageExpiryInterval(messageExpirySeconds);
			}
			message.setProperties(props);
			c.publish(topic, message, null, new MqttActionListener() {
				@Override
				public void onSuccess(IMqttToken token) {
					// 发布成功无需处理
				}

				@Override
				public void onFailure(IMqttToken token, Throwable exception) {
					log.warn("【vcpp】MQTT 发布失败: topic={}", topic, exception);
				}
			});
		} catch (Exception e) {
			log.warn("【vcpp】MQTT 发布异常: topic={}", topic, e);
		}
	}

	@Override
	public void start() {
		if (!running.compareAndSet(false, true)) {
			return;
		}
		stopped.set(false);
		stopping = false;
		connected = false;
		connecting = false;
		createScheduler();
		connectOrCreate();
	}

	private void createScheduler() {
		shutdownScheduler();
		scheduler = Executors.newSingleThreadScheduledExecutor(r -> {
			Thread thread = new Thread(r, "vcpp-mqtt-reconnect");
			thread.setDaemon(true);
			return thread;
		});
	}

	private void connectOrCreate() {
		if (!running.get() || stopping || connecting) {
			return;
		}
		connecting = true;
		try {
			MqttAsyncClient c = client;
			if (c == null) {
				c = clientFactory.create(properties.getMqtt().getUrl(), clientId);
				c.setCallback(new ClientCallback());
				c.setManualAcks(true);
				client = c;
			}
			if (c.isConnected()) {
				connecting = false;
				resubscribeAll();
				return;
			}
			c.connect(buildOptions(), null, new MqttActionListener() {
				@Override
				public void onSuccess(IMqttToken token) {
					connecting = false;
				}

				@Override
				public void onFailure(IMqttToken token, Throwable exception) {
					connecting = false;
					log.error("【vcpp】MQTT 连接失败: clientId={}, url={}", clientId, properties.getMqtt().getUrl(), exception);
					scheduleReconnect();
				}
			});
		} catch (Exception e) {
			connecting = false;
			log.error("【vcpp】MQTT 客户端初始化/连接失败: clientId={}, url={}", clientId, properties.getMqtt().getUrl(), e);
			scheduleReconnect();
		}
	}

	private MqttConnectionOptions buildOptions() {
		VcppMqProperties.Mqtt cfg = properties.getMqtt();
		MqttConnectionOptions options = new MqttConnectionOptions();
		options.setCleanStart(cfg.isCleanStart());
		options.setSessionExpiryInterval(cfg.isCleanStart() ? 0L : cfg.getSessionExpirySeconds());
		options.setKeepAliveInterval(Math.max(5, cfg.getKeepAlive()));
		options.setConnectionTimeout(Math.max(1, cfg.getConnectionTimeout()));
		options.setAutomaticReconnect(true);
		options.setAutomaticReconnectDelay(1, 60);
		if (StringUtils.hasText(cfg.getUsername())) {
			options.setUserName(cfg.getUsername());
		}
		if (StringUtils.hasText(cfg.getPassword())) {
			options.setPassword(cfg.getPassword().getBytes(StandardCharsets.UTF_8));
		}
		return options;
	}

	private void scheduleReconnect() {
		if (!running.get() || stopping) {
			return;
		}
		synchronized (this) {
			if (reconnectFuture != null && !reconnectFuture.isDone()) {
				return;
			}
			ScheduledExecutorService s = scheduler;
			if (s == null || s.isShutdown()) {
				return;
			}
			long delay = Math.max(1L, properties.getMqtt().getReconnectDelaySeconds());
			reconnectFuture = s.schedule(this::connectOrCreate, delay, TimeUnit.SECONDS);
		}
	}

	private void cancelReconnect() {
		synchronized (this) {
			if (reconnectFuture != null) {
				reconnectFuture.cancel(false);
				reconnectFuture = null;
			}
		}
	}

	private void resubscribeAll() {
		MqttAsyncClient c = client;
		if (c == null || stopping || !c.isConnected()) {
			return;
		}
		for (Subscription subscription : subscriptions.values()) {
			subscribe(subscription);
		}
	}

	private void subscribe(Subscription subscription) {
		MqttAsyncClient c = client;
		if (c == null || stopping) {
			return;
		}
		try {
			c.subscribe(new MqttSubscription(subscription.topic(), subscription.qos()),
				(topic, message) -> handleMessage(subscription, message));
			log.info("【vcpp】MQTT 订阅成功: topic={}, qos={}", subscription.topic(), subscription.qos());
		} catch (Exception e) {
			log.error("【vcpp】MQTT 订阅失败: topic={}", subscription.topic(), e);
		}
	}

	private void handleMessage(Subscription subscription, MqttMessage message) {
		if (stopping) {
			return;
		}
		try {
			subscription.listener().messageArrived(subscription.topic(), message);
		} catch (Exception e) {
			log.error("【vcpp】MQTT 消息处理失败: topic={}", subscription.topic(), e);
		} finally {
			ack(message);
		}
	}

	private void ack(MqttMessage message) {
		MqttAsyncClient c = client;
		if (c == null) {
			return;
		}
		try {
			c.messageArrivedComplete(message.getId(), message.getQos());
		} catch (Exception e) {
			log.warn("【vcpp】MQTT 手动 ack 失败: messageId={}", message.getId(), e);
		}
	}

	@Override
	public void stop() {
		shutdown();
	}

	@Override
	public void stop(Runnable callback) {
		try {
			shutdown();
		} finally {
			callback.run();
		}
	}

	@Override
	public void destroy() {
		shutdown();
	}

	private void shutdown() {
		if (!stopped.compareAndSet(false, true)) {
			return;
		}
		boolean wasRunning = running.getAndSet(false);
		stopping = true;
		connecting = false;
		connected = false;
		cancelReconnect();
		shutdownScheduler();
		MqttAsyncClient c = client;
		client = null;
		if (c != null) {
			try {
				if (c.isConnected()) {
					MqttProperties props = new MqttProperties();
					if (properties.getMqtt().isClearSessionOnShutdown()) {
						props.setSessionExpiryInterval(0L);
					}
					long timeoutMs = Math.max(1, properties.getMqtt().getConnectionTimeout()) * 1000L;
					IMqttToken token = c.disconnect(timeoutMs, null, null, 0, props);
					if (token != null) {
						token.waitForCompletion(timeoutMs);
					}
				}
			} catch (Exception e) {
				log.warn("【vcpp】MQTT disconnect 失败: clientId={}", clientId, e);
			}
			try {
				c.close();
			} catch (Exception e) {
				log.warn("【vcpp】MQTT close 失败: clientId={}", clientId, e);
			}
		}
		if (wasRunning) {
			log.info("【vcpp】MQTT 客户端已退出并释放资源: clientId={}", clientId);
		}
	}

	private void shutdownScheduler() {
		ScheduledExecutorService s = scheduler;
		scheduler = null;
		if (s != null) {
			s.shutdownNow();
		}
	}

	@Override
	public boolean isRunning() {
		return running.get();
	}

	@Override
	public boolean isAutoStartup() {
		return properties.getMqtt().isAutoStartup();
	}

	private final class ClientCallback implements MqttCallback {

		@Override
		public void disconnected(MqttDisconnectResponse response) {
			connected = false;
			connecting = false;
			if (!stopping) {
				log.warn("【vcpp】MQTT 连接断开: clientId={}, reason={}", clientId, response == null ? null : response.getReasonString());
			}
		}

		@Override
		public void mqttErrorOccurred(MqttException exception) {
			if (!stopping) {
				log.warn("【vcpp】MQTT 错误: clientId={}", clientId, exception);
			}
		}

		@Override
		public void messageArrived(String topic, MqttMessage message) {
			// 订阅时已通过 IMqttMessageListener 绑定具体处理逻辑
		}

		@Override
		public void deliveryComplete(IMqttToken token) {
			// 发布完成无需处理
		}

		@Override
		public void connectComplete(boolean reconnect, String serverURI) {
			connected = true;
			connecting = false;
			cancelReconnect();
			if (!stopping) {
				log.info("【vcpp】MQTT 连接成功: clientId={}, serverURI={}, reconnect={}", clientId, serverURI, reconnect);
				resubscribeAll();
			}
		}

		@Override
		public void authPacketArrived(int reasonCode, MqttProperties properties) {
			// 未启用增强认证
		}
	}

	private record Subscription(String topic, int qos, IMqttMessageListener listener) {
	}
}
