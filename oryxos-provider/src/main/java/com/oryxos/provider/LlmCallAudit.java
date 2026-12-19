package com.oryxos.provider;

import org.springframework.ai.chat.metadata.Usage;

/**
 * LLM 调用用量审计门面（第16节课件第三步 audit 配角；落 llm_calls，spec FR-008/009）。
 *
 * <p>契约（contracts/provider-service-api.md 行为契约行 3/4/6）：
 *
 * <ul>
 *   <li>每次实际发出的调用成败都记录，未发出的不记（spec Clarifications Q1）；
 *   <li>失败必带错误原因，实现方对空原因以占位兜底；
 *   <li>写入自身失败不得吞掉本次调用结果或原始异常——实现方必须内部消化并 ERROR 日志留痕。
 * </ul>
 *
 * <p>装配：接口在 provider（认识 Spring AI 的 Usage），实现由 boot 桥接 oryxos-storage， 保持模块依赖方向（plan §Structure
 * Decision）。
 */
public interface LlmCallAudit {

  /**
   * @param sessionId 关联会话
   * @param provider 接入项名
   * @param model Profile 声明的模型名
   * @param usage token 用量；失败或模型未返回时为 null
   * @param success 调用是否成功
   * @param errorMessage 失败原因；成功时为 null
   * @param latencyMs 发起至返回/抛出耗时
   */
  void record(
      String sessionId,
      String provider,
      String model,
      Usage usage,
      boolean success,
      String errorMessage,
      long latencyMs);

  /** record 参数的值载体（测试捕获与后续节统计复用）。 */
  record AuditEntry(
      String sessionId,
      String provider,
      String model,
      Usage usage,
      boolean success,
      String errorMessage,
      long latencyMs) {}
}
