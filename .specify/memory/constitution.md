<!--
Sync Impact Report
Version change: (未定稿空模板) → 1.0.0（首次批准）
Added sections:
  - Core Principles I–VII（源自 doc/AI编程指南.md 3.2 七条宪章原则）
  - 附加约束（技术栈锁定、安全约束、核心阶段边界）
  - 开发工作流与质量门禁（Spec-Kit 流程、analyze 防漂移、demo 验收）
  - Governance（写一次定死、AI 代理不得自行修改、语义化版本策略）
Removed sections: 无（原文件为纯占位模板）
Follow-up TODOs: 无
-->

# OryxOS Constitution

OryxOS 是基于 Java 的企业级 Agent OS。本宪章定义其运行时内核开发期间的非协商原则，
所有 spec、plan、tasks、implement 产出都必须遵守。原则提炼自《需求分析》第 3 章设计目标
与《技术方案》第 1.1 节关键技术决策（详见 doc/AI编程指南.md 3.2）。

## Core Principles

### I. JDK 21 + Spring Boot 3.x 单体架构

代码 MUST 基于 JDK 21 与 Spring Boot 3.x，采用 Maven 多模块结构（固定 9 个模块），
最终打包为单二进制 fat JAR 部署。模块边界 MUST 与技术方案第 10 章一致；加新
Channel/Tool 只在边缘加模块，不动 core。版本矩阵以 Spring Boot 3.5.10 + Spring AI 1.1.2 +
Spring AI Alibaba 1.1.2.3 为准。

**理由**：单二进制是"企业完全掌控、私有可审计"的部署前提；9 模块边界是防止 core 被
业务代码侵蚀的结构保障。

### II. 五大核心能力优先

一切开发 MUST 按五大核心能力组织：LLM Provider 对接、ReAct 循环、Memory 三层记忆、
Tool 体系、Web Service。核心阶段交付运行时内核最短链路；企业级治理层（多租户、SSO、
完整审计查询、Tool Policy）MUST 留给扩展/社区阶段，不在核心阶段顺手实现。

**理由**：对齐"跑通优先于完美"的定位，避免范围蔓延拖垮核心交付。

### III. 自实现 ReAct Loop

Agent 核心引擎 MUST 是自行实现的 ReAct 循环（oryxos-core 中的 ReActLoop），MUST NOT
使用 Spring AI 的 Agent 抽象。MAX_ITERATIONS 默认 10，允许 Profile 覆盖。

**理由**：ReAct 循环是调度权的中枢，自实现才能保证 tool 执行、上下文组装、迭代控制
全部在 OryxOS 掌控内。

### IV. Spring AI 只用一半（NON-NEGOTIABLE）

只使用 Spring AI 的 Provider 抽象、协议转换与 `@Tool` schema 生成；MUST 禁用其自动
tool 执行，tool 调度完全由 ReActLoop + ToolExecutor 控制。Provider 解析 MUST 维护
provider name → ChatModel 的显式映射表，MUST NOT 扫描容器内所有 ChatModel Bean。

**理由**：这是最容易被 AI 代理写错的一条——自动 tool 执行不禁用会导致 tool 被调用两次；
类型扫描在多 Provider 并存时因 Bean 类型相同产生歧义。

### V. Plugin Tool 三档接入

Tool 体系 MUST 提供三档接入方式（内置 `@Tool` / MCP / SKILL.md 零代码），主推零代码路径。
SKILL.md MUST NOT 做成 Tool：它由 oryxos-core 的 ContextLoader 加载进 system prompt，
与 Bootstrap 文件同类，不进 oryxos-tool、不进 ToolRegistry。Tool 相关能力（内置 Tool、
MCP Client、ToolRegistry、SandboxChecker）MUST 合并在 oryxos-tool 单模块。

**理由**：零代码接入是企业扩展 Agent 能力的主路径；SKILL.md 与 Tool 的混淆会破坏
prompt 层与执行层的边界。

### VI. 存储与审计 day one 落库

核心阶段存储 MUST 用 SQLite（sessions / tool_invocations / llm_calls 三张表）+ MEMORY.md
关键词检索，MUST NOT 引入向量库（recall(mode) 接口预留升级空间）。审计数据
`tool_invocations` 与 `llm_calls` MUST 从核心阶段就写入数据库，MUST NOT 以日志代替
（查询接口可后补）。

**理由**：可审计是企业级产品的数据地基，落库晚了就补不回来；向量库在核心阶段
增加运维负担而收益未验证。

### VII. Demo 驱动的验收

每个 user story 完成后 MUST 有可演示 demo，以《需求分析》第 13 章的 5 个 demo 为唯一
验收锚点，不另造验收标准。实现顺序按依赖：US-1 → US-2 → (US-3 ∥ US-4) → US-5。
跑通优先于完美，MUST NOT 做超出 spec 的"顺手优化"。

**理由**：可演示是"spec-代码不漂移"的最硬证据；防止实施者在未验证的能力上过度打磨。

## 附加约束

- **技术栈锁定**：SQLite + Spring Data JPA、Picocli、SnakeYAML、Logback/SLF4J、
  MCP Java SDK（stdio 优先）、Spring MVC（virtual thread）。引入清单外的重要依赖
  MUST 先讨论。
- **安全校验在应用层**：Path/Pattern 白名单由 SandboxChecker 在应用层校验；
  MUST NOT 使用 Java SecurityManager（JDK 21 已不可用）。
- **核心阶段明确不做**：认证、SSE 流式、WebSocket、RBAC、限流、fallback/hedge racing、
  Tool 并行调用、情景记忆、语义检索、Web 仪表板、多租户、SSO。
- **部署形态**：当前仅单机私有部署；分布式（实例无状态、状态外置）只是架构预留方向，
  MUST NOT 提前引入其复杂度。
- **文档一致性**：一切以最新版技术方案为准（Maven 模块是 9 个，不是旧版 11 个）。

## 开发工作流与质量门禁

- **主体开发**（五大能力，US-1 → US-5）走 Spec-Kit spec-driven 流程：
  constitution → specify → (clarify) → plan → tasks → **analyze** → implement。
  `/speckit.analyze` 每个 user story 实施后必跑，防 spec-代码漂移，不可省略。
- **增量开发**（扩展功能、修 bug、加 Plugin Tool）不走 Spec-Kit，直接用手动提示词，
  1-3 个文件的小改动，测试通过后提 PR。
- **可回退性**：每个 user story 完成后 git commit。
- **喂给 Spec-Kit 的输入** MUST 是最新版需求文档与技术方案；plan 生成的模块结构
  MUST 与技术方案第 10 章的 9 模块一致。
- **语言约定**：文档、注释与协作交流默认中文。

## Governance

本宪章优先于其他一切开发实践。spec、plan、tasks、代码评审 MUST 验证与本宪章的一致性；
发现冲突时以宪章为准，若确需改宪章则停止实施、与人讨论。

修订程序：

1. 修订提议须说明动机与影响面，经项目维护者（人类）批准后方可合入；
   **AI 编码代理 MUST NOT 自行修改本文件**。
2. 版本策略遵循语义化版本：MAJOR = 删除/不兼容重定义原则；MINOR = 新增原则或实质性
   扩展指引；PATCH = 措辞澄清、非语义修订。
3. 每次修订同步更新版本号与 Last Amended 日期，并在 PR 描述中列出受影响的原则。

主体开发期间本宪章写一次定死，不做修改；中途发现原则有误时停下来重新讨论。

**Version**: 1.0.0 | **Ratified**: 2026-12-06 | **Last Amended**: 2026-12-06
