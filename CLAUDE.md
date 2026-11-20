# CLAUDE.md

本文件为在 OryxOS 仓库中工作的 AI 编码代理提供项目上下文与工作约定。

## 项目简介

**OryxOS 是一个基于 Java 的、面向企业场景的 Agent OS**——企业能完全掌控、私有可审计的 Agent 统一底座。它装在企业自己的 K8s/服务器/物理机上，多个业务 Agent（运维、客服、HR、销售等）共享一套渠道接入、模型路由、记忆、工具调用与审计能力；数据不出企业，不锁任何云生态。

核心阶段交付的是 **Agent OS 的运行时内核**（对齐业界开源 Agent OS 的基础层）；企业级治理层（多租户、SSO、完整审计、Tool Policy）是终局，放扩展与社区阶段。写代码和做取舍时始终以"运行时内核最短链路、跑通优先于完美"为准。

五大核心能力（一切开发按此组织）：

| # | 能力 | 说明 |
| --- | --- | --- |
| 一 | 对接 LLM（Provider） | 基于 Spring AI Alibaba 薄包装，多 Provider 显式映射 |
| 二 | ReAct 循环 | 自实现，Agent 核心引擎，约数十行 Java |
| 三 | Memory 三层记忆 | 核心阶段做会话+长期两层，MemoryService 统一门面 |
| 四 | Tool 体系 | 内置 5 个 Tool + Plugin Tool 三档接入（主推零代码） |
| 五 | Web Service | REST API 核心 10 端点，业务系统集成唯一通道 |

## 文档地图（doc/）

当前进度：doc/ 设计文档 + Maven 九模块骨架已就绪（可编译打包、fat JAR 可启动），功能代码尚未开始，按 user story 推进。做任何实施决策前先查对应文档：

- [doc/业界调研.md](doc/业界调研.md) —— Why：Agent OS 定义、OpenClaw/Hermes 格局、Java 生态缺位、OryxOS 定位与愿景、分布式演进方向。
- [doc/需求分析.md](doc/需求分析.md) —— What：功能/非功能需求。**第 3 章设计目标、第 5 章核心功能、第 11 章里程碑（4 周节奏）、第 13 章验收标准（5 个 demo）** 是最常被引用的章节。
- [doc/技术方案.md](doc/技术方案.md) —— How：**1.1 节 7 个关键技术决策、第 10 章 9 个 Maven 模块、第 12 章实施节奏**。
- [doc/AI编程指南.md](doc/AI编程指南.md) —— 实施方式：Spec-Kit 主体开发 + 手动提示词增量开发的两阶段策略、5 个 user story 拆解、7 条项目宪章。

注意：一切以**最新版技术方案**为准——Maven 模块是 **9 个**（不是旧版的 11 个）。

## 技术栈

JDK 21 + Spring Boot 3.x 单体（fat JAR，单二进制部署）+ Spring AI Alibaba（LLM 调用）+ 自实现 ReAct loop + Spring MVC（virtual thread）+ SQLite + Spring Data JPA + Picocli + SnakeYAML + Logback/SLF4J + MCP Java SDK（stdio 优先）。

已锁定的版本矩阵（2026-11 验证可构建）：**Spring Boot 3.5.10 + Spring AI 1.1.2 + Spring AI Alibaba 1.1.2.3**。
注意：Spring AI Alibaba 在 Maven Central 的 GA 构件名是 `spring-ai-alibaba-starter-dashscope`（1.1.2.x 线），旧名 `spring-ai-alibaba-starter` 只有 milestone、**没有 1.0.0.2**，不要引用。

构建方式（本机）：JDK 21 已在 PATH；Maven 未加 PATH，用
`D:/Programs/dev-tools/apache-maven-3.9.16/bin/mvn.cmd -B clean package`（需 JAVA_HOME 指向 JDK 21）。
产物：`oryxos-boot/target/oryxos-boot-0.1.0-SNAPSHOT.jar`（约 85MB fat JAR，`java -jar` 可启动，`/api/v1/health` 可探活）。

骨架阶段 `oryxos-boot/src/main/resources/application.yaml` 里为"无密钥、无实体"做的启动兜底——
排除数据源/JPA 自动配置、`spring.ai.model.*: none`、dashscope/openai 占位 api-key（`${ENV:not-configured}`）。
**US-1 接 Provider、US-5 接存储时必须逐项移除**，不要把这些兜底当成架构。

## Maven 模块结构（9 个）

```
oryxos-core         核心引擎：ReActLoop、PromptBuilder、ToolExecutor、ContextLoader、
                    Session/Profile/OryxTool 抽象（所有模块依赖它）
oryxos-provider     能力一：ProviderService、Function Calling 适配、provider name 映射
oryxos-memory       能力三：MemoryService 三层门面、LongTermMemory、MemoryTools
oryxos-tool         能力四：内置 Tool + MCP Client + ToolRegistry + SandboxChecker（三合一，勿再拆）
oryxos-web          能力五：WebServer、6 个 ApiController、GlobalExceptionHandler、OpenAPI
oryxos-channel-cli  支撑：CLI Channel
oryxos-storage      支撑：SQLite（sessions / tool_invocations / llm_calls 三张表）
oryxos-cli          支撑：Picocli 入口，12 个子命令
oryxos-boot         支撑：Spring Boot 启动打包
```

模块间通过接口解耦；加新 Channel/Tool 只在边缘加模块，不动 core。

## 非协商原则（项目宪章）

以下规则来自 AI编程指南 3.2 / 技术方案 1.1，**是最容易被 AI 代理写错的地方，每次生成或修改代码前先过一遍**：

1. **Spring AI 只用一半**：只用它的 Provider 抽象、协议转换、`@Tool` schema 生成；**必须禁用它的自动 tool 执行**（否则 tool 被调两次）。tool 调度完全由 ReActLoop + ToolExecutor 控制。
2. **自实现 ReAct loop**，不使用 Spring AI 的 Agent 抽象；MAX_ITERATIONS 默认 10，可在 Profile 覆盖。
3. **Provider 用显式 name 映射**：维护 provider name → ChatModel 的显式映射表，**禁止扫描容器内所有 ChatModel Bean**（多 Provider 并存时类型相同会有歧义）。
4. **Tool 相关合并在 oryxos-tool 一个模块**，不拆 builtin/skill/mcp。
5. **SKILL.md 不是 Tool**：它由 oryxos-core 的 ContextLoader 加载进 system prompt，与 Bootstrap 文件同类；不要做成 Tool、不要放进 oryxos-tool。
6. **审计 day one 落库**：`tool_invocations` 和 `llm_calls` 从核心阶段就写入 SQLite（查询接口可后补），不能只打日志。
7. **存储**：核心阶段 SQLite + MEMORY.md 关键词检索，不引入向量库（接口已预留 recall(mode) 升级空间）。
8. **Sandbox**：Path/Pattern 白名单在应用层校验；**不使用 Java SecurityManager**（JDK 21 已不可用）。
9. **每个 user story 完成后有可演示 demo**，跑通优先，不做超出 spec 的"顺手优化"。

## 开发工作流

- **主体开发（五大能力，US-1 → US-2 → (US-3 ∥ US-4) → US-5）**：走 Spec-Kit 的 spec-driven 流程。constitution 在 `.specify/memory/constitution.md`，写一次定死，**AI 代理不得自行修改**；每个 user story 实施后跑 `/speckit.analyze` 防 spec-代码漂移，这是硬性环节不能省。喂给 Spec-Kit 的必须是最新版需求文档与技术方案。
- **增量开发（扩展功能、修 bug、加 Plugin Tool）**：不用 Spec-Kit（开销大于收益），直接用 Claude Code 手动提示词，1-3 个文件的小改动，测试通过后提 PR。
- **验收锚点**：需求文档第 13 章的 5 个 demo（查天气穿衣 / 跨对话记偏好 / 零代码 PR digest / Web Service 同步调用 / 多端点联动）就是 acceptance criteria，不要另造验收标准。
- 每个 user story 完成打 git commit，保持可回退。

## 关键领域词汇

Agent（配置出来的常驻智能体，不是写代码写出来的）、Profile（Agent 的 YAML 完整配置）、Provider（LLM 供应商抽象）、Channel（消息入口；HTTP 归 Web Service 不算 Channel）、Session（对话上下文容器，channel+user+profile 联合标识）、Skill（SKILL.md 指令模板，兼容 agentskills.io）、Tool（OryxTool 统一抽象，经 MCP/@Tool 接入）、Bootstrap（AGENTS.md/SOUL.md/USER.md，只读进 prompt）、Workspace（`.oryxos/` 工作目录）、MCP（Model Context Protocol，JSON-RPC over stdio/SSE）。

## 边界（不要做的事）

- 不做可视化 workflow 编排（那是 Dify 层的事，OryxOS 只当被调用的运行时底座）。
- 核心阶段不做：认证、SSE 流式、WebSocket、RBAC、限流、fallback/hedge racing、Tool 调用并行、情景记忆、语义检索、Web 仪表板、多租户、SSO——全部留给扩展/社区阶段，写代码时不要顺手实现。
- 当前版本只做**单机私有部署**；分布式（实例无状态、状态外置）是架构预留方向，不要提前引入其复杂度。
- 需求和技术方案的既有决策若需变更，先与人讨论，AI 代理不擅自推翻 constitution。

## 语言约定

项目文档均为中文；与用户交流、撰写文档和注释时默认使用中文。
