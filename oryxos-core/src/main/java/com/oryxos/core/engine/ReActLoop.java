package com.oryxos.core.engine;

/**
 * ReAct 循环主引擎（技术方案第 4 章）——OryxOS 最关键的一段代码。
 *
 * <p>算法（技术方案 4.1）：追加消息 → 组装 Prompt → 调 LLM → 无 Tool 调用则返回，
 * 有则执行 Tool 并回填结果继续循环；达到 MAX_ITERATIONS（默认 10）强制结束。
 *
 * <p>边界（constitution 原则三/四）：
 * <ul>
 *   <li>自实现循环，不依赖 Spring AI 的 Agent 抽象；</li>
 *   <li>Spring AI 只做协议转换和 schema 生成，自动 tool 执行必须禁用，
 *       tool 调度完全由本类加 ToolExecutor 控制。</li>
 * </ul>
 *
 * TODO(US-2): 实现主循环及错误处理、日志、消息累积、迭代控制。
 */
public class ReActLoop {

    // 依赖面：ProviderService（能力一）、PromptBuilder / ToolExecutor（本层）、
    // MemoryService（能力三）——接口与装配方式随 US-2 实现确定。
}
