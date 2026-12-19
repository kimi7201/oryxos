package com.oryxos.provider;

import java.util.ArrayList;
import java.util.List;
import org.springframework.boot.context.properties.ConfigurationProperties;

/**
 * 全局层 Provider 配置绑定（第16节课件第一步；键契约 contracts/config-schema.md §1）。
 *
 * <p>声明实例接了哪些 provider、凭证从哪注入——只解决"连不连得上"； 用哪个模型/温度归 Profile 层（spec Clarifications Q2）。
 */
@ConfigurationProperties(prefix = "oryxos")
public class OryxosProviderProperties {

  /** provider 声明列表；允许为空（无 key 环境仍可启动跑单测）。 */
  private List<ProviderDef> providers = new ArrayList<>();

  public List<ProviderDef> getProviders() {
    return providers;
  }

  public void setProviders(List<ProviderDef> providers) {
    this.providers = providers != null ? providers : new ArrayList<>();
  }

  /** 单个 provider 声明：name 全局唯一、baseUrl 必填、apiKey 由环境变量占位解析而来。 */
  public static class ProviderDef {

    private String name;
    private String baseUrl;
    private String apiKey;

    public String getName() {
      return name;
    }

    public void setName(String name) {
      this.name = name;
    }

    public String getBaseUrl() {
      return baseUrl;
    }

    public void setBaseUrl(String baseUrl) {
      this.baseUrl = baseUrl;
    }

    public String getApiKey() {
      return apiKey;
    }

    public void setApiKey(String apiKey) {
      this.apiKey = apiKey;
    }
  }
}
