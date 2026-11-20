package com.oryxos.storage;

/**
 * SQLite 持久化层常量（技术方案 9.2）。
 *
 * <p>核心表三张：sessions / tool_invocations / llm_calls。
 * 审计两表核心阶段就做写入（constitution 原则六），查询接口放扩展阶段。
 *
 * <p>工程风险（技术方案 9.2）：SQLite ALTER TABLE 能力有限，表结构演进不要依赖
 * hibernate.ddl-auto=update，需手动维护建表脚本或引入 Flyway/Liquibase。
 *
 * TODO(US-5): SessionEntity / ToolInvocationEntity / LlmCallEntity 与 Repository、
 * SQLiteDialect（需 hibernate-community-dialects 依赖）。
 */
public final class SqliteConstants {

    public static final String DEFAULT_DB_PATH = ".oryxos/oryxos.db";

    public static final String TABLE_SESSIONS = "sessions";
    public static final String TABLE_TOOL_INVOCATIONS = "tool_invocations";
    public static final String TABLE_LLM_CALLS = "llm_calls";

    private SqliteConstants() {
    }
}
