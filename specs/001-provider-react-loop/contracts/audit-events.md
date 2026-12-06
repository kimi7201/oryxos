# Contract: 审计事件文件（本特性 ⇄ 存储 feature）

## 载体

`.oryxos/audit/llm-calls.jsonl`、`.oryxos/audit/tool-invocations.jsonl`——UTF-8、
追加式、每行一个 JSON 对象（单行，禁止 pretty-print）。写入失败=告警不阻断对话
（审计完整性要求 vs 可用性权衡，plan 期可复核）。

## llm-calls.jsonl 行 schema

```json
{
  "id": "uuid", "timestamp": "2026-12-06T12:00:00Z",
  "profileName": "default", "sessionId": "cli:alice:default",
  "provider": "deepseek", "model": "deepseek-chat",
  "inputTokens": 1234, "outputTokens": 567,      // 不可得时为字符串 "unavailable"
  "status": "SUCCESS" | "FAILED",
  "error": null | {"type": "TIMEOUT|AUTH|NETWORK|CONFIG|QUOTA|UPSTREAM", "message": "..."}
}
```

## tool-invocations.jsonl 行 schema

```json
{
  "id": "uuid", "timestamp": "...", "profileName": "...", "sessionId": "...",
  "toolName": "echo", "argsSummary": "{\"text\":\"…[truncated]\"}",
  "status": "SUCCESS" | "FAILED" | "REJECTED",
  "attempts": 1, "durationMs": 12, "error": null | {"type": "...", "message": "..."}
}
```

## 不变式

1. 每次 LLM 调用/工具执行恰产生一行，成败皆留痕（FR-016/SC-004）。
2. `provider`/`model` 与实际调用目标一致——与 `LlmClient.chat` 同事务路径写入（先调用
   完成/异常捕获，后落盘，同一 try 块）。
3. 字段名与技术方案第 10 章 llm_calls / tool_invocations 列对齐；SQLite sink 接入时
   仅做 `timestamp` ISO↔epoch、`error` 展平两处分类型映射，语义零转换（D4）。
4. `AuditSink` 接口（`record(LlmCallEvent)` / `record(ToolCallEvent)`）为唯一写通道；
   存储 feature 增加 JsonlSink+SqliteSink 双写或切换，不动 Recorder 调用方。
