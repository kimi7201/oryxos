package com.oryxos.core.profile;

import static org.assertj.core.api.Assertions.assertThat;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * 第16节 harness：ProfileLoader 验收（课件"验收 harness"表第一行）。 覆盖：合法 YAML 全字段解析 / 引用不存在的 provider 报错清晰 /
 * 坏文件不阻断其余加载 / ${ENV:} 占位解析。
 */
class ProfileLoaderTest {

  @TempDir Path profilesDir;

  private static final Set<String> KNOWN_PROVIDERS = Set.of("deepseek", "kimi");

  @BeforeEach
  void cleanDir() throws IOException {
    try (var files = Files.list(profilesDir)) {
      for (Path f : files.toList()) {
        Files.delete(f);
      }
    }
  }

  private void write(String fileName, String yaml) throws IOException {
    Files.writeString(profilesDir.resolve(fileName), yaml);
  }

  @Test
  @DisplayName("合法 YAML 全字段解析")
  void load_parsesAllFieldsIntoProfile() throws IOException {
    write(
        "ops.yaml",
        """
        name: ops-agent
        description: 运维助手
        identity:
          agent_name: OpsBot
          prompt: 你是运维助手。
        provider:
          name: deepseek
          model: deepseek-chat
          temperature: 0.3
        tools: [http_get, read_file]
        skills: [daily-pr-digest]
        mcp_servers: [github-mcp]
        channels: [cli]
        bootstrap: [AGENTS.md, SOUL.md]
        settings:
          max_iterations: 8
          max_history_turns: 30
        """);

    ProfileLoader loader = new ProfileLoader(profilesDir, KNOWN_PROVIDERS);
    List<Profile> profiles = loader.load();

    assertThat(profiles).hasSize(1);
    Profile p = profiles.get(0);
    assertThat(p.name()).isEqualTo("ops-agent");
    assertThat(p.description()).isEqualTo("运维助手");
    assertThat(p.agentName()).isEqualTo("OpsBot");
    assertThat(p.prompt()).isEqualTo("你是运维助手。");
    assertThat(p.providerName()).isEqualTo("deepseek");
    assertThat(p.model()).isEqualTo("deepseek-chat");
    assertThat(p.temperature()).isEqualTo(0.3);
    assertThat(p.tools()).containsExactly("http_get", "read_file");
    assertThat(p.skills()).containsExactly("daily-pr-digest");
    assertThat(p.mcpServers()).containsExactly("github-mcp");
    assertThat(p.channels()).containsExactly("cli");
    assertThat(p.bootstrapFiles()).containsExactly("AGENTS.md", "SOUL.md");
    assertThat(p.maxIterations()).isEqualTo(8);
    assertThat(p.maxHistoryTurns()).isEqualTo(30);
    assertThat(loader.getErrors()).isEmpty();
  }

  @Test
  @DisplayName("引用不存在的 provider：报错点名，坏 Profile 不入库")
  void load_unknownProviderReference_reportedClearly() throws IOException {
    write(
        "bad.yaml",
        """
        name: bad-agent
        provider:
          name: glm
          model: glm-4
        """);
    write(
        "good.yaml",
        """
        name: good-agent
        provider:
          name: kimi
          model: moonshot-v1-8k
        """);

    ProfileLoader loader = new ProfileLoader(profilesDir, KNOWN_PROVIDERS);
    List<Profile> profiles = loader.load();

    assertThat(profiles).extracting(Profile::name).containsExactly("good-agent");
    assertThat(loader.getErrors())
        .anySatisfy(err -> assertThat(err).contains("bad.yaml").contains("glm"));
  }

  @Test
  @DisplayName("坏文件（YAML 语法错误）不阻断其余加载")
  void load_brokenFile_doesNotBlockOthers() throws IOException {
    write("broken.yaml", "name: x\n  bad-indent-here: [unclosed");
    write(
        "fine.yaml",
        """
        name: fine-agent
        provider:
          name: deepseek
          model: deepseek-chat
        """);

    ProfileLoader loader = new ProfileLoader(profilesDir, KNOWN_PROVIDERS);
    List<Profile> profiles = loader.load();

    assertThat(profiles).extracting(Profile::name).containsExactly("fine-agent");
    assertThat(loader.getErrors()).hasSize(1);
    assertThat(loader.getErrors().get(0)).contains("broken.yaml");
  }

  @Test
  @DisplayName("${ENV:} 占位符解析：未设置的环境变量回退到默认值，不残留占位符")
  void load_envPlaceholder_resolvedWithFallback() throws IOException {
    // 进程内无法注入环境变量（Windows），此处验证占位符解析机制本身：
    // 未定义变量走 ${VAR:default} 的 default；PATH 在 Windows/Linux CI 均存在，验证"取值非占位原文"。
    write(
        "ph.yaml",
        """
        name: ph-agent
        provider:
          name: deepseek
          model: ${ORXYX_NOT_SET_VAR_12345:deepseek-fallback-model}
        identity:
          prompt: ${PATH}
        """);

    ProfileLoader loader = new ProfileLoader(profilesDir, KNOWN_PROVIDERS);
    List<Profile> profiles = loader.load();

    assertThat(profiles).hasSize(1);
    assertThat(profiles.get(0).model()).isEqualTo("deepseek-fallback-model");
    assertThat(profiles.get(0).prompt()).isNotEqualTo("${PATH}").isNotBlank();
  }

  @Test
  @DisplayName("目录不存在：空结果 + 不报错（骨架期无 profiles 可启动）")
  void load_missingDirectory_returnsEmpty() {
    ProfileLoader loader = new ProfileLoader(profilesDir.resolve("nope"), KNOWN_PROVIDERS);

    assertThat(loader.load()).isEmpty();
    assertThat(loader.getErrors()).isEmpty();
  }

  @Test
  @DisplayName("缺 name 或缺 provider.model 的 Profile 记错误不入库")
  void load_missingRequiredFields_skippedWithErrors() throws IOException {
    write("noprovider.yaml", "name: x-agent\n");
    write("noname.yaml", "provider:\n  name: deepseek\n  model: m\n");

    ProfileLoader loader = new ProfileLoader(profilesDir, KNOWN_PROVIDERS);

    assertThat(loader.load()).isEmpty();
    assertThat(loader.getErrors()).hasSize(2);
  }

  @Test
  @DisplayName("ProfileRegistry：按 name 查找，未命中返回空")
  void registry_lookupByName() {
    Profile p =
        new Profile(
            "solo",
            null,
            null,
            null,
            "deepseek",
            "deepseek-chat",
            null,
            List.of(),
            List.of(),
            List.of(),
            List.of(),
            List.of(),
            null,
            null);
    ProfileRegistry registry = new ProfileRegistry(List.of(p));

    assertThat(registry.get("solo")).isPresent();
    assertThat(registry.get("missing")).isEmpty();
    assertThat(registry.names()).containsExactly("solo");
  }
}
