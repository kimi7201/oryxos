package com.oryxos.storage.repository;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;

import com.oryxos.storage.entity.LlmCall;
import java.time.Instant;
import java.util.Optional;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.autoconfigure.ImportAutoConfiguration;
import org.springframework.boot.autoconfigure.sql.init.SqlInitializationAutoConfiguration;
import org.springframework.boot.test.autoconfigure.jdbc.AutoConfigureTestDatabase;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;
import org.springframework.dao.DataIntegrityViolationException;
import org.springframework.test.context.TestPropertySource;

/**
 * 第16节 harness：llm_calls 手工建表脚本 + 实体映射验证（课件"验收 harness"表第四行）。
 *
 * <p>验收点：脚本建出的表能存能读；success（status）/error_message 两列真实存在且可空性符合契约。 ddl-auto=none，表结构唯一来源是
 * classpath:schema-oryxos.sql（research R5）。
 */
@DataJpaTest
@AutoConfigureTestDatabase(replace = AutoConfigureTestDatabase.Replace.NONE)
@ImportAutoConfiguration(SqlInitializationAutoConfiguration.class)
@TestPropertySource(
    properties = {
      "spring.datasource.url=jdbc:sqlite:target/llmcall-repo-test.db",
      "spring.datasource.driver-class-name=org.sqlite.JDBC",
      "spring.jpa.hibernate.ddl-auto=none",
      "spring.jpa.properties.hibernate.dialect=org.hibernate.community.dialect.SQLiteDialect",
      "spring.jpa.database-platform=org.hibernate.community.dialect.SQLiteDialect",
      "spring.sql.init.mode=always",
      "spring.sql.init.schema-locations=classpath:schema-oryxos.sql",
      "spring.jpa.defer-datasource-initialization=true",
      "spring.test.database.replace=none"
    })
class LlmCallRepositoryTest {

  @Autowired private LlmCallRepository repository;

  private LlmCall newRow(String callId, String status) {
    Instant now = Instant.parse("2026-12-14T08:00:00Z");
    return new LlmCall(
        callId,
        "cli:u1:default",
        "deepseek",
        "deepseek-chat",
        120,
        35,
        155,
        2300L,
        status,
        null,
        now.toString(),
        now.plusMillis(2300).toString());
  }

  @Test
  @DisplayName("成功记录：写入后可按主键读回，字段逐一对齐")
  void saveAndFind_successRoundtrip() {
    repository.save(newRow("c-1", "success"));

    Optional<LlmCall> found = repository.findById("c-1");
    assertThat(found).isPresent();
    LlmCall call = found.get();
    assertThat(call.getSessionId()).isEqualTo("cli:u1:default");
    assertThat(call.getProvider()).isEqualTo("deepseek");
    assertThat(call.getModel()).isEqualTo("deepseek-chat");
    assertThat(call.getPromptTokens()).isEqualTo(120);
    assertThat(call.getCompletionTokens()).isEqualTo(35);
    assertThat(call.getTotalTokens()).isEqualTo(155);
    assertThat(call.getLatencyMs()).isEqualTo(2300L);
    assertThat(call.getStatus()).isEqualTo("success");
  }

  @Test
  @DisplayName("失败记录：error_message 列真实可用，token 三元组允许 NULL")
  void saveAndFind_errorRowWithNullTokens() {
    Instant now = Instant.now();
    LlmCall failed =
        new LlmCall(
            "c-2",
            "cli:u1:default",
            "kimi",
            "moonshot-v1-8k",
            null,
            null,
            null,
            50L,
            "error",
            "connect timeout",
            now.toString(),
            now.toString());
    repository.save(failed);

    LlmCall found = repository.findById("c-2").orElseThrow();
    assertThat(found.getStatus()).isEqualTo("error");
    assertThat(found.getErrorMessage()).contains("timeout");
    assertThat(found.getTotalTokens()).isNull();
  }

  @Test
  @DisplayName("status 列 NOT NULL 约束生效（脚本契约落实）")
  void statusColumn_isNotNull() {
    LlmCall invalid = newRow("c-3", null);

    assertThatThrownBy(
            () -> {
              repository.saveAndFlush(invalid);
              repository.delete(invalid); // 兜底清理，避免脏行影响同库其他用例
            })
        .isInstanceOf(DataIntegrityViolationException.class);
  }
}
