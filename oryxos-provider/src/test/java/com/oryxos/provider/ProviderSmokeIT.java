package com.oryxos.provider;

import static org.assertj.core.api.Assertions.assertThat;

import com.oryxos.core.model.Message;
import com.oryxos.core.model.Prompt;
import com.oryxos.core.profile.Profile;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Tag;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.EnabledIfEnvironmentVariable;
import org.springframework.ai.chat.metadata.Usage;
import org.springframework.ai.chat.model.ChatResponse;

/**
 * 第16节 集成冒烟（课件 harness：碰真实网络，仅本地手动）。
 *
 * <p>运行：{@code mvn test -pl oryxos-provider -Dtest=ProviderSmokeIT -Dsurefire.excludedGroups=}（先
 * export DEEPSEEK_API_KEY）。 缺 key 自动跳过不失败（research 消解记录）。
 *
 * <p>验证"key 对、依赖对、协议真的通"——harness 判不了的部分。llm_calls 物理落行属 boot 装配后的人工步骤 （quickstart.md 第 2
 * 步），此处以内存审计替身验证 record 语义。
 */
@Tag("integration")
@EnabledIfEnvironmentVariable(named = "DEEPSEEK_API_KEY", matches = ".+")
class ProviderSmokeIT {

  @Test
  @DisplayName("真调 DeepSeek：拿到非空回复，且审计以 success=true 记录 token 用量")
  void realCall_returnsTextAndAuditsSuccess() {
    AtomicReference<LlmCallAudit.AuditEntry> captured = new AtomicReference<>();
    LlmCallAudit recordingAudit =
        (sessionId, provider, model, usage, success, errorMessage, latencyMs) ->
            captured.set(
                new LlmCallAudit.AuditEntry(
                    sessionId, provider, model, usage, success, errorMessage, latencyMs));

    OryxosProviderProperties props = new OryxosProviderProperties();
    OryxosProviderProperties.ProviderDef def = new OryxosProviderProperties.ProviderDef();
    def.setName("deepseek");
    def.setBaseUrl("https://api.deepseek.com");
    def.setApiKey(System.getenv("DEEPSEEK_API_KEY"));
    props.setProviders(List.of(def));

    ProviderService service = new ProviderService(props, new ToolSchemaAdapter(), recordingAudit);
    Profile profile =
        new Profile(
            "smoke",
            null,
            null,
            null,
            "deepseek",
            "deepseek-chat",
            0.1,
            List.of(),
            List.of(),
            List.of(),
            List.of(),
            List.of(),
            null,
            null);

    ChatResponse resp =
        service.chat(
            "smoke-session", profile, new Prompt(List.of(Message.user("只回复两个字：收到")), List.of()));

    assertThat(resp.getResult().getOutput().getText()).isNotBlank();

    LlmCallAudit.AuditEntry entry = captured.get();
    assertThat(entry).isNotNull();
    assertThat(entry.sessionId()).isEqualTo("smoke-session");
    assertThat(entry.provider()).isEqualTo("deepseek");
    assertThat(entry.model()).isEqualTo("deepseek-chat");
    assertThat(entry.success()).isTrue();
    assertThat(entry.errorMessage()).isNull();
    assertThat(entry.usage()).extracting(Usage::getTotalTokens).isNotNull();
    assertThat(entry.latencyMs()).isPositive();
  }
}
