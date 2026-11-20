# 能力一 · 对接 LLM（Provider 抽象）

LLM 调用的复杂度都被 Spring AI Alibaba 吸收；OryxOS 只做一层薄包装，把 ChatClient 转成内部 `ProviderService` 抽象。**Agent 不感知具体调的是哪家模型，运行时切换无 lock-in。**

## 支持哪些模型

DeepSeek、通义、文心、Kimi、智谱、混元、豆包、Anthropic、OpenAI……凡是 Spring AI / Spring AI Alibaba 有 connector 的主流模型都接。OpenAI 兼容协议是事实标准：Provider 实现这套协议就能直接接。也能接企业本地推理（Ollama、vLLM），数据不出企业。

## 关键设计：显式 name 映射

多 Provider 并存时，容器里有多个同类型 ChatModel Bean——按类型扫描必有歧义。OryxOS 坚持：

```
application.yaml 声明 provider name（deepseek / qwen / kimi …）
        ↓ 启动时建立
ProviderService: Map<providerName, ChatModel>   ← 显式映射，不靠类型扫描
        ↓ Profile 通过
provider: { name: deepseek, model: deepseek-chat }
```

## 边界（重要）

Spring AI 在 OryxOS 里**只做协议适配器和 schema 生成器，不做循环引擎**——自动 tool 执行被禁用，Tool 调度完全归 ReAct 循环。详见[技术方案 1.1 决策二](https://github.com/kimi7201/oryxos/blob/main/doc/技术方案.md)。

## 核心阶段做到哪一步

- ✅ 多 Provider 配置 + 显式映射 + Function Calling 协议转换
- ✅ 成本透明基础版：每次调用记录 token / Provider / 模型，落 `llm_calls` 表
- ⏳ 扩展阶段：fallback 链路、circuit breaker、hedge racing、成本看板
