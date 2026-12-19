package com.oryxos.core.profile;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.yaml.snakeyaml.Yaml;

/**
 * 从 .oryxos/profiles/ 加载 Profile YAML 并做本节合法性校验（技术方案 8.2，第16节）。
 *
 * <p>本节只激活两条校验（research R7）：必填项（name、provider.name、provider.model）与 "provider 名必须命中全局层已配置清单"；
 * 其余字段透传不校验，规则归各自后续节。坏 Profile 记错误日志、不阻断其余加载与启动（技术方案 8.2 原文）。
 *
 * <p>字符串值支持 ${ENV_VAR:default} 占位，加载时从环境变量解析（ConfigLoader 基础版语义，技术方案 9 章）。
 */
public class ProfileLoader {

  private static final Logger log = LoggerFactory.getLogger(ProfileLoader.class);

  /** ${NAME} 或 ${NAME:default}；NAME 为 shell 变量名形态。 */
  private static final Pattern PLACEHOLDER =
      Pattern.compile("^\\$\\{([A-Za-z_][A-Za-z0-9_]*)(?::(.*))?}$");

  private final Path profilesDir;
  private final Set<String> knownProviderNames;
  private final List<String> errors = new ArrayList<>();

  /**
   * @param profilesDir 工作区 profiles 目录（通常为 .oryxos/profiles）
   * @param knownProviderNames 全局层已配置的 provider 名集合（Provider 模块提供，本类不依赖它）
   */
  public ProfileLoader(Path profilesDir, Set<String> knownProviderNames) {
    this.profilesDir = profilesDir;
    this.knownProviderNames = knownProviderNames;
  }

  /**
   * 扫描目录下全部 *.yaml / *.yml 并解析。
   *
   * @return 合法 Profile 列表（按文件名排序）；非法条目见 {@link #getErrors()}
   */
  public List<Profile> load() {
    errors.clear();
    if (!Files.isDirectory(profilesDir)) {
      log.warn("profiles 目录不存在，按无 Profile 处理：{}", profilesDir);
      return List.of();
    }
    List<Path> yamlFiles;
    try (Stream<Path> stream = Files.list(profilesDir)) {
      yamlFiles =
          stream
              .filter(p -> baseName(p).endsWith(".yaml") || baseName(p).endsWith(".yml"))
              .sorted()
              .toList();
    } catch (IOException e) {
      errors.add(profilesDir + ": 目录读取失败 " + e.getMessage());
      log.error("无法读取 profiles 目录 {}", profilesDir, e);
      return List.of();
    }

    List<Profile> result = new ArrayList<>();
    for (Path file : yamlFiles) {
      parseOne(file).ifPresent(result::add);
    }
    return List.copyOf(result);
  }

  /** 加载期错误清单（含文件名与原因），供启动报告与测试断言。 */
  public List<String> getErrors() {
    return List.copyOf(errors);
  }

  /** Path.getFileName() 契约上可空（SpotBugs NP 防线）：回退整路径字符串。 */
  private static String baseName(Path path) {
    Path name = path.getFileName();
    return name != null ? name.toString() : path.toString();
  }

  private Optional<Profile> parseOne(Path file) {
    String fileName = baseName(file);
    try {
      Object raw = new Yaml().load(Files.readString(file));
      Map<String, Object> root = asMap(resolvePlaceholders(raw), "顶层");

      String name = requireText(root, "name");
      Map<String, Object> provider = asMap(requireNode(root, "provider"), "provider");
      String providerName = requireText(provider, "name");
      String model = requireText(provider, "model");
      if (!knownProviderNames.contains(providerName)) {
        throw new IllegalArgumentException("引用的 provider 不存在于全局配置: " + providerName);
      }

      Map<String, Object> identity = asMapOptional(root.get("identity"));
      Map<String, Object> settings = asMapOptional(root.get("settings"));

      Profile profile =
          new Profile(
              name,
              text(root.get("description")),
              text(identity.get("agent_name")),
              text(identity.get("prompt")),
              providerName,
              model,
              doubleValue(provider.get("temperature")),
              stringList(root.get("tools")),
              stringList(root.get("skills")),
              stringList(root.get("mcp_servers")),
              stringList(root.get("channels")),
              stringList(root.get("bootstrap")),
              intValue(settings.get("max_iterations")),
              intValue(settings.get("max_history_turns")));
      return Optional.of(profile);
    } catch (IOException | RuntimeException e) {
      String message = fileName + ": " + e.getMessage();
      errors.add(message);
      log.error("Profile 加载失败（不阻断启动）{}", message);
      return Optional.empty();
    }
  }

  private Object resolvePlaceholders(Object node) {
    if (node instanceof Map<?, ?> map) {
      Map<String, Object> out = new java.util.LinkedHashMap<>();
      map.forEach((k, v) -> out.put(String.valueOf(k), resolvePlaceholders(v)));
      return out;
    }
    if (node instanceof List<?> list) {
      List<Object> out = new ArrayList<>(list.size());
      list.forEach(item -> out.add(resolvePlaceholders(item)));
      return out;
    }
    if (node instanceof String str) {
      Matcher m = PLACEHOLDER.matcher(str);
      if (m.matches()) {
        String env = System.getenv(m.group(1));
        if (env != null) {
          return env;
        }
        return m.group(2) != null ? m.group(2) : "";
      }
    }
    return node;
  }

  @SuppressWarnings("unchecked")
  private static Map<String, Object> asMap(Object node, String what) {
    if (!(node instanceof Map)) {
      throw new IllegalArgumentException(what + " 段缺失或不是映射结构");
    }
    return (Map<String, Object>) node;
  }

  private static Map<String, Object> asMapOptional(Object node) {
    return node instanceof Map ? asMap(node, "optional") : Map.of();
  }

  private static Object requireNode(Map<String, Object> map, String key) {
    Object node = map.get(key);
    if (node == null) {
      throw new IllegalArgumentException("缺少必填段: " + key);
    }
    return node;
  }

  private static String requireText(Map<String, Object> map, String key) {
    String value = text(map.get(key));
    if (value == null || value.isBlank()) {
      throw new IllegalArgumentException("缺少必填字段: " + key);
    }
    return value;
  }

  private static String text(Object node) {
    return node == null ? null : String.valueOf(node);
  }

  private static List<String> stringList(Object node) {
    if (node instanceof List<?> list) {
      return list.stream().map(String::valueOf).toList();
    }
    return List.of();
  }

  private static Integer intValue(Object node) {
    return node instanceof Number n ? n.intValue() : null;
  }

  private static Double doubleValue(Object node) {
    return node instanceof Number n ? n.doubleValue() : null;
  }
}
