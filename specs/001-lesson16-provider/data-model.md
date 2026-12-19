# Data Model: Provider（第 16 节）

**Date**: 2026-12-13 | 上游：[spec.md](./spec.md) Key Entities；决策依据 R5/R7。

## 实体一览

```mermaid
erDiagram
    PROVIDER_DEF ||--o{ LLM_CALL : "被引用（按 name）"
    PROFILE ||--o{ LLM_CALL : "发起（经 provider 名）"
    PROFILE }o--|| PROVIDER_DEF : "provider.name 引用"
```

## 1. ProviderDef（全局层配置项，非持久化）

来源：`application.yaml` → `oryxos.providers[]`，经 `ProviderProperties` 绑定。

| 字段 | 类型 | 必填 | 校验 |
| --- | --- | --- | --- |
| `name` | String | 是 | 全局唯一，重复 → 启动报错点名（FR-001）；非空、建议 `^[a-z][a-z0-9-]*$` |
| `baseUrl` | String | 是 | 合法 URL（OpenAI 兼容端点根路径） |
| `apiKey` | String | 是 | 来自 `${...}` 环境变量占位；解析后为空 → 启动快速失败，错误点名 provider 与环境变量位置（FR-011） |

> 注意：ProviderDef **没有 model 字段**——模型归 Profile 层（Clarifications Q2）。

## 2. Profile（Agent 配置，文件系统 YAML）

来源：`.oryxos/profiles/*.yaml`，SnakeYAML 解析为记录类。本节建全字段（透传），仅激活两列的校验：

| 字段组 | 本节行为 |
| --- | --- |
| `name` | 必填；缺失 → 该 Profile 加载失败记错误日志，不阻断其余（FR-010/R7） |
| `provider.name` | 必须能在 ProviderDef 清单找到，否则加载报错点名（FR-005/010） |
| `provider.model` | 必填（provider 段内）；调用与 llm_calls 的模型名取此值 |
| `provider.temperature` | 可选，透传 |
| `description` / `identity` / `tools` / `skills` / `mcp_servers` / `channels` / `bootstrap` / `settings` | 字段声明存在、解析不报错即可；合法性校验归属各自后续节（R7） |

`ProfileRegistry`：`Map<String, Profile>`，key=Profile.name；`get(name)` 未命中返回空并由调用方决定报错。

## 3. LlmCall（持久化，SQLite 表 `llm_calls`）

每次**实际发出**的调用一条（未发出的解析失败不记，Clarifications Q1）；成功失败都写（FR-008，对齐需求分析 §10 LLM Call + 课件第四步增补两列）。

| 列 | 类型 | 说明 |
| --- | --- | --- |
| `call_id` | TEXT PK | UUID 字符串 |
| `session_id` | TEXT | 关联会话（chat 方法入参透传） |
| `provider` | TEXT | 接入项名（非模型名） |
| `model` | TEXT | Profile 声明的模型名 |
| `prompt_tokens` | INTEGER | 成功时；失败为 NULL |
| `completion_tokens` | INTEGER | 同上 |
| `total_tokens` | INTEGER | 同上 |
| `latency_ms` | INTEGER | 发起至返回/抛出 |
| `status` | TEXT | `success` / `error`（spec FR-008 成败状态） |
| `error_message` | TEXT | status=error 时必非空；success 时 NULL |
| `started_at` / `completed_at` | TEXT(ISO-8601) | 时间戳 |

**状态迁移**：无（一次调用一条记录，写后不改）。

**校验规则（写入侧 LlmCallAudit 保证）**：`status=error` 而 `error_message` 为空 → 以异常摘要兜底填充，不允许空原因；token 三元组允许全 NULL（失败时）。

**演进约束**：建表走手工脚本 `schema-oryxos.sql`（R5）；`hibernate.ddl-auto=none`。

## 4. 工具说明（内存结构，不持久化）

`OryxTool`（core 已有骨架）→ `ToolSchemaAdapter` 翻译产物：name、description、inputSchema(JSON)。翻译前后字段一一对齐是 `ToolSchemaAdapterTest` 的断言面（spec US3）。
