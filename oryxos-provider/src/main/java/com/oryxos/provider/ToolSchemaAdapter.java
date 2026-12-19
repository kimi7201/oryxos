package com.oryxos.provider;

import java.util.List;
import org.springframework.ai.tool.ToolCallback;
import org.springframework.ai.tool.definition.DefaultToolDefinition;
import org.springframework.ai.tool.definition.ToolDefinition;
import org.springframework.stereotype.Component;

/**
 * 工具格式适配器（技术方案 3.1 Function Calling 适配模块；第16节课件第四步）。
 *
 * <p>把内部 OryxTool 抽象翻译成 Spring AI 的工具描述（name/description/inputSchema）， 协议层向各家的格式转换由 Spring AI
 * 承担。<b>只翻译、不执行</b>（constitution 原则四）：产物回调被调用即抛异常——若哪天自动执行被误开，这里会响亮失败而不是静默调两次。
 */
@Component
public class ToolSchemaAdapter {

  /**
   * OryxTool 清单 → 只携带 schema 的 ToolCallback 列表（空/ null 输入返回空清单）。
   *
   * @param tools 本次调用可用的内部工具
   * @return 供 ChatOptions.toolCallbacks 使用的回调列表（无执行能力）
   */
  public List<ToolCallback> toSpringAiTools(List<com.oryxos.core.tool.OryxTool> tools) {
    if (tools == null || tools.isEmpty()) {
      return List.of();
    }
    return tools.stream()
        .map(
            tool ->
                (ToolCallback)
                    new SchemaOnlyCallback(
                        DefaultToolDefinition.builder()
                            .name(tool.getName())
                            .description(tool.getDescription())
                            .inputSchema(tool.getInputSchema())
                            .build()))
        .toList();
  }

  /**
   * 只读 schema 的回调实现：call() 必抛（第16节课件坑二的保险丝，research R3）。
   *
   * <p>执行归 ToolExecutor（第17节起），任何经由此回调的调用都意味着"自动执行未关"这一设计错误。
   */
  static final class SchemaOnlyCallback implements ToolCallback {

    private final ToolDefinition definition;

    SchemaOnlyCallback(ToolDefinition definition) {
      this.definition = definition;
    }

    @Override
    public ToolDefinition getToolDefinition() {
      return definition;
    }

    @Override
    public String call(String toolInput) {
      throw new UnsupportedOperationException(
          "Provider 层不执行工具（坑二防线）：tool '"
              + definition.name()
              + "' 的执行归 ToolExecutor，检查 internalToolExecutionEnabled 是否被误开");
    }
  }
}
