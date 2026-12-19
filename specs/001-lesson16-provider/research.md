# Research: Provider（第 16 节 / US-1）

**Date**: 2026-12-13 | **Spec**: [spec.md](./spec.md) | 所有 NEEDS CLARIFICATION 已在此消解。

## R1 Provider 接入方式：手工建映射表，禁用 starter 自动配置产 ChatModel

- **Decision**: `application.yaml` 声明 `oryxos.providers` 列表（name/base-url/api-key 环境变量占位）；`ProviderService` 构造时逐条创建 `OpenAiChatModel` 并 `put(name, model)` 进不可变 `Map<String, ChatModel>`。Spring AI 的 ChatModel 自动配置保持关闭（沿用骨架 `spring.ai.model.*: none` 中 openai 一项，本节不移除而是明确保留——自动配置创建的 Bean 正是"类型扫描歧义"的源头）。
- **Rationale**: 坑一（技术方案 §3.2 / constitution 原则四）——多 provider 同类型 Bean 无法按类型区分；显式表让"谁对谁看得见"。DeepSeek/Kimi 都走 OpenAI 兼容协议，一个构建代码通吃（需求分析 §12：OpenAI 兼容是事实标准）。
- **Alternatives considered**:
  - Spring `@Qualifier` + 多个自动配置 ChatModel Bean——Bean name 与 provider name 的对齐脆弱，且自动配置每 starter 只建一个实例，多同名 provider 配不动；拒绝。
  - 每 provider 一个 `spring.ai.openai.*` 配置段——配置文件形态受制于 starter 结构，无法表达"列表"；拒绝。

## R2 关闭 Spring AI 自动 tool 执行的确切 API

- **Decision**: 使用 `OpenAiChatOptions.builder().internalToolExecutionEnabled(false)`（Spring AI 1.1.2 `spring-ai-openai` 提供），并**不使用** ChatClient 的 `.tools(...)` 自动回环，直接 `ChatModel.call(Prompt)`。
- **Rationale**: constitution 原则四 NON-NEGOTIABLE；课件坑二。底层默认 ToolCallingManager 会内部执行 tool——必须显式关。
- **Alternatives considered**: 把工具说明塞 system prompt 手工约定 JSON 输出——丢掉 function calling 协议语义、各家方言自己背；拒绝。
- **实现期核实（H3 写前门禁）**: `internalToolExecutionEnabled` 的准确 setter/参数名在 implement 第一步对着 `spring-ai-openai-1.1.2.jar` 核实，核实不到 → 软门禁停下。

## R3 工具 schema 翻译路径

- **Decision**: `ToolSchemaAdapter.toSpringAiTools(List<OryxTool>) → List<ToolDefinition>`，取 OryxTool 的 name/description/parametersSchemaJson 逐字段对齐；组装进请求时以"只读 schema 的 ToolCallback"形态传入（回调体为空实现并在被调用时抛异常——本层绝无执行路径，被调到即设计错误）。
- **Rationale**: 复用 Spring AI 向各家的协议转换（技术方案 §3.1 Function Calling 适配模块职责）；"回调抛异常"让"tool 被二次执行"从隐性 bug 变成响亮失败。
- **Alternatives considered**: 传入可执行 ToolCallback 再靠 R2 关掉——留了一条随时会被误开的路；拒绝。

## R4 依赖可用性核实（坑三）——已完成

- **Decision**: `mvn -B dependency:tree -pl oryxos-provider`（2026-12-13 实跑，BUILD SUCCESS）确认锁定 BOM 内：`org.springframework.ai:spring-ai-starter-model-openai:1.1.2`、`org.springframework.ai:spring-ai-openai:1.1.2`（OpenAiChatModel/OpenAiApi/OpenAiChatOptions 所在）、`com.alibaba.cloud.ai:spring-ai-alibaba-starter-dashscope:1.1.2.3` 均可解析。
- **Rationale**: 课件坑三 + CLAUDE.md 构件名警告（旧名 `spring-ai-alibaba-starter` 无 GA）。
- **Alternatives considered**: 无——不核实直接写 pom 是已知翻车点。

## R5 llm_calls 落库与骨架启动兜底的移除范围

- **Decision**: `llm_calls` 用手工 SQL 脚本建表（含 `success`/`error_message` 列）；JPA `ddl-auto` 设 `none`，实体映射既有表。boot 的 `application.yaml` 本节只移除数据源/JPA 排除中与存储相关的兜底项（SQLite datasource 接线进 oryxos-storage），`dashscope/openai 占位 api-key` 兜底改为 provider 校验逻辑处理（key 缺失快速失败点名 provider）。
- **Rationale**: 技术方案 §9.2 工程风险提醒——SQLite ALTER TABLE 弱，别指望 `ddl-auto=update`；constitution 原则六 day one 落库。
- **Alternatives considered**: Flyway/Liquibase——技术方案明言核心阶段不引入，手工脚本够用；拒绝。

## R6 测试分层机制

- **Decision**: surefire 配置 `<excludedGroups>integration</excludedGroups>`（根 pom 统一）；CI/默认 `mvn clean verify` 不跑冒烟；本地 `mvn test -pl oryxos-provider -Dgroups=integration -Dsurefire.excludedGroups=` 手动跑 `ProviderSmokeIT`。
- **Rationale**: 课件 harness"判断标准一条——碰不碰真实网络"；外部 API 可用性不得变成流水线可用性。
- **Alternatives considered**: failsafe 插件 `*IT` 约定——引入第二套插件配置，当前一个 IT 不值得；拒绝（后续节 IT 多时再评估）。

## R7 Profile 消费面与全字段建的边界

- **Decision**: `Profile` 记录类本节建全字段（技术方案 §8.2 清单），但 `ProfileLoader` 校验只启用"provider 名在全局层存在 + name 必填"两条；其余字段透传不校验，各后续节补自己的规则。坏 Profile 记错误日志、不阻断启动。
- **Rationale**: 课件第零步原文；避免本节替后节发明校验语义。
- **Alternatives considered**: 全字段严格校验——会把后节（tools/skills/mcp_servers 合法性）提前绑进本节 harness；拒绝。

## NEEDS CLARIFICATION 消解记录

- 用量写入失败的降级 → spec Edge Cases 已定"留痕失败可见、不吞调用结果"：实现取"catch 记录写入异常，ERROR 日志含完整条目内容，不影响返回值/异常上抛"。
- 冒烟测试的 provider 选择 → 本地有哪个 key 跑哪个；IT 用 `@EnabledIfEnvironmentVariable(named="DEEPSEEK_API_KEY", matches=".+")` 缺 key 自动跳过而非失败。
