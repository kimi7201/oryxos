package com.oryxos.core.profile;

import java.util.List;

/**
 * 一个 Agent 的完整配置（技术方案 8.2），对应 .oryxos/profiles/*.yaml。
 * 一个 Profile 对应一个 Agent；核心阶段支持多 Profile 并存（"OS"的最小体现）。
 *
 * <p>TODO(US-1/US-2): YAML 解析（SnakeYAML）与校验在 ProfileLoader（US-5 补全）实现。
 *
 * @param name            Profile 名，全局唯一
 * @param description     描述
 * @param agentName       Agent 人格名称（identity 段）
 * @param prompt          identity prompt（identity 段）
 * @param providerName    绑定的 Provider 名（provider 段，显式映射到 ChatModel）
 * @param model           模型名
 * @param temperature     采样温度，null 用模型默认
 * @param tools           可用 Tool 名列表（空表示不限定）
 * @param skills          引用的 SKILL.md（加载归 ContextLoader，不是 Tool）
 * @param mcpServers      引用的 MCP server 名（mcp_servers.yaml）
 * @param channels        绑定的 Channel
 * @param bootstrapFiles  引用的 Bootstrap 文件（AGENTS.md/SOUL.md/USER.md）
 * @param maxIterations   ReAct 最大迭代次数，null 用默认 10
 * @param maxHistoryTurns 对话历史保留轮数，null 用默认 20
 */
public record Profile(
        String name,
        String description,
        String agentName,
        String prompt,
        String providerName,
        String model,
        Double temperature,
        List<String> tools,
        List<String> skills,
        List<String> mcpServers,
        List<String> channels,
        List<String> bootstrapFiles,
        Integer maxIterations,
        Integer maxHistoryTurns) {

    public static final int DEFAULT_MAX_ITERATIONS = 10;
    public static final int DEFAULT_MAX_HISTORY_TURNS = 20;

    public int maxIterationsOrDefault() {
        return maxIterations != null ? maxIterations : DEFAULT_MAX_ITERATIONS;
    }

    public int maxHistoryTurnsOrDefault() {
        return maxHistoryTurns != null ? maxHistoryTurns : DEFAULT_MAX_HISTORY_TURNS;
    }
}
