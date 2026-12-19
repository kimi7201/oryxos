package com.oryxos.provider;

/**
 * Profile 引用的 provider 名不在显式映射表（第16节课件第三步；spec FR-005）。
 *
 * <p>核心阶段不做 fallback：该错误原样上抛给调用方，不做任何自动换家。
 */
public class ProviderNotFoundException extends RuntimeException {

  public ProviderNotFoundException(String providerName) {
    super("Unknown provider: " + providerName);
  }

  public String getProviderName() {
    return getMessage().substring("Unknown provider: ".length());
  }
}
