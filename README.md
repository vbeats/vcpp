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

## issue

> 云快充文档中多处样例报文数据长度与实际不符 , 按实际情况矫正

## 报文demo

[云快充](doc/云快充.md)
