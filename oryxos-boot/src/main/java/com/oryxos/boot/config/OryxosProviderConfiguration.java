package com.oryxos.boot.config;

import com.oryxos.core.profile.ProfileLoader;
import com.oryxos.core.profile.ProfileRegistry;
import com.oryxos.provider.LlmCallAudit;
import com.oryxos.provider.OryxosProviderProperties;
import com.oryxos.provider.ProviderService;
import com.oryxos.provider.ToolSchemaAdapter;
import java.nio.file.Path;
import java.util.Objects;
import java.util.Set;
import java.util.stream.Collectors;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

/**
 * 第16节装配：ProviderService（显式映射表，技术方案 3.2）与 ProfileRegistry（启动装载，技术方案 8.2）。
 *
 * <p>ProfileLoader 校验所需的"已配置 provider 名集合"从全局层取——core 保持对 provider 零依赖， 方向由 boot 装配（plan §Structure
 * Decision）。ToolSchemaAdapter 经组件扫描注册。
 */
@Configuration
@EnableConfigurationProperties(OryxosProviderProperties.class)
public class OryxosProviderConfiguration {

  private static final Logger log = LoggerFactory.getLogger(OryxosProviderConfiguration.class);

  @Bean
  public ProviderService providerService(
      OryxosProviderProperties props, ToolSchemaAdapter adapter, LlmCallAudit audit) {
    ProviderService service = new ProviderService(props, adapter, audit);
    log.info("Provider 显式映射表就位：{}", service.providerNames());
    return service;
  }

  @Bean
  public ProfileRegistry profileRegistry(OryxosProviderProperties props) {
    Set<String> knownProviderNames =
        props.getProviders().stream()
            .map(OryxosProviderProperties.ProviderDef::getName)
            .filter(Objects::nonNull)
            .collect(Collectors.toSet());
    ProfileLoader loader = new ProfileLoader(Path.of(".oryxos", "profiles"), knownProviderNames);
    ProfileRegistry registry = new ProfileRegistry(loader.load());
    for (String error : loader.getErrors()) {
      log.warn("启动时 Profile 装载问题已记录（不阻断启动）：{}", error);
    }
    log.info("ProfileRegistry 就位：{}", registry.names());
    return registry;
  }
}
