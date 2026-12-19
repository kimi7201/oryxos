package com.oryxos.core.model;

import com.oryxos.core.tool.OryxTool;
import java.util.List;

/**
 * 一次 LLM 调用的输入包（第16节课件第三步：chat 方法入参 Prompt，携 availableTools）。
 *
 * <p>消息组装归 PromptBuilder（第17节）；本类只是"消息序列 + 本次可用工具"的传递容器， 供 ProviderService 翻译成厂商协议。
 *
 * @param messages 本轮发给模型的消息（system/user/assistant/tool 顺序）
 * @param availableTools 本次可用工具；Provider 侧只翻译 schema 不执行（课件坑二）
 */
public record Prompt(List<Message> messages, List<OryxTool> availableTools) {

  public static Prompt of(List<Message> messages) {
    return new Prompt(messages, List.of());
  }
}
