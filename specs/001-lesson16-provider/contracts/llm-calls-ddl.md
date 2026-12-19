# Contract: llm_calls 建表脚本

**载体**: `oryxos-storage/src/main/resources/schema-oryxos.sql`（手工维护，R5）。`hibernate.ddl-auto=none`；JPA 实体只做映射不做 DDL。

```sql
-- OryxOS 核心阶段审计表：每次实际发出的 LLM 调用一条（成功失败都写）
-- 演进规则：改列必须改本脚本 + 手工迁移语句（SQLite ALTER TABLE 能力弱）
CREATE TABLE IF NOT EXISTS llm_calls (
  call_id           TEXT    PRIMARY KEY,          -- UUID
  session_id        TEXT    NOT NULL,             -- 关联会话
  provider          TEXT    NOT NULL,             -- 接入项名（非模型名）
  model             TEXT    NOT NULL,             -- Profile 声明值
  prompt_tokens     INTEGER,                      -- 成功时；失败 NULL
  completion_tokens INTEGER,                      -- 同上
  total_tokens      INTEGER,                      -- 同上
  latency_ms        INTEGER NOT NULL,             -- 发起至返回/抛出
  status            TEXT    NOT NULL,             -- success | error
  error_message     TEXT,                         -- status=error 必非空（空原因以异常摘要兜底）
  started_at        TEXT    NOT NULL,             -- ISO-8601
  completed_at      TEXT    NOT NULL              -- ISO-8601
);
CREATE INDEX IF NOT EXISTS idx_llm_calls_session ON llm_calls (session_id);
CREATE INDEX IF NOT EXISTS idx_llm_calls_provider ON llm_calls (provider);
```

## 验收对号（进 LlmCallRepositoryTest）

1. 脚本能在内存/临时文件 SQLite 建出表，插入→读回字段一致（"能存能读"）。
2. `success`（即 status）与 `error_message` 两列真实存在且可空性符合上表（课件 harness 表要求逐列核）。
3. status=error 且 error_message 为 NULL 的插入经审计门面被拒绝或补全（data-model §3 校验规则）。
4. 查询接口不做——本契约只保证数据源就绪（spec FR-009、技术方案 §9.2 调整说明）。
