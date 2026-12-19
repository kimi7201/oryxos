package com.oryxos.provider;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.oryxos.core.tool.OryxTool;
import java.util.List;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.ai.tool.ToolCallback;

/** 第16节 harness：工具 schema 适配器（课件 harness 表第三行——只翻译、产物无执行逻辑）。 */
class ToolSchemaAdapterTest {

  private final ToolSchemaAdapter adapter = new ToolSchemaAdapter();

  private static OryxTool tool(String name, String desc, String schema) {
    OryxTool t = mock(OryxTool.class);
    when(t.getName()).thenReturn(name);
    when(t.getDescription()).thenReturn(desc);
    when(t.getInputSchema()).thenReturn(schema);
    return t;
  }

  @Test
  @DisplayName("翻译后字段与 OryxTool 一一对齐（name/description/inputSchema）")
  void translatesFieldsOneToOne() {
    OryxTool t = tool("http_get", "抓取 URL", "{\"type\":\"object\"}");

    List<ToolCallback> callbacks = adapter.toSpringAiTools(List.of(t));

    assertThat(callbacks).hasSize(1);
    assertThat(callbacks.get(0).getToolDefinition().name()).isEqualTo("http_get");
    assertThat(callbacks.get(0).getToolDefinition().description()).isEqualTo("抓取 URL");
    assertThat(callbacks.get(0).getToolDefinition().inputSchema())
        .isEqualTo("{\"type\":\"object\"}");
  }

  @Test
  @DisplayName("多工具保持声明顺序")
  void preservesOrder() {
    List<ToolCallback> callbacks =
        adapter.toSpringAiTools(
            List.of(tool("a", "d1", "{}"), tool("b", "d2", "{}"), tool("c", "d3", "{}")));

    assertThat(callbacks)
        .extracting(c -> c.getToolDefinition().name())
        .containsExactly("a", "b", "c");
  }

  @Test
  @DisplayName("空/null 输入返回空清单（请求可不含工具，spec Edge Case）")
  void emptyAndNullInputsYieldEmptyList() {
    assertThat(adapter.toSpringAiTools(List.of())).isEmpty();
    assertThat(adapter.toSpringAiTools(null)).isEmpty();
  }

  @Test
  @DisplayName("产物不含执行逻辑：回调 call() 必抛 UnsupportedOperationException")
  void callbacksCarryNoExecutionLogic() {
    ToolCallback callback = adapter.toSpringAiTools(List.of(tool("t", "d", "{}"))).get(0);

    assertThatThrownBy(() -> callback.call("{\"x\":1}"))
        .isInstanceOf(UnsupportedOperationException.class)
        .hasMessageContaining("t");
  }
}
