-- OryxOS 核心阶段建表脚本（手工维护，research R5：SQLite ALTER TABLE 弱，禁用 hibernate.ddl-auto=update）
-- 契约：specs/001-lesson16-provider/contracts/llm-calls-ddl.md
-- 演进规则：改列必须同步修改本脚本并对既有库手工出迁移语句。

-- 第16节（Provider/US-1）：每次实际发出的 LLM 调用一条，成功失败都写。
CREATE TABLE IF NOT EXISTS llm_calls (
  call_id           TEXT    PRIMARY KEY,          -- UUID
  session_id        TEXT    NOT NULL,             -- 关联会话
  provider          TEXT    NOT NULL,             -- 接入项名（非模型名）
  model             TEXT    NOT NULL,             -- Profile 声明值
  prompt_tokens     INTEGER,                      -- 成功时；失败为 NULL
  completion_tokens INTEGER,                      -- 同上
  total_tokens      INTEGER,                      -- 同上
  latency_ms        INTEGER NOT NULL,             -- 发起至返回/抛出
  status            TEXT    NOT NULL,             -- success | error
  error_message     TEXT,                         -- status=error 必非空（审计门面保证）
  started_at        TEXT    NOT NULL,             -- ISO-8601
  completed_at      TEXT    NOT NULL              -- ISO-8601
);
CREATE INDEX IF NOT EXISTS idx_llm_calls_session ON llm_calls (session_id);
CREATE INDEX IF NOT EXISTS idx_llm_calls_provider ON llm_calls (provider);

-- sessions / tool_invocations 表归第17/18节交付，届时追加本脚本。
