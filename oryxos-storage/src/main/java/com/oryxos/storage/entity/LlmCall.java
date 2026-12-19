package com.oryxos.storage.entity;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

/**
 * llm_calls 表实体（第16节；列契约见 contracts/llm-calls-ddl.md）。
 *
 * <p>只做映射不做 DDL：ddl-auto=none，表结构唯一来源是 schema-oryxos.sql（research R5）。 成功与失败记录同表（status 区分），
 * 保证"事故必留痕"（课件第三步）。
 */
@Entity
@Table(name = "llm_calls")
public class LlmCall {

  @Id
  @Column(name = "call_id")
  private String callId;

  @Column(name = "session_id", nullable = false)
  private String sessionId;

  @Column(nullable = false)
  private String provider;

  @Column(nullable = false)
  private String model;

  @Column(name = "prompt_tokens")
  private Integer promptTokens;

  @Column(name = "completion_tokens")
  private Integer completionTokens;

  @Column(name = "total_tokens")
  private Integer totalTokens;

  @Column(name = "latency_ms", nullable = false)
  private Long latencyMs;

  /** success | error。 */
  @Column(nullable = false)
  private String status;

  @Column(name = "error_message")
  private String errorMessage;

  @Column(name = "started_at", nullable = false)
  private String startedAt;

  @Column(name = "completed_at", nullable = false)
  private String completedAt;

  protected LlmCall() {
    // JPA 需要无参构造
  }

  public LlmCall(
      String callId,
      String sessionId,
      String provider,
      String model,
      Integer promptTokens,
      Integer completionTokens,
      Integer totalTokens,
      Long latencyMs,
      String status,
      String errorMessage,
      String startedAt,
      String completedAt) {
    this.callId = callId;
    this.sessionId = sessionId;
    this.provider = provider;
    this.model = model;
    this.promptTokens = promptTokens;
    this.completionTokens = completionTokens;
    this.totalTokens = totalTokens;
    this.latencyMs = latencyMs;
    this.status = status;
    this.errorMessage = errorMessage;
    this.startedAt = startedAt;
    this.completedAt = completedAt;
  }

  public String getCallId() {
    return callId;
  }

  public String getSessionId() {
    return sessionId;
  }

  public String getProvider() {
    return provider;
  }

  public String getModel() {
    return model;
  }

  public Integer getPromptTokens() {
    return promptTokens;
  }

  public Integer getCompletionTokens() {
    return completionTokens;
  }

  public Integer getTotalTokens() {
    return totalTokens;
  }

  public Long getLatencyMs() {
    return latencyMs;
  }

  public String getStatus() {
    return status;
  }

  public String getErrorMessage() {
    return errorMessage;
  }

  public String getStartedAt() {
    return startedAt;
  }

  public String getCompletedAt() {
    return completedAt;
  }
}
