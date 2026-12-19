package com.oryxos.provider;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.same;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import com.oryxos.core.model.Message;
import com.oryxos.core.model.Prompt;
import com.oryxos.core.profile.Profile;
import com.oryxos.core.tool.OryxTool;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.metadata.ChatResponseMetadata;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.chat.model.Generation;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.tool.ToolCallback;

/**
 * 第16节 harness 主体（课件第四节"最值钱的三个测试方法"逐条落地 + US1/2/3/4 其余验收点）。
 *
 * <p>全程 mock ChatModel，不碰网络（harness 分层判据）。关键回归点：①按名路由不串台（T017）②失败先落 success=false 再上抛（T013）③带工具
 * schema 的请求关闭自动执行（T021）。
 */
class ProviderServiceTest {

  private final ToolSchemaAdapter adapter = new ToolSchemaAdapter();
  private LlmCallAudit audit;
  private ChatModel deepseek;
  private ChatModel kimi;
  private ProviderService service;
  private Prompt prompt;

  @BeforeEach
  void setUp() {
    audit = mock(LlmCallAudit.class);
    deepseek = mock(ChatModel.class);
    kimi = mock(ChatModel.class);
    service = new ProviderService(Map.of("deepseek", deepseek, "kimi", kimi), adapter, audit);
    prompt = new Prompt(List.of(Message.user("查一下北京天气")), List.of());
  }

  /** Profile 骨架夹具：provider 段齐三字段（model 取 "<name>-chat"）。 */
  private static Profile profileUsing(String providerName) {
    return new Profile(
        "p-test",
        "desc",
        "Bot",
        "sys",
        providerName,
        providerName + "-chat",
        0.7,
        List.of(),
        List.of(),
        List.of(),
        List.of(),
        List.of(),
        null,
        null);
  }

  private static ChatResponse plainResponse(String text) {
    return new ChatResponse(List.of(new Generation(new AssistantMessage(text))));
  }

  // ---------- US1 ----------

  @Test
  @DisplayName("未知 provider 名：报出含该名称的错误，0 次模型调用、0 条审计")
  void unknownProvider_throwsNamedError_andTouchesNothing() {
    assertThatThrownBy(() -> service.chat("s-1", profileUsing("glm"), prompt))
        .isInstanceOf(ProviderNotFoundException.class)
        .hasMessageContaining("glm");

    verifyNoInteractions(deepseek, kimi, audit);
  }

  @Test
  @DisplayName("调用失败_审计必须留下success为false的记录（课件回归点②）")
  void callFailure_auditMustLeaveSuccessFalseRecord() {
    when(deepseek.call(any(org.springframework.ai.chat.prompt.Prompt.class)))
        .thenThrow(new RuntimeException("connect timeout"));

    assertThatThrownBy(() -> service.chat("s-1", profileUsing("deepseek"), prompt))
        .isInstanceOf(RuntimeException.class)
        .hasMessage("connect timeout"); // 异常继续上抛（不吞、不换家）

    // 但审计先落了：success=false + 原因
    verify(audit)
        .record(
            eq("s-1"),
            eq("deepseek"),
            any(),
            isNull(), // usage 失败为 null
            eq(false),
            contains("timeout"),
            anyLong());
  }

  @Test
  @DisplayName("调用成功：审计记录 provider/model/token 三元组/耗时/status=true，model 取 Profile 声明值")
  void success_auditRecordsAllFields() {
    Usage usage = mock(Usage.class);
    when(usage.getPromptTokens()).thenReturn(120);
    when(usage.getCompletionTokens()).thenReturn(35);
    when(usage.getTotalTokens()).thenReturn(155);
    ChatResponse resp =
        new ChatResponse(
            List.of(new Generation(new AssistantMessage("晴，15度"))),
            ChatResponseMetadata.builder().usage(usage).build());
    when(deepseek.call(any(org.springframework.ai.chat.prompt.Prompt.class))).thenReturn(resp);

    ChatResponse out = service.chat("s-9", profileUsing("deepseek"), prompt);

    assertThat(out.getResult().getOutput().getText()).isEqualTo("晴，15度");
    verify(audit)
        .record(
            eq("s-9"),
            eq("deepseek"),
            eq("deepseek-chat"), // Profile 声明值（spec Clarifications Q2）
            same(usage),
            eq(true),
            isNull(),
            anyLong());
  }

  @Test
  @DisplayName("组装失败（tool 角色未接线）：未发出的调用不记审计、不碰模型，异常原样上抛")
  void assemblyFailure_doesNotAuditNorTouchModel() {
    Prompt withToolMessage =
        new Prompt(List.of(Message.tool("http_get", "天气 JSON")), List.of()); // tool 角色第17节才接线

    assertThatThrownBy(() -> service.chat("s-1", profileUsing("deepseek"), withToolMessage))
        .isInstanceOf(UnsupportedOperationException.class);

    verifyNoInteractions(deepseek, kimi, audit); // 台账只记真实外呼（spec Clarifications Q1）
  }

  @Test
  @DisplayName("审计写入自身失败：不吞调用结果（降级契约行 6）")
  void auditWriteFailure_doesNotSwallowCallResult() {
    when(deepseek.call(any(org.springframework.ai.chat.prompt.Prompt.class)))
        .thenReturn(plainResponse("ok"));
    org.mockito.Mockito.doThrow(new RuntimeException("db locked"))
        .when(audit)
        .record(
            any(),
            any(),
            any(),
            any(),
            org.mockito.ArgumentMatchers.anyBoolean(),
            any(),
            anyLong());

    ChatResponse out = service.chat("s-1", profileUsing("deepseek"), prompt);

    assertThat(out.getResult().getOutput().getText()).isEqualTo("ok");
  }

  // ---------- US2 ----------

  @Test
  @DisplayName("按名路由_两个provider不串台（课件回归点①）")
  void routeByName_twoProvidersNoCrossover() {
    when(kimi.call(any(org.springframework.ai.chat.prompt.Prompt.class)))
        .thenReturn(plainResponse("pong"));

    service.chat("s-1", profileUsing("kimi"), prompt);

    verify(kimi, times(1)).call(any(org.springframework.ai.chat.prompt.Prompt.class));
    // deepseek 一次都没被碰——"不串台"的直接证据
    verify(deepseek, never()).call(any(org.springframework.ai.chat.prompt.Prompt.class));
  }

  @Test
  @DisplayName("重复 provider name：启动快速失败点名")
  void duplicateProviderName_failsFast() {
    OryxosProviderProperties props = new OryxosProviderProperties();
    props.setProviders(
        List.of(
            providerDef("dup", "https://a.example", "k1"),
            providerDef("dup", "https://b.example", "k2")));

    assertThatThrownBy(() -> new ProviderService(props, adapter, audit))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("dup");
  }

  private static OryxosProviderProperties.ProviderDef providerDef(
      String name, String baseUrl, String apiKey) {
    OryxosProviderProperties.ProviderDef def = new OryxosProviderProperties.ProviderDef();
    def.setName(name);
    def.setBaseUrl(baseUrl);
    def.setApiKey(apiKey);
    return def;
  }

  // ---------- US3 ----------

  @Test
  @DisplayName("带工具schema调用_请求里关闭了自动执行（课件回归点③，坑二守门）")
  void callWithToolSchema_disablesAutoExecution() {
    OryxTool httpGet = mock(OryxTool.class);
    when(httpGet.getName()).thenReturn("http_get");
    when(httpGet.getDescription()).thenReturn("GET 一个 URL");
    when(httpGet.getInputSchema())
        .thenReturn("{\"type\":\"object\",\"properties\":{\"url\":{\"type\":\"string\"}}}");
    when(deepseek.call(any(org.springframework.ai.chat.prompt.Prompt.class)))
        .thenReturn(plainResponse("需要调工具"));

    Prompt withTools = new Prompt(List.of(Message.user("查天气")), List.of(httpGet));
    service.chat("s-1", profileUsing("deepseek"), withTools);

    ArgumentCaptor<org.springframework.ai.chat.prompt.Prompt> captor =
        ArgumentCaptor.forClass(org.springframework.ai.chat.prompt.Prompt.class);
    verify(deepseek).call(captor.capture());
    OpenAiChatOptions options = (OpenAiChatOptions) captor.getValue().getOptions();

    // 自动执行必须是关的——这条红了就说明 tool 会被调两次
    assertThat(options.getInternalToolExecutionEnabled()).isFalse();
    // 工具 schema 完整送达
    assertThat(options.getToolCallbacks())
        .extracting(ToolCallback::getToolDefinition)
        .anySatisfy(
            def -> {
              assertThat(def.name()).isEqualTo("http_get");
              assertThat(def.description()).isEqualTo("GET 一个 URL");
              assertThat(def.inputSchema()).contains("\"url\"");
            });
    // Provider 全程没执行过任何工具
    verify(httpGet, never()).execute(any());
  }

  @Test
  @DisplayName("适配器回调被调用即抛（防御误开自动执行的保险丝）")
  void schemaOnlyCallback_throwsWhenExecuted() {
    OryxTool tool = mock(OryxTool.class);
    when(tool.getName()).thenReturn("t1");
    when(tool.getDescription()).thenReturn("d");
    when(tool.getInputSchema()).thenReturn("{}");

    ToolCallback callback = adapter.toSpringAiTools(List.of(tool)).get(0);

    assertThatThrownBy(() -> callback.call("{}")).isInstanceOf(UnsupportedOperationException.class);
  }

  // ---------- US4 ----------

  @Test
  @DisplayName("API key 缺失：IllegalStateException 点名 provider，提示环境变量注入")
  void missingApiKey_failsFastNamingProvider() {
    OryxosProviderProperties props = new OryxosProviderProperties();
    props.setProviders(List.of(providerDef("deepseek", "https://api.deepseek.com", "")));

    assertThatThrownBy(() -> new ProviderService(props, adapter, audit))
        .isInstanceOf(IllegalStateException.class)
        .hasMessageContaining("deepseek")
        .hasMessageContaining("环境变量");
  }

  @Test
  @DisplayName("providerNames()：返回已配置清单（FR-002 服务层查询面）")
  void providerNames_listsConfigured() {
    assertThat(service.providerNames()).containsExactlyInAnyOrder("deepseek", "kimi");
  }
}
