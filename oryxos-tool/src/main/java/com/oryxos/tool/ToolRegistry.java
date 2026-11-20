package com.oryxos.tool;

import com.oryxos.core.tool.OryxTool;

import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;

/**
 * Tool 统一注册表（技术方案 6.6）。
 *
 * <p>启动时汇集：Spring 容器扫描的 @Tool 方法（内置 Tool 与 Java Plugin Tool）
 * + MCP Client 注册的外部工具（MCP Tool），全部包装成 OryxTool。
 * Profile 启动 Agent 时按 tools 字段过滤出可用子集。
 *
 * TODO(US-2): Spring 启动期扫描注册；TODO(US-4): MCP 工具注册。
 */
public class ToolRegistry {

    private final Map<String, OryxTool> tools = new LinkedHashMap<>();

    public void register(OryxTool tool) {
        tools.put(tool.getName(), tool);
    }

    public Optional<OryxTool> find(String name) {
        return Optional.ofNullable(tools.get(name));
    }

    public Collection<OryxTool> all() {
        return tools.values();
    }
}
