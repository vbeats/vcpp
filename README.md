## vcpp

充电桩 边缘设备服务

- [x] 云快充 1.5 ~ 2.x
- [ ] OCPP 1.6 ~ 2.x

## 架构

![vcpp 云快充接入架构](./doc/vcpp-architecture.svg)

## 端口

```
web 服务端口：10086

tcp 服务端口:

云快充: 1.4 - 淘汰
云快充: 1.5 - 9847
云快充: 1.6 - 9848
云快充: 1.7 - 9849
云快充: 1.8 - 9850
云快充: 2.1 - 9851
```

## 桩号

云快充: 14位长整数

## 登录接口

桩上送 `0x01` 登录帧后，vcpp 调用使用方提供的 HTTP 登录接口校验（地址由 `vcpp.api` 配置）：

```
POST {vcpp.api}/vcpp/device/login
请求体: {deviceNo, pileType, gunCount, protocolVersion, mcuVersion, netType, sim, supplier}
响应:   {code: 200, success: true, data: {baseApi: "<二维码 base uri>", qrCodeMode: 1}}
```

- 使用方按 `deviceNo` 校验设备并返回 `baseApi`（二维码 base uri）与 `qrCodeMode`（下发二维码模式，云快充 1.5 补充协议二维码格式：0 仅桩号；1 带枪号），登录校验逻辑由使用方自行实现。
- 登录成功：绑定 `桩号 -> Channel`，下发对时与二维码前缀 `baseApi?No=`（0xF0 格式取 `qrCodeMode`，未返回默认 1），桩侧按格式补 14 位桩编号或 14 位桩编号+2 位枪编号，即 `No=桩号+枪号`。
- 登录失败：先回 `0x01` 登录失败应答，再断开 TCP 连接。

## 价格模型

```
BillingSection : 有序集合 (尖峰平谷 或 自由定价 顺序)

BillingModel: 48时段对应电价, 起止时间 + BillingSection集合对应索引
```

## 消息通信（none / RabbitMQ / MQTT 三选一）

传输方式由 `vcpp.transfer.type` 决定：`none`（默认，离线运行）、`rabbit` 或 `mqtt`，三选一互斥（未知值启动失败）。

| `vcpp.transfer.type` | 行为 |
| --- | --- |
| `none`（默认） | 离线运行：不注册任何 MQ 传输实现，不对外发送数据（`vcpp.data` / `vcpp.order` 无输出），也不接收平台下发指令（`vcpp.cmd` 无消费者）；设备 TCP 接入与协议处理正常 |
| `rabbit` | 启用 RabbitMQ 拓扑、指令监听器与上行发布器 |
| `mqtt` | 启用 Paho MQTT 5 客户端，订阅/发布对应 topic |

公共解析/消息构造在传输无关层（`PlatformCmdDispatcher`、`UpstreamMessageFactory`），RabbitMQ 与 MQTT 只做传输适配与手动 ack。

### RabbitMQ

vcpp 自身声明三个 fanout 交换机与实例消费队列（无路由键），消息体统一为 JSON 字符串，`eventTime` 为消息事件时间；上行消息中 `event` 为协议无关的平台业务事件标识（完整定义见 `UpstreamEvent`，业务事件含 `START_CHARGE_REQUEST`/`START_CHARGE_RESULT`/`STOP_CHARGE_RESULT`/`CHARGE_FINISH`/`HANDSHAKE`/`PARAM_CONFIG`/`BMS_DEMAND`/`BMS_STATUS`/`BMS_STOP`/`MOTOR_STOP`/`CHARGE_ERROR`/`REAL_TIME_DATA`/`TRADE_BILL`，以及计费模型、对时、参数/二维码设置、卡操作、设备故障、远程重启等运维事件），`rawEvent` 保留原始协议帧名，`protocol` 区分来源协议，平台按 `event` 处理/落库（登录、心跳为连接级报文不上送 MQ）：

| 交换机 | 方向 | vcpp 声明的队列 | 说明 |
| --- | --- | --- | --- |
| `vcpp.cmd` | ⬇️ 消费 | `vcpp.queue.{id}` | 接收下发指令；每个实例各自绑定一个队列，同一条消息每个实例消费一遍。持久化 + `autoDelete=true`（RabbitMQ 4.x 已禁止非持久化非独占队列）+ `x-message-ttl=30000`（指令 30 秒过期）；不设置 `x-expires`（队列空闲属正常情况，避免误删），仅实例下线（无消费者）后由 autoDelete 删除队列，不留孤儿队列与积压消息 |
| `vcpp.data` | ⬆️ 发布 | — | 充电实时数据 / 运营信息，由接入方自行声明队列绑定消费 |
| `vcpp.order` | ⬆️ 发布 | — | 交易记录，由接入方自行声明队列绑定消费 |

> 下行指令 `CmdMsg` 格式：`{protocol: ykc, versionLabel: V18, cmdType: CmdType, deviceNo: 桩号, data: 业务数据, eventTime: 事件时间}`；`id` 为实例唯一标识，K8s StatefulSet 下取 Pod 序号，非 K8s 下取 `vcpp.id`（默认 `VCPP_ID` 或 0）。

> 上行消息 `UpstreamDataMsg` 格式：`{event, rawEvent, eventTime, deviceNo, gunNo, protocol, versionLabel, data}`（`dataType` 为预留字段，暂不填充）。`event` 为协议无关业务事件标识，`rawEvent` 为原始协议帧名（如 `REAL_TIME_DATA_UP`），`eventTime` 为消息事件时间，`gunNo` 为枪号（桩级数据为空），`protocol` 默认 `ykc`，`versionLabel` 为协议版本（`V15`~`V21`），`data` 为解析后的业务字段；实时数据/运营信息发布到 `vcpp.data`，交易记录（`event=TRADE_BILL`）发布到 `vcpp.order`：
>
> ```json
> {
>   "event": "REAL_TIME_DATA",
>   "rawEvent": "REAL_TIME_DATA_UP",
>   "eventTime": "2026-12-31 12:00:00.000",
>   "deviceNo": "37000100010001",
>   "gunNo": 1,
>   "protocol": "ykc",
>   "versionLabel": "V15",
>   "data": {}
> }
> ```

### MQTT（EMQX，MQTT 5）

`vcpp.transfer.type=mqtt` 时启用（Paho MQTT v5 客户端），与 RabbitMQ 互斥：

| Topic | 方向 | 发布方 | vcpp 行为 | 说明 |
| --- | --- | --- | --- | --- |
| `vcpp/cmd` | ⬇️ 消费 | vpay-pj | 每个 vcpp 实例以唯一 clientId 订阅 | 每个实例各自收到全量指令（等价 `vcpp.queue.{id}`）；QoS 1、手动 ack；发布方设置 30s 消息过期，订阅 `cleanStart=true`/会话过期 0，离线不积压旧指令 |
| `vcpp/data` | ⬆️ 发布 | vcpp | 实时数据/运维事件发布 | QoS 1、不设置消息过期（允许平台离线期间适当积压）；各平台实例订阅 `vcpp/data` 各自收到全量数据 |
| `vcpp/order` | ⬆️ 发布 | vcpp | 交易记录发布 | QoS 1、不设置消息过期（允许平台离线期间适当积压）；各平台实例以共享订阅 `$share/{order-shared-group}/vcpp/order` 竞争消费，每条交易记录只被一个平台实例处理 |

连接与实例参数：

| 配置项 | 默认值 | 说明 |
| --- | --- | --- |
| `vcpp.transfer.mqtt.url` | `tcp://127.0.0.1:1883` | EMQX/MQTT broker 地址 |
| `vcpp.transfer.mqtt.username` / `password` | 空 | 认证信息（可按部署环境用环境变量覆盖） |
| `vcpp.transfer.mqtt.qos` | `1` | 发布/订阅 QoS |
| `vcpp.transfer.mqtt.topic-prefix` | `vcpp` | Topic 前缀，最终为 `{prefix}/cmd|data|order` |
| `vcpp.transfer.mqtt.client-id-prefix` | `vcpp` | 两个服务统一前缀 |
| vcpp 实例 clientId | `vcpp-0` | 格式 `{client-id-prefix}-{vcpp.id}`（`vcpp.id` 规则同 RabbitMQ 实例 ID），重启保持不变 |
| `vcpp.transfer.mqtt.order-shared-group` | `vcpp-order` | 平台竞争消费 `vcpp/order` 的共享订阅组名 |
| `vcpp.transfer.mqtt.auto-startup` | `true` | 应用启动时是否自动连接 broker |
| `vcpp.transfer.mqtt.clear-session-on-shutdown` | `true` | 实例退出时是否清理 broker 会话与订阅 |

实例退出资源销毁：

| 步骤 | 行为 |
| --- | --- |
| 1 | 停止接收新消息，取消自动重连与定时任务 |
| 2 | 发送 `DISCONNECT`（`clear-session-on-shutdown=true` 时会话过期置 0，删除 broker 侧该 clientId 的会话与订阅） |
| 3 | 关闭并释放 Paho 客户端资源；`stop()`/`destroy()` 幂等，重复关闭不报错 |

消息体 JSON 与 RabbitMQ 完全一致（`CmdMsg` / `UpstreamDataMsg` 未变）。

## 兼容性处理

> 不同厂商主板不一定严格按照标准协议实现 不兼容的地方额外定义 ProtocolCmd.protocols 单独处理
