# Capability 1 · LLM Providers

Spring AI Alibaba absorbs the complexity of LLM calls; OryxOS wraps it in a thin `ProviderService`. **Agents never know which vendor they're talking to — switch at runtime with no lock-in.**

## Supported models

DeepSeek, Qwen, Wenxin, Kimi, GLM, Hunyuan, Doubao, Anthropic, OpenAI… anything with a Spring AI / Alibaba connector; the OpenAI-compatible protocol is the de-facto standard. Local inference (Ollama, vLLM) keeps data fully on-prem.

## Key design: explicit name mapping

With multiple providers, identical-typed ChatModel beans make type-scanning ambiguous. OryxOS keeps an explicit `Map<providerName, ChatModel>` built at startup; Profiles reference by name.

## Boundary

Spring AI acts only as **protocol adapter + schema generator, never the loop engine** — its automatic tool execution is disabled; tool scheduling belongs to ReActLoop + ToolExecutor.

## Core phase scope

- ✅ multi-provider config, explicit mapping, Function Calling conversion
- ✅ basic cost transparency: every call recorded (tokens/provider/model) into `llm_calls`
- ⏳ later: fallback chains, circuit breaker, hedge racing, cost dashboards
