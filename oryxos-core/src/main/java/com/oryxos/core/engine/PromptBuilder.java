package com.oryxos.core.engine;

/**
 * 每轮 LLM 调用的 Prompt 组装（技术方案 4.2），按四部分顺序拼接：
 * <ol>
 *   <li>system prompt：Profile identity prompt + Bootstrap 文件 + Skill 内容（由 ContextLoader 提供）；</li>
 *   <li>Memory 注入：会话历史 + 长期记忆（由 MemoryService 提供）；</li>
 *   <li>对话历史：按 maxHistoryTurns 截断后的 Session messages；</li>
 *   <li>当前 Profile 可用的 Tool 列表（Function Calling 格式）。</li>
 * </ol>
 *
 * TODO(US-2): 基础组装；TODO(US-3): 接 MemoryService；TODO(US-4): 接 SKILL/MCP；
 * TODO(US-5): Bootstrap 加载补全。各部分独立子 task 逐步加入，不破坏已跑通的循环。
 */
public class PromptBuilder {
}
