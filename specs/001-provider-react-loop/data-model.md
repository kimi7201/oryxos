# Phase 1 Data Model: Provider 抽象 + ReAct 循环（机制层）

**Date**: 2026-12-06 | 依据 [spec.md](./spec.md) Key Entities；本特性内 Profile/audit 文件持久，
Session 内存版（FR-013）。

## 实体

### ProviderConfig

| 字段 | 约束 | 备注 |
|---|---|---|
| name | 必填，全局唯一，重名启动失败 | FR-002；引用键 |
| model | 必填 | |
| apiKeyRef | 环境变量/配置引用，MUST NOT 明文 | FR-005；缺失=告警+标记不可用（D2） |
| baseUrl | 可选，缺省 connector 默认端点 | |
| timeoutSeconds | 可选，默认 300（D7） | FR-007 |

状态：`READY` ⇄ `UNAVAILABLE(缺配置)`——使用时才升级为报错（FR-005）。

### Profile（`.oryxos/profiles/<name>.yaml`）

| 字段 | 约束 |
|---|---|
| name | 必填，文件名单复数一致性由 ProfileLoader 校验 |
| providerName | 必填，引用 ProviderConfig.name；未知名=对话时报错（FR-003） |
| model / temperature 等参数 | 可选覆盖 |
| maxIterations | 可选，默认 10（FR-009） |
| tools | 本特性解析但仅用于"清单为空/含 Echo 的注册校验"，真实工具归 US-4 |
| bootstrap | 引用文件列表；存在即读入，缺失跳过（D10） |

### Session（内存版）

| 字段 | 约束 |
|---|---|
| id | `channel + userId + profileName` 派生（骨架已有） |
| messages | 有序列表，跨提问累积，仅新会话/归档清零（FR-013） |
| status | `active` / `archived`（骨架常量已有） |

### Message

| 字段 | 约束 |
|---|---|
| role | `user` / `assistant` / `tool` 三值 |
| content | assistant 携工具意图时含 toolCalls 列表（意图与结果各为独立消息，spec Key Entities） |

- 循环内追加序（D5）：`user` → [ `assistant(+toolCalls)` → `tool`*n ] ×轮 → `assistant(终答)`。

### LlmCallRecord（`llm-calls.jsonl` 行）

| 字段 | 约束 |
|---|---|
| timestamp / profileName / sessionId | 必填 |
| provider / model | 必填，与实际调用目标一致（SC-004） |
| inputTokens / outputTokens | 可空；来源缺失置 `"unavailable"`，MUST NOT 伪造（US3 场景 3） |
| status | `SUCCESS` / `FAILED`，每次调用恰一条（SC-004） |
| error | 仅 FAILED；含类型枚举（D7） |

### ToolCallRecord（`tool-invocations.jsonl` 行）

| 字段 | 约束 |
|---|---|
| timestamp / profileName / sessionId / toolName | 必填 |
| argsSummary | 参数摘要（截断至固定长度，不落完整入参） |
| status / attempts | `SUCCESS` / `FAILED` / `REJECTED`（挂点预留）；attempts=重试次数（FR-011） |
| error | 失败时必填 |

## 关系与状态机

```text
Profile ──providerName──▶ ProviderConfig ──每次调用──▶ LlmCallRecord
   │                                                        ▲
   └──每次工具执行──▶ ToolCallRecord                          │
Session(1) ──含──▶ Message(n) ──ReActLoop 驱动──▶ 每轮产生一条 LlmCallRecord(+若干 ToolCallRecord)
```

单次调用生命周期：`受理 → 已发出 → SUCCESS | FAILED(CONFIG|AUTH|NETWORK|TIMEOUT|QUOTA|UPSTREAM)`；
终态唯一、无重试改写（FR-004/D7）。循环轮次：`组装 → 调用 → {终答退出 | 执行工具→回填→下一轮}`，
迭代计数触顶 `maxIterations` → 强制终答退出（FR-009）。
