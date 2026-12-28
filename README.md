## vcpp

充电桩 边缘设备服务

- [ ] 云快充 1.5 ~ 2.x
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

桩上送 `0x01` 登录帧后，vcpp 调用平台 HTTP 接口校验（地址由 `vcpp.api` 配置）：

```
POST {vcpp.api}/vcpp/device/login
请求体: {deviceNo, pileType, gunCount, protocolVersion, mcuVersion, netType, sim, supplier}
响应:   {code: 200, success: true, data: {baseApi: "https://vcpp.qfton.com"}}
```

- 平台按 `deviceNo` 查桩并校验 `status=1`（禁用桩拒绝登录），通过后回写桩上报信息，并返回电站配置的 `baseApi`（二维码 base uri）。
- 登录成功：绑定 `桩号 -> Channel`，下发对时与二维码前缀 `baseApi?No=<14位桩号>`，桩侧再拼 2 位枪号。
- 登录失败：先回 `0x01` 登录失败应答，再断开 TCP 连接。

## 价格模型

```
BillingSection : 有序集合 (尖峰平谷 或 自由定价 顺序)

BillingModel: 48时段对应电价, 起止时间 + BillingSection集合对应索引
```

## 平台端消息通信 RabbitMQ

主题交换机 `vcpp.exchange`：

- 平台⬇️指令：队列 `vcpp.cmd`

  > 下行指令: {protocol:ykc, versionLabel:V18, cmdType: CmdType, deviceNo:桩号, data: 业务数据}

- 设备⬆️状态 / 一般数据：路由键 `vcpp.data/{充电桩号}`
- 设备⬆️登录 / 电价 ... ack等信息：路由键 `vcpp.ops/{充电桩号}`
- 设备⬆️订单：路由键 `vcpp.trade/{充电桩号}`

## 兼容性处理

> 不同厂商主板不一定严格按照标准协议实现 不兼容的地方额外定义 ProtocolCmd.protocols 单独处理
