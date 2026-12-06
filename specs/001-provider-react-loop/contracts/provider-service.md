# Contract: ProviderService（core ⇄ provider）

抽象归 `oryxos-core`，实现归 `oryxos-provider`，装配归 `oryxos-boot`（技术方案第 10 章）。

## 接口

```java
// oryxos-core: com.oryxos.core.provider.LlmClient（ReActLoop 依赖此接口，不依赖 provider 模块实现类）
LlmResponse chat(LlmRequest request) throws ProviderException;

record LlmRequest(
    String providerName,             // Profile 解析所得，必填（C-react 传入）
    List<Message> messages,          // 全量对话历史（FR-013，不截断）
    List<ToolSchema> tools           // 可空；仅随请求下发（FR-001）
) {}

record LlmResponse(
    String content,                       // 终答文本；纯 toolCalls 时可空
    List<ToolCallIntent> toolCalls,       // name + arguments(JSON 值)，原样转达，零执行（FR-008/宪章 IV）
    Usage usage                           // input/output tokens；不可得时 Usage.UNAVAILABLE
) {}
```

## 语义规则

| 规则 | 依据 |
|---|---|
| 解析仅走 `ProviderRegistry` 显式映射；未知名 → `ProviderException(CONFIG)`，绝不回退 | FR-003/D2 |
| `UNAVAILABLE`（缺凭证）Provider 被使用时 → `ProviderException(CONFIG)` 指明缺项 | FR-005/clarify Q1 |
| 鉴权/网络/超时/配额/上游错误 → 对应 `ProviderException` 类型，message 必含 provider name+类型 | FR-004/D7 |
| 超过 `timeoutSeconds`（默认 300）强制终止，报 TIMEOUT | FR-007/clarify |
| 每次调用（含抛异常前）恰好一条 LlmCallRecord 经 AuditRecorder 落盘 | FR-016/D4 |
| MUST NOT 注册任何工具执行回调、MUST NOT 自动多轮 | 宪章 IV/D1 |

## 配置契约（application.yaml）

```yaml
oryxos:
  providers:
    - name: deepseek                 # 必填，全局唯一，重名启动失败
      model: deepseek-chat           # 必填
      api-key: ${DEEPSEEK_API_KEY}   # 环境变量引用，禁止明文
      base-url: https://api.deepseek.com   # 可选
      timeout-seconds: 300           # 可选
```

启动期：`ProviderAutoConfiguration` 逐条实例化并注册；校验失败=告警+标记不可用，不阻断启动。
