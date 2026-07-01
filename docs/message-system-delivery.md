# 统一消息与通知中心（Messaging Center）— 交付文档

## 概述

构建全平台统一消息系统，支持站内信、WebSocket 实时通知，可扩展 APP Push / 邮件 / 短信。兼容财务中心、VIP 系统、佣金系统、风控系统、数据驾驶舱。

## 数据库设计

| 表名 | 说明 |
|------|------|
| `message_template` | 消息模板（支持 `{{username}}` 等变量） |
| `message` | 消息主表 |
| `message_user_status` | 用户消息状态（未读/已读/已删除） |
| `message_push_log` | 推送日志（INBOX/WEBSOCKET/PUSH…） |
| `message_broadcast_task` | 广播/批量发送任务 |

**SQL：** `deploy/mysql/init/17-init-message-system.sql`

## 消息类型

| 类型 | 说明 |
|------|------|
| SYSTEM | 系统公告 |
| FINANCE | 充值/提现 |
| BET | 下注/结算 |
| PROMOTION | 活动/奖励 |
| AGENT | 佣金 |
| VIP | 升级/礼金 |
| RISK | 风控/冻结 |

## 后端模块

**模块：** `sportbet-server/sportbet-message`

```
sportbet-message/
├── controller/
│   ├── AdminMessageController.java   → /api/admin/message/*
│   └── MessageController.java        → /api/message/*
├── service/
│   ├── MessageService.java
│   ├── MessagePushService.java
│   └── impl/
├── scheduler/MessageScheduler.java
├── websocket/
│   ├── MessageWebSocketConfig.java   → /ws/message
│   └── MessageWebSocketHandler.java
├── support/
│   ├── MessageRedisCache.java
│   ├── MessageTemplateRenderer.java
│   └── MessageUserResolver.java
├── domain/entity|dto|vo|enums/
└── mapper/
```

## API

### 管理端

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/admin/message/stats` | 消息中心统计 |
| GET | `/api/admin/message/template/list` | 模板列表 |
| POST | `/api/admin/message/template/save` | 保存模板 |
| DELETE | `/api/admin/message/template/{id}` | 删除模板 |
| POST | `/api/admin/message/send` | 发送消息 |
| GET | `/api/admin/message/list` | 消息列表 |
| GET | `/api/admin/message/log/list` | 推送日志 |
| GET | `/api/admin/message/broadcast/list` | 广播任务 |

### 用户端

| 方法 | 路径 | 说明 |
|------|------|------|
| GET | `/api/message/inbox` | 收件箱 |
| GET | `/api/message/unread-count` | 未读数 |
| GET | `/api/message/{statusId}` | 消息详情 |
| POST | `/api/message/{statusId}/read` | 标记已读 |
| POST | `/api/message/read-all` | 全部已读 |
| POST | `/api/message/{statusId}/delete` | 删除 |

## WebSocket 设计

| 项目 | 说明 |
|------|------|
| 端点 | `ws://host/ws/message?userId={id}` |
| 鉴权 | 连接后可发送 `{"type":"AUTH","userId":123}` |
| 消息类型 | `MESSAGE_NEW`、`UNREAD_COUNT`、`ALERT` |

### 消息格式

```json
{
  "type": "MESSAGE_NEW",
  "data": { "id": 1, "title": "充值到账", "content": "..." },
  "timestamp": 1710000000000
}
```

资金/风控类或 priority≥5 的消息额外推送 `ALERT` 弹窗。

## 定时任务

| 频率 | 任务 |
|------|------|
| 每 1 分钟 | 发送延迟消息（`scheduled_at` 到期） |
| 每 5 分钟 | 批量广播推送（每批 500 用户） |

## 推送机制

1. 创建 `message` 记录
2. 单用户：立即写入 `message_user_status` + 推送
3. 批量/全体/标签：创建 `message_broadcast_task`，后台分批处理
4. 每条消息记录 `message_push_log`（INBOX + WEBSOCKET）
5. Redis 缓存未读数 `message:unread:{userId}`
6. WebSocket 实时推送到在线用户

### 标签用户解析

| 标签 | 数据来源 |
|------|----------|
| VIP | `vip_user` |
| AGENT | `agent_info` |
| RISK | `users.status=0` + `finance_risk_monitor` |

## 业务系统集成

其他模块注入 `MessageService` 后调用：

```java
messageService.sendByTemplate("FINANCE_RECHARGE_OK", userId, Map.of(
    "amount", "1000.00",
    "orderNo", "RCH123",
    "time", LocalDateTime.now().toString()
));
```

预置模板编码：

| 编码 | 场景 |
|------|------|
| FINANCE_RECHARGE_OK | 充值到账 |
| FINANCE_WITHDRAW_OK | 提现到账 |
| BET_SETTLED | 注单结算 |
| PROMOTION_REWARD | 活动奖励 |
| AGENT_COMMISSION | 佣金到账 |
| VIP_UPGRADE | VIP 升级 |
| VIP_REWARD | VIP 礼金 |
| RISK_FREEZE | 风控冻结 |

## 前端

### Admin

| 路径 | 页面 |
|------|------|
| 运营中心 → 消息中心 | `MessageCenter.vue` |
| 运营中心 → 消息模板 | `MessageTemplate.vue` |
| 运营中心 → 发送消息 | `MessageSend.vue` |
| 运营中心 → 推送日志 | `MessageLog.vue` |

### App

| 路径 | 页面 |
|------|------|
| 我的 → 消息中心 | `pages/profile/messages/index.vue` |

分类 Tab：全部 / 系统 / 资金 / 活动 / 风控

## 权限

`MessageSecurityExpressions`：READ = ADMIN|OPERATOR|AUDITOR|FINANCE，WRITE/SEND = ADMIN|OPERATOR

## 部署

1. 执行 SQL：`deploy/mysql/init/17-init-message-system.sql`
2. 编译：`mvn -pl sportbet-message -am compile`
3. 重启 API
4. Admin 访问「运营中心 → 消息中心」
5. App 访问「我的 → 消息中心」
