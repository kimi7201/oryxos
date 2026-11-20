package com.oryxos.core.session;

import com.oryxos.core.model.Message;

import java.time.Instant;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

/**
 * 用户和 Agent 一次对话的上下文容器（需求文档 5.9）。
 *
 * <p>Session 标识由 channel + user + profile 联合生成。核心阶段先做内存版
 * （US-2，SessionManager），US-5 升级到 SQLite 持久化并支持跨重启恢复。
 */
public class Session {

    public static final String STATUS_ACTIVE = "active";
    public static final String STATUS_ARCHIVED = "archived";

    private final String id;
    private final String profileName;
    private final String channel;
    private final String userId;
    private final Instant createdAt;
    private final List<Message> messages = new ArrayList<>();

    private String status = STATUS_ACTIVE;
    private Instant lastActiveAt;

    public Session(String id, String profileName, String channel, String userId) {
        this.id = id;
        this.profileName = profileName;
        this.channel = channel;
        this.userId = userId;
        this.createdAt = Instant.now();
        this.lastActiveAt = this.createdAt;
    }

    /** 追加消息并刷新活跃时间；ReAct 每轮的 LLM 响应与 Tool 结果都会走到这里（技术方案 4.3 消息累积）。 */
    public void appendMessage(Message message) {
        messages.add(message);
        lastActiveAt = Instant.now();
    }

    public List<Message> messages() {
        return Collections.unmodifiableList(messages);
    }

    public String id() { return id; }
    public String profileName() { return profileName; }
    public String channel() { return channel; }
    public String userId() { return userId; }
    public Instant createdAt() { return createdAt; }
    public Instant lastActiveAt() { return lastActiveAt; }
    public String status() { return status; }
    public void archive() { this.status = STATUS_ARCHIVED; }
}
