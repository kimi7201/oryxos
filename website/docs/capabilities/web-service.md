# 能力五 · Web Service（对外门面）

Web Service 把 OryxOS 全部能力经 REST API 对外暴露——**企业把 AI 嵌入已有业务系统的唯一通道**。没有它，OryxOS 只是个 CLI 工具；这也是 OryxOS 区别于个人向 Agent 项目的关键能力。

## 核心阶段 10 个端点

| 端点 | 说明 | 分组 |
| --- | --- | --- |
| `POST /api/v1/sessions` | 创建会话 | 会话管理 |
| `POST /api/v1/sessions/{id}/messages` | 发消息 | 会话管理 |
| `GET /api/v1/sessions/{id}` | 查历史 | 会话管理 |
| `DELETE /api/v1/sessions/{id}` | 归档 | 会话管理 |
| `POST /api/v1/agents/{name}/invoke` | 无状态调用 | Agent 调用 |
| `GET /api/v1/profiles` | 列 Profile | 信息查询 |
| `GET /api/v1/memory` | 查长期记忆 | 信息查询 |
| `GET /api/v1/tools` | 列可用 Tool | 信息查询 |
| `GET /api/v1/health` | 健康检查 | 系统状态 |
| `GET /api/v1/info` | 系统信息 | 系统状态 |

六个 ApiController 按资源划分，只做参数校验/响应包装/错误处理，逻辑全部委托核心层。

## 工程规格

- Spring MVC + JDK 21 **virtual thread**：同步直观的代码，单机几千并发；
- 统一错误 JSON（errorCode / message / timestamp）+ 标准 HTTP 码语义；
- 单消息 ≤ 32KB；历史最多返回 100 条；Agent 调用 60s 超时返回 504；
- springdoc 自动 OpenAPI 3.0，`/swagger-ui` 可交互。

## 四种集成姿势

同步调用（短任务）、会话保持（连续对话）、Webhook 触发（告警/CI/定时任务）、跨语言（任何能发 HTTP 的语言）。

## 核心阶段不做

认证（假设内网）、SSE 流式、WebSocket、RBAC、限流——扩展阶段补齐。

> 未来 IM Channel（企业微信/飞书/钉钉）底层全部复用这套 Agent 接口，不重复实现 Agent 逻辑。
