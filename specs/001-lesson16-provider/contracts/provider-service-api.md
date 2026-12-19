# Contract: ProviderService 对内服务接口

**Audience**: oryxos-core 的 ReActLoop（第 17 节）及测试。**不是** HTTP API。

## 接口面（本节对外只露这些）

```java
// com.oryxos.provider.ProviderService
public ChatResponse chat(String sessionId, Profile profile, Prompt prompt);
// Prompt = 上层组装好的待发消息集合 + 本次可用 List<OryxTool>（core 类型）
// 返回：Spring AI ChatResponse 原样交回（含可能的 tool_calls 意图，不执行）

public List<String> providerNames(); // 已配置 provider 名清单（FR-002 查询面，服务层）
```

## 行为契约

| 条件 | 结果 |
| --- | --- |
| `profile.provider.name` 在映射表中 | 路由到对应 ChatModel 发起**一次**同步调用；`model`/`temperature` 取 Profile 值覆盖 options |
| 名称未命中 | 抛 `ProviderNotFoundException`，message 含该名称；**0 次**网络调用、**0 条** llm_calls 记录 |
| 请求组装失败（消息/工具 schema 转换抛错，未发出） | 异常原样上抛；**0 次**网络调用、**0 条** llm_calls（台账只记真实外呼，spec Clarifications Q1） |
| ChatModel 调用抛任何 RuntimeException | 先写 llm_calls（status=error, error_message=原因），再**原样上抛**；不重试、不换家 |
| 调用成功 | 先写 llm_calls（token 三元组+latency+status=success），再返回 ChatResponse；响应含 tool_calls 时意图完整保留 |
| prompt 携带 OryxTool 清单 | 请求 options 内工具 schema 完整；自动执行开关为关闭（`internalToolExecutionEnabled=false`，R2）；任何工具执行路径不存在（R3 回调抛异常保险） |
| llm_calls 写入自身失败 | ERROR 日志含条目全文；不影响返回值或原始异常上抛（R 消解记录） |

## 禁止面（负契约）

- 不得存在 `getBeansOfType(ChatModel.class)` / 注入 `Map<String, ChatModel>` 容器收集等类型扫描路径（坑一）。
- 不得引入 ChatClient 自动 tool 回环（坑二）。
- 不得实现 fallback/hedge/重试/熔断（spec 边界）。
- `chat` 之外不得新增 public 方法暴露底层 ChatModel。

## 错误类型

| 异常 | 触发 |
| --- | --- |
| `ProviderNotFoundException`（provider 包新建，RuntimeException） | 名称未命中（FR-005） |
| `IllegalStateException` | 启动期凭证缺失/provider name 重复（FR-001/011） |
| Spring AI 运行时异常 | 网络/模型侧错误，原样透传（FR-012） |
