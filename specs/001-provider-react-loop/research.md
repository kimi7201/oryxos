# Phase 0 Research: Provider 抽象 + ReAct 循环（机制层）

**Date**: 2026-12-06 | Technical Context 无 NEEDS CLARIFICATION 遗留；以下记录关键决策。

## D1. 绕过 Spring AI 自动 tool 执行

- **Decision**: 不调 `ChatClient` 的 tool 自动回路，`ProviderService` 直接
  `ChatModel.call(Prompt)`；工具 schema 经 `FunctionCallingAdapter` 注入 PromptOptions，
  tool call 意图从 `ChatResponse` 提取原样上抛，不注册任何执行回调。
- **Rationale**: ChatClient 带 ToolCallback 会内部自动执行并完成多轮回路，与 ReActLoop
  调度权冲突（tool 被调两次）——宪章 IV 的头号雷区。直调 ChatModel 保留协议转换与
  schema 生成这"可用的一半"。
- **Alternatives considered**: ChatClient + 空回调列表（语义含糊、升级易碎）；自写 HTTP（重造轮子）。

## D2. provider name → ChatModel 显式注册表

- **Decision**: `ProviderRegistry` 启动期按 `oryxos.providers` 配置逐个实例化 ChatModel
  并建立 `Map<String, ChatModel>`；name 必填且唯一，重名启动失败；凭证缺失告警 +
  标记不可用，使用时抛 `ProviderException(CONFIG)`。MUST NOT 按 Bean 类型扫描。
- **Rationale**: 技术方案 3.2 点名的歧义坑；也是 spec FR-002/003/005 的直接实现路径。
- **Alternatives considered**: `@Qualifier` 动态 Bean name——隐式约定，违背"显式映射"。

## D3. 依赖与版本矩阵

- **Decision**: Spring Boot 3.5.10 + Spring AI 1.1.2 + `spring-ai-alibaba-starter-dashscope`
  1.1.2.3；OpenAI 兼容 provider（deepseek/kimi 等）用 spring-ai openai connector 自定义
  base-url。禁用 dashscope 自动配置的默认 model 装配，ChatModel 实例由 ProviderAutoConfiguration
  按配置手工构造（避免与 D2 注册表冲突）。
- **Rationale**: CLAUDE.md 锁定的可构建矩阵；旧构件名无 GA。手工构造实例比 starter
  自动配置更可控——多 provider 场景 starter 的自动装配本身就是歧义源。
- **Alternatives considered**: 全用 starter 自动配置 + 按 Bean 取用——与 D2 冲突，否。

## D4. 审计载体：追加式 JSONL 事件文件（clarify 定案的落地）

- **Decision**: `AuditRecorder` 写 `.oryxos/audit/llm-calls.jsonl` 与
  `tool-invocations.jsonl`，每行一条 JSON 事件，字段与技术方案第 10 章
  llm_calls / tool_invocations 表列一一对齐（id、timestamp、profile/session 引用、
  provider、model、tokens、status、error 等）；内部经 `AuditSink` 接口解耦，
  存储 feature 增加 SQLite sink 时仅换实现。
- **Rationale**: 宪章 VI"核心阶段落库"+ clarify"事件文件先行"的最小满足——进程外持久、
  追加式防丢、字段零转换迁移；sink 接口防止 US-5 返工。
- **Alternatives considered**: 本期直接 JPA+SQLite——违背定案且需提前动 boot 兜底；纯日志——违反 FR-016。

## D5. ReAct 循环的装配与终止语义

- **Decision**: `ReActLoop.process(profile, session, userMessage)` 主循环：
  ①用户消息追加历史 → ②PromptBuilder 组装（identity/Bootstrap + 对话历史全量 + 工具清单，
  不截断——clarify 定案）→ ③ProviderService.chat → ④无 toolCalls：返回终答；有则
  ⑤assistant 消息（含意图）与逐条 tool 结果消息追加历史 → 回 ②；迭代计数超
  `profile.maxIterations`（默认 10）强制结束并返回明确"未完成任务"说明。同一响应多
  工具按序串行执行（FR-010）。
- **Rationale**: 需求 5.4 七步的直译；"未收敛"路径必须在 spec US1/Edge cases 可测。
- **Alternatives considered**: 迭代上限硬编码常量——违背 Profile 可覆盖要求。

## D6. 工具槽位：core 定义注册接口，本特性最小实现

- **Decision**: `ToolRegistry`（core，name→OryxTool 内存表）+ `ToolExecutor`（core，
  意图解析→查表→执行→重试→ToolResult 回填；执行前留 `SandboxChecker` 挂点，本期
  no-op）。测试用 `EchoTool` 注册于测试夹具，不进生产装配。
- **Rationale**: FR-012/017 的机制要求：循环可执行"任何注册的 OryxTool"，而具体工具、
  沙箱、MCP 全在 oryxos-tool（US-4）——接口在 core、实现在 tool 模块的既有分层不动，
  循环代码零改动即接真实工具。
- **Alternatives considered**: 本期就把 ToolRegistry 放 oryxos-tool——会把 core→tool
  依赖方向搞反（core 不依赖 tool），且违背范围收缩。

## D7. 错误、超时与重试默认值

- **Decision**: `ProviderException` 分类 CONFIG/AUTH/NETWORK/TIMEOUT/QUOTA/UPSTREAM，
  message 必含 provider name + 类型（SC-004/005）。LLM 调用兜底超时默认 **300 秒**、
  `oryxos.providers[*].timeout-seconds` 可覆盖（FR-007）。工具执行失败按指数退避重试
  默认最多 3 次（需求 8.2），重试次数随 ToolResult 交回模型（FR-011）；LLM 调用不重试。
- **Rationale**: 300s 覆盖长上下文推理的常见上限，避免默认值误伤；数值可配置使
  SC-005"0 次无限挂起"可测。
- **Alternatives considered**: 沿用 connector 内置默认（各家不一，验收口径漂移）；60s
  （长任务误杀风险）。

## D8. 启动兜底的定点移除（CLAUDE.md 警示项）

- **Decision**: `application.yaml` 本特性移除两项兜底：`spring.ai.model.*: none`（改为
  显式 none 保留但 provider 实例走手工构造通道，不依赖自动配置）、数据源排除项**保留**
  （SQLite 属存储 feature）；dashscope/openai 占位 `not-configured` key 保留以维持
  "无密钥可启动"，与 D2 告警语义一致。`oryxos.providers` 为本特性新增配置根。
- **Rationale**: CLAUDE.md 明确兜底"US-1 接 Provider 时逐项移除"——逐项核对结果：只有
  model 装配相关必须动，其余按定案保留。
- **Alternatives considered**: 全部兜底一次清完——会连带 US-5 的存储项，越界。

## D9. 测试策略

- **Decision**: 三层——①无密钥单测：假 ChatModel 脚本化响应序列（含 toolCalls 轮次）
  驱动 ReActLoop，断言历史累积、迭代终止、留痕事件条数与字段；②Provider 语义单测：
  重名/未知名/缺凭证路径；③真实冒烟 `@EnabledIfEnvironmentVariable` 开关。quickstart
  的 `oryxos chat` + Echo 工具为人工演示路径。
- **Rationale**: SC-001~006 全部可在无网络条件下用假 ChatModel 复现——"真实模型是否
  决定调工具"不可控，验收不能依赖模型行为；真实冒烟兜底协议转换正确性。
- **Alternatives considered**: 以真实模型行为为断言主体——不可重复，否。

## D10. Chat 入口与工作区最小形态

- **Decision**: `oryxos chat --profile <name>`：REPL 读 stdin → 同一 Session
  （id 由 channel=cli + user=系统用户名 + profile 名派生）串行 process → 打印回复；
  Ctrl+D/exit 结束。Profile 从 `.oryxos/profiles/<name>.yaml` 经 ProfileLoader 加载，
  目录不存在给清晰报错；Bootstrap 文件存在即读入，缺失跳过不报错。
- **Rationale**: FR-014/015 只要求"能对话"；init 全家桶、12 子命令体验归 CLI feature。
- **Alternatives considered**: 一次性 `oryxos ask "..."`——无跨提问会话累积，SC-003 没法人工验。
