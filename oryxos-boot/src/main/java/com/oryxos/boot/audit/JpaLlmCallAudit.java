package com.oryxos.boot.audit;

import com.oryxos.provider.LlmCallAudit;
import com.oryxos.storage.entity.LlmCall;
import com.oryxos.storage.repository.LlmCallRepository;
import java.time.Instant;
import java.util.UUID;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.stereotype.Component;

/**
 * LLM 调用审计的 JPA 实现（boot 桥接 provider 接口与 storage 仓库，保持模块依赖方向——plan §Structure Decision）。
 *
 * <p>降级契约（contracts/provider-service-api.md 行 6）：写入失败 ERROR 日志含条目要点并吞掉， 绝不反噬本次调用的结果或原始异常。
 */
@Component
public class JpaLlmCallAudit implements LlmCallAudit {

  private static final Logger log = LoggerFactory.getLogger(JpaLlmCallAudit.class);

  private final LlmCallRepository repository;

  public JpaLlmCallAudit(LlmCallRepository repository) {
    this.repository = repository;
  }

  @Override
  public void record(
      String sessionId,
      String provider,
      String model,
      Usage usage,
      boolean success,
      String errorMessage,
      long latencyMs) {
    Instant completedAt = Instant.now();
    Instant startedAt = completedAt.minusMillis(latencyMs);
    LlmCall entity =
        new LlmCall(
            UUID.randomUUID().toString(),
            sessionId,
            provider,
            model,
            usage != null ? usage.getPromptTokens() : null,
            usage != null ? usage.getCompletionTokens() : null,
            usage != null ? usage.getTotalTokens() : null,
            latencyMs,
            success ? "success" : "error",
            normalizeError(success, errorMessage),
            startedAt.toString(),
            completedAt.toString());
    try {
      repository.save(entity);
    } catch (RuntimeException e) {
      log.error(
          "llm_calls 写入失败（不影响调用结果）：session={} provider={} model={} success={}",
          sessionId,
          provider,
          model,
          success,
          e);
    }
  }

  /** 失败记录必须带原因（data-model §3 校验规则）：空原因以占位兜底，不留"失败但无线索"的行。 */
  private static String normalizeError(boolean success, String errorMessage) {
    if (success) {
      return null;
    }
    return errorMessage != null && !errorMessage.isBlank() ? errorMessage : "unknown error";
  }
}
