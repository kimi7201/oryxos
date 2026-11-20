package com.oryxos.memory;

/**
 * 核心能力三（技术方案 5.1）：三层记忆的统一门面。
 *
 * <p>对 ReAct 循环只暴露一个 MemoryService 接口：会话记忆委托给 SessionManager
 * （底层 SQLite Session 存储），长期记忆委托给 LongTermMemory（底层 MEMORY.md）。
 * ReAct 组装 prompt 时只调本类一个接口拿到完整上下文。
 *
 * TODO(US-3): 提供 sessionContext(session) 与 longTermContext() 两个统一读写入口，并接入 PromptBuilder。
 */
public class MemoryService {
}
