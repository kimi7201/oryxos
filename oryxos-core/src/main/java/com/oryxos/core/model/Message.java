package com.oryxos.core.model;

import java.time.Instant;

/**
 * 对话消息（US-1 核心抽象类任务）。
 *
 * @param role      system / user / assistant / tool
 * @param content   消息正文；tool 角色时为 Tool 调用结果的文本化表示
 * @param toolName  role=tool 时记录来源 Tool 名，其余为 null
 * @param timestamp 创建时间
 */
public record Message(String role, String content, String toolName, Instant timestamp) {

    public static final String ROLE_SYSTEM = "system";
    public static final String ROLE_USER = "user";
    public static final String ROLE_ASSISTANT = "assistant";
    public static final String ROLE_TOOL = "tool";

    public static Message user(String content) {
        return new Message(ROLE_USER, content, null, Instant.now());
    }

    public static Message assistant(String content) {
        return new Message(ROLE_ASSISTANT, content, null, Instant.now());
    }

    public static Message tool(String toolName, String content) {
        return new Message(ROLE_TOOL, content, toolName, Instant.now());
    }
}
