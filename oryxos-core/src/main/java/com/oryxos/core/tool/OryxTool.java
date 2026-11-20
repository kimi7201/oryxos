package com.oryxos.core.tool;

import java.util.Map;

/**
 * OryxOS 内部统一的 Tool 抽象接口（技术方案 6.1）。
 *
 * <p>内置 Tool、@Tool 注解的 Plugin Tool、MCP Tool 都被包装成 OryxTool 实例
 * 注册到 ToolRegistry，ReAct 循环不感知具体 Tool 的来源。
 */
public interface OryxTool {

    /** Tool 名，全局唯一，Profile 的 tools 字段按此引用。 */
    String getName();

    /** 给 LLM 看的功能描述（进 Function Calling schema）。 */
    String getDescription();

    /** 输入参数的 JSON Schema 字符串。 */
    String getInputSchema();

    /**
     * 执行 Tool。实现方不得绕过 SandboxChecker 直接访问文件/网络/进程。
     *
     * TODO(US-2/US-4): 执行逻辑随 ReActLoop 与内置 Tool 实现细化。
     */
    ToolResult execute(Map<String, Object> input);
}
