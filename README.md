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

## RabbitMQ 消息通信

vcpp 自身声明三个 fanout 交换机与实例消费队列（无路由键），消息体统一为 JSON 字符串，`eventTime` 为消息事件时间；上行消息中 `event` 为协议无关的平台业务事件标识（`START_CHARGE_RESULT`/`HANDSHAKE`/`PARAM_CONFIG`/`BMS_DEMAND`/`BMS_STATUS`/`BMS_STOP`/`REAL_TIME_DATA`/`TRADE_BILL`），`rawEvent` 保留原始协议帧名，`protocol` 区分来源协议，平台按 `event` 处理/落库：

| 交换机 | 方向 | vcpp 声明的队列 | 说明 |
| --- | --- | --- | --- |
| `vcpp.cmd` | ⬇️ 消费 | `vcpp.queue.{id}` | 接收下发指令；每个实例各自绑定一个队列，同一条消息每个实例消费一遍。持久化 + `autoDelete=true`（RabbitMQ 4.x 已禁止非持久化非独占队列）+ `x-expires=300000`（无消费者 5 分钟删除）+ `x-message-ttl=30000`（指令 30 秒过期），实例下线不留孤儿队列与积压消息 |
| `vcpp.data` | ⬆️ 发布 | — | 充电实时数据 / 运营信息，由接入方自行声明队列绑定消费 |
| `vcpp.order` | ⬆️ 发布 | — | 交易记录，由接入方自行声明队列绑定消费 |

> 下行指令 `CmdMsg` 格式：`{protocol: ykc, versionLabel: V18, cmdType: CmdType, deviceNo: 桩号, data: 业务数据, eventTime: 事件时间}`；`id` 为实例唯一标识，K8s StatefulSet 下取 Pod 序号，非 K8s 下取 `vcpp.id`（默认 `VCPP_ID` 或 0）。

## 兼容性处理

> 不同厂商主板不一定严格按照标准协议实现 不兼容的地方额外定义 ProtocolCmd.protocols 单独处理
