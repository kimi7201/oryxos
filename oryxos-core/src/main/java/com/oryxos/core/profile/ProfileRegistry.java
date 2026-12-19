package com.oryxos.core.profile;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

/**
 * Profile 的内存索引（技术方案 8.2）：按 name 快速查找。Channel 接收消息时经它拿到具体 Profile。
 *
 * <p>运行时注册（profile create/reload 后热更新）归后续节，本节只有启动装载一条注册路径。
 */
public class ProfileRegistry {

  private final Map<String, Profile> byName = new LinkedHashMap<>();

  public ProfileRegistry(List<Profile> profiles) {
    for (Profile profile : profiles) {
      byName.put(profile.name(), profile);
    }
  }

  /** 按 name 查找；未命中返回空，由调用方决定报错语义。 */
  public Optional<Profile> get(String name) {
    return Optional.ofNullable(byName.get(name));
  }

  public List<String> names() {
    return List.copyOf(byName.keySet());
  }
}
