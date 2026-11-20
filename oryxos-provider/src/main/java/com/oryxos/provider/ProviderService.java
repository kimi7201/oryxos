package com.oryxos.provider;

import java.util.HashMap;
import java.util.Map;

/**
 * 核心能力一（技术方案 3.1/3.2）：统一管理所有 LLM Provider，
 * 对 ReAct 循环屏蔽不同 LLM 厂商的差异。
 *
 * <p>关键设计（constitution 相关，技术方案 3.2）：维护 <b>provider name → ChatModel 的显式映射</b>，
 * 禁止靠"扫描容器里所有 ChatModel Bean"区分 Provider——多 Provider 并存时 Bean 类型相同会有歧义。
 *
 * <p>边界（constitution 原则四）：Spring AI 只用 Provider 抽象、协议转换与 @Tool schema 生成；
 * 其自动 tool 执行必须禁用，tool 调度由 ReActLoop + ToolExecutor 控制。
 *
 * TODO(US-1): ChatModel 注册与显式映射实现、Function Calling 适配、token 用量写 llm_calls。
 */
public class ProviderService {

    /** provider name（deepseek / qwen / kimi ...）→ 底层 ChatModel。TODO(US-1): 值类型换为 Spring AI ChatModel。 */
    private final Map<String, Object> chatModels = new HashMap<>();
}
