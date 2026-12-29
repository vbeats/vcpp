package com.csf.vcpp.config;

import lombok.Getter;
import lombok.Setter;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.InitializingBean;
import org.springframework.boot.context.properties.ConfigurationProperties;
import org.springframework.context.annotation.Configuration;
import org.springframework.util.StringUtils;

import java.net.InetAddress;
import java.net.UnknownHostException;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

@Slf4j
@Configuration
@Getter
@Setter
@ConfigurationProperties(prefix = "vcpp")
public class AppConfig implements InitializingBean {

	/**
	 * 实例唯一 ID，用于多实例部署时区分实例（如 MQ 队列名 xxx.queue.{id}）。
	 * <p>
	 * 取值优先级：
	 * <ol>
	 *   <li>K8s StatefulSet Pod 序号（hostname 末尾数字，如 vcpp-0 -> 0）；</li>
	 *   <li>配置文件 vcpp.id（application.yml 默认取环境变量 VCPP_ID，缺省 0）；</li>
	 *   <li>环境变量 VCPP_ID；</li>
	 *   <li>默认 0。</li>
	 * </ol>
	 */
	private Integer id;

	private String api;  // api接口地址

	private Integer ykc15Port; // ykc1.5 监听端口
	private Integer ykc16Port; // ykc1.6 监听端口
	private Integer ykc17Port; // ykc1.7 监听端口
	private Integer ykc18Port; // ykc1.8 监听端口
	private Integer ykc21Port; // ykc2.1 监听端口

	/**
	 * 计费模型默认费率段数：4 = 尖峰平谷，5 = 尖峰平谷深谷
	 */
	private Integer ykcBillingSectionCount = 4;

	/**
	 * 读空闲判定离线秒数
	 */
	private Integer ykcReaderIdleSeconds = 30;

	/**
	 * 写空闲判定离线秒数（平台持续未向桩下发任何数据，说明桩未上送心跳等需应答的帧）
	 */
	private Integer ykcWriterIdleSeconds = 30;

	/**
	 * 预期同时在线的充电桩数量，仅用于设置「桩号 -> Channel」映射的初始容量。
	 * <p>
	 * 设置过大不会提升性能，只会白白常驻一张空表（例如 100 万 -> 8 MB 数组）；
	 * 设置过小也没有问题：ConcurrentHashMap 的扩容是多线程协作迁移，成本分摊到插入线程，
	 * 不会 stop-the-world。默认 65536（约 0.5 MB 表）。
	 * </p>
	 */
	private Integer ykcExpectedDevices = 65536;

	private static final String ENV_KUBERNETES_SERVICE_HOST = "KUBERNETES_SERVICE_HOST";
	private static final String ENV_HOSTNAME = "HOSTNAME";
	private static final String ENV_INSTANCE_ID = "VCPP_ID";
	private static final Pattern STATEFULSET_POD = Pattern.compile(".*-(\\d+)$");

	@Override
	public void afterPropertiesSet() {
		Integer podOrdinal = resolveStatefulSetOrdinal();
		if (podOrdinal != null) {
			id = podOrdinal;
			log.info("【vcpp】实例 ID: {} (来源: K8s StatefulSet Pod 序号)", id);
			return;
		}
		if (id == null) {
			String env = System.getenv(ENV_INSTANCE_ID);
			id = StringUtils.hasText(env) ? Integer.parseInt(env.trim()) : 0;
			log.info("【vcpp】实例 ID: {} (来源: {})", id, StringUtils.hasText(env) ? "环境变量 " + ENV_INSTANCE_ID : "默认值");
			return;
		}
		log.info("【vcpp】实例 ID: {} (来源: 配置文件)", id);
	}

	/**
	 * 从 K8s StatefulSet Pod 主机名末尾解析序号，非 K8s 环境返回 null
	 */
	private Integer resolveStatefulSetOrdinal() {
		if (!StringUtils.hasText(System.getenv(ENV_KUBERNETES_SERVICE_HOST))) {
			return null;
		}
		String hostname = System.getenv(ENV_HOSTNAME);
		if (!StringUtils.hasText(hostname)) {
			try {
				hostname = InetAddress.getLocalHost().getHostName();
			} catch (UnknownHostException e) {
				return null;
			}
		}
		return parsePodOrdinal(hostname);
	}

	static Integer parsePodOrdinal(String hostname) {
		if (!StringUtils.hasText(hostname)) {
			return null;
		}
		Matcher matcher = STATEFULSET_POD.matcher(hostname);
		if (!matcher.matches()) {
			return null;
		}
		try {
			return Integer.valueOf(matcher.group(1));
		} catch (NumberFormatException e) {
			log.warn("【vcpp】Pod 序号超出整数范围, hostname: {}", hostname);
			return null;
		}
	}
}
