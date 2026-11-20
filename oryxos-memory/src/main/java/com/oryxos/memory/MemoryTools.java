package com.oryxos.memory;

/**
 * 把长期记忆暴露给 Agent 的两个内置 Tool（技术方案 5.1）：
 * save_memory（追加到 MEMORY.md）与 recall_memory（关键词检索）。
 *
 * <p>TODO(US-3): 标注 Spring AI @Tool 注解自动注册到 ToolRegistry，跟其他内置 Tool 一视同仁；
 * 注意 @Tool 依赖 spring-ai，届时为本模块补充 provided/compile 依赖或经 oryxos-tool 注册适配。
 */
public class MemoryTools {
}
