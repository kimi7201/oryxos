package com.oryxos.provider;

import com.oryxos.core.model.Message;
import com.oryxos.core.model.Prompt;
import com.oryxos.core.profile.Profile;
import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.ai.chat.messages.AssistantMessage;
import org.springframework.ai.chat.messages.SystemMessage;
import org.springframework.ai.chat.messages.UserMessage;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatModel;
import org.springframework.ai.chat.model.ChatResponse;
import org.springframework.ai.openai.OpenAiChatModel;
import org.springframework.ai.openai.OpenAiChatOptions;
import org.springframework.ai.openai.api.OpenAiApi;
import org.springframework.ai.tool.ToolCallback;

/**
 * 核心能力一（技术方案 3.1/3.2）：统一管理所有 LLM Provider，对 ReAct 循环屏蔽厂商差异。
 *
 * <p>关键设计（坑一，constitution 原则四）：维护 <b>provider name → ChatModel 的显式映射</b>（构造期逐条 put）， 禁止扫描容器内
 * ChatModel Bean——多 Provider 类型相同会有歧义。
 *
 * <p>关键边界（坑二，constitution 原则四 NON-NEGOTIABLE）：请求 options 显式 internalToolExecutionEnabled(false)，
 * 工具只翻译不执行，模型返回的 tool 意图原样交回上层（ReActLoop + ToolExecutor 控制调度）。
 *
 * <p>审计（constitution 原则六）：每次实际发出的调用成败都经 {@link LlmCallAudit} 落 llm_calls； 调用失败先留痕、再原样上抛，不做
 * fallback/重试（技术方案 3.3）。
 */
public class ProviderService {

  private static final Logger log = LoggerFactory.getLogger(ProviderService.class);

  /** provider name（deepseek / qwen / kimi ...）→ 底层 ChatModel，显式映射、不可变。 */
  private final Map<String, ChatModel> providerMap;

  private final ToolSchemaAdapter adapter;
  private final LlmCallAudit audit;

  /** 生产装配入口：按全局层配置逐条创建 ChatModel 并建表（坑一解法，research R1）。 */
  public ProviderService(
      OryxosProviderProperties props, ToolSchemaAdapter adapter, LlmCallAudit audit) {
    this(buildProviderMap(props), adapter, audit);
  }

  /** 直接注入映射表（第16节 harness 测试用：mock 双 ChatModel 验按名路由不串台）。 */
  public ProviderService(
      Map<String, ChatModel> providerMap, ToolSchemaAdapter adapter, LlmCallAudit audit) {
    this.providerMap = Map.copyOf(providerMap);
    this.adapter = adapter;
    this.audit = audit;
  }

  /** 已配置 provider 名清单（spec FR-002 服务层查询面）。 */
  public List<String> providerNames() {
    return List.copyOf(providerMap.keySet());
  }

  /**
   * 发起一次 LLM 调用（课件第三步主链路）。
   *
   * @param sessionId 关联会话，审计落 llm_calls 用
   * @param profile Agent 配置：provider.name 路由、model/temperature 调用参数
   * @param prompt 消息序列 + 本次可用工具（工具仅翻译不执行）
   * @return 模型响应原样交回；可能含 tool 调用意图，执行归上层
   */
  @SuppressFBWarnings(
      value = "THROWS_METHOD_THROWS_RUNTIMEEXCEPTION",
      justification = "核心阶段无 fallback：模型侧失败原样上抛是 spec FR-012/课件第三步的硬性语义")
  public ChatResponse chat(String sessionId, Profile profile, Prompt prompt) {
    ChatModel model = providerMap.get(profile.providerName()); // 按名字取模型（坑一：查显式表）
    if (model == null) {
      throw new ProviderNotFoundException(profile.providerName());
    }

    // 组装失败＝未发出：不记 llm_calls（spec Clarifications Q1），异常原样上抛由日志通道留痕
    var request = buildRequest(profile, prompt);
    long startedAt = System.currentTimeMillis();
    try {
      ChatResponse resp = model.call(request);
      Usage usage = resp.getMetadata().getUsage();
      recordAuditQuietly(sessionId, profile, usage, true, null, startedAt);
      return resp;
    } catch (RuntimeException e) {
      // 调用失败也留痕，再把错误抛给上层处理（课件第三步；不吞、不重试、不换家）
      recordAuditQuietly(sessionId, profile, null, false, e.getMessage(), startedAt);
      throw e;
    }
  }

  private org.springframework.ai.chat.prompt.Prompt buildRequest(Profile profile, Prompt prompt) {
    List<org.springframework.ai.chat.messages.Message> messages = new ArrayList<>();
    for (Message message : prompt.messages()) {
      messages.add(toSpringAiMessage(message));
    }

    OpenAiChatOptions.Builder options =
        OpenAiChatOptions.builder().internalToolExecutionEnabled(false); // 坑二：关自动执行
    if (profile.model() != null) {
      options.model(profile.model());
    }
    if (profile.temperature() != null) {
      options.temperature(profile.temperature());
    }
    List<ToolCallback> tools = adapter.toSpringAiTools(prompt.availableTools()); // 只翻译，不执行
    if (!tools.isEmpty()) {
      options.toolCallbacks(tools);
    }
    return new org.springframework.ai.chat.prompt.Prompt(messages, options.build());
  }

  private static org.springframework.ai.chat.messages.Message toSpringAiMessage(Message message) {
    String role = message.role();
    if (Message.ROLE_SYSTEM.equals(role)) {
      return new SystemMessage(message.content());
    }
    if (Message.ROLE_USER.equals(role)) {
      return new UserMessage(message.content());
    }
    if (Message.ROLE_ASSISTANT.equals(role)) {
      return new AssistantMessage(message.content());
    }
    // tool 角色回写随第17节 ReActLoop/ToolExecutor 一并接管（OryxOS tool 消息含 toolName 语义）
    throw new UnsupportedOperationException("tool 角色消息回写归第17节（ReActLoop）实现");
  }

  /** 审计写入自身失败不得吞掉调用结果或原始异常（contracts 行为契约行 6，research R5 降级）。 */
  private void recordAuditQuietly(
      String sessionId,
      Profile profile,
      Usage usage,
      boolean success,
      String errorMessage,
      long startedAt) {
    try {
      audit.record(
          sessionId,
          profile.providerName(),
          profile.model(),
          usage,
          success,
          errorMessage,
          System.currentTimeMillis() - startedAt);
    } catch (RuntimeException e) {
      log.error(
          "llm_calls 审计写入失败（不影响调用结果）：session={} provider={}", sessionId, profile.providerName(), e);
    }
  }

  private static Map<String, ChatModel> buildProviderMap(OryxosProviderProperties props) {
    Map<String, ChatModel> map = new LinkedHashMap<>();
    for (OryxosProviderProperties.ProviderDef def : props.getProviders()) {
      String name = def.getName();
      if (name == null || name.isBlank()) {
        throw new IllegalStateException("存在未命名（name 为空）的 provider 配置项");
      }
      if (map.containsKey(name)) {
        throw new IllegalStateException("Provider 名称重复: " + name + "（全局必须唯一）");
      }
      if (def.getBaseUrl() == null || def.getBaseUrl().isBlank()) {
        throw new IllegalStateException("Provider " + name + " 的 base-url 未配置");
      }
      if (def.getApiKey() == null || def.getApiKey().isBlank()) {
        throw new IllegalStateException("Provider " + name + " 的 API key 未配置（请在环境变量中注入后重试）");
      }
      map.put(
          name,
          OpenAiChatModel.builder()
              .openAiApi(
                  OpenAiApi.builder().baseUrl(def.getBaseUrl()).apiKey(def.getApiKey()).build())
              .build());
    }
    return map;
  }
}
