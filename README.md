<div align="center">

<img src="doc/image/logo.svg" alt="OryxOS Logo" width="280"/>


**企业能完全掌控的 Java 原生 Agent OS —— 私有部署、完全可审计、不锁生态**

[![状态](https://img.shields.io/badge/状态-核心功能开发中-orange)](#-路线图)
[![JDK](https://img.shields.io/badge/JDK-21-blue?logo=openjdk&logoColor=white)](https://openjdk.org/projects/jdk/21/)
[![Spring Boot](https://img.shields.io/badge/Spring%20Boot-3.x-brightgreen?logo=springboot&logoColor=white)](https://spring.io/projects/spring-boot)
[![MCP](https://img.shields.io/badge/MCP-兼容-informational)](https://modelcontextprotocol.io)
[![文档](https://img.shields.io/badge/文档-调研·需求·方案-lightgrey)](#-文档)

</div>

---

> 🚧 **项目状态**：OryxOS 正处于核心阶段开发中。设计文档与 Maven 九模块骨架已就绪（可编译打包），功能代码按[实施路线](#-实施路线)逐步落地，欢迎关注我、参与共建。

## OryxOS 是什么

OryxOS 是一个**运行和管理 AI Agent 的底座系统**（Agent OS）。它装在企业自己的 K8s / 服务器 / 物理机上，多个业务 Agent（运维助手、客服助手、HR 助手、销售助手……）共享一套渠道接入、模型路由、记忆系统、工具调用与审计能力。**数据完全留在企业自己的基础设施，不锁任何云生态。**

一句话理解定位：

> **runtime 让一个 Agent 跑起来，Agent OS 让一群 Agent 在企业里被管起来。**

业务方**不需要写 Agent 后端代码**——Agent 是在 OryxOS 上配置出来的，不是写出来的。消息从哪来、LLM 怎么调、上下文怎么续、审计怎么落，这些都是 OryxOS 的事。

### 跟相邻项目的区别

| | 框架（LangChain、Spring AI） | 编排平台（Dify、Coze） | **OryxOS** |
| --- | --- | --- | --- |
| 产物 | 代码 | 一条 workflow | 配置出来的常驻 Agent |
| 比喻 | 给你材料，自己盖房子 | 给你流程，跑在运行时之上 | **盖好的房子，拎包入住** |
| 运行环境 | 自己搭 | 平台提供 | 自带，装好就跑 |

OryxOS **复用**框架（内部用 Spring AI Alibaba 做 LLM 调用）、**托住**编排平台（Dify 可以把 OryxOS 当后端运行时调），自己专注守在"运行时"这一层——做运行时，不做编排。

### 为什么是 Java、为什么是现在

- 严监管企业（银行、政府、电信、能源、医疗）的刚需是确定的：私有部署、完全可审计、跟现有 Java 技术栈对齐——这个需求锚在企业的本质约束上，不会随技术概念漂移。
- Java/Spring 生态在企业后端极其完整，唯独在 Agent OS 这一层是空的。用 Node.js/Python 的底座接 Java 体系，接缝处全是胶水。
- 同类开源项目已经验证了这套设计能撑住真实场景：OpenClaw（Node.js，偏个人）、Hermes Agent（Python，偏小团队）。OryxOS 直接定位**企业可控场景 + Java 原生**。完整的领域分析见[业界调研](doc/业界调研.md)。

## 五大核心能力

| # | 能力 | 说明 |
| --- | --- | --- |
| 一 | **对接 LLM**（Provider） | 统一抽象对接 DeepSeek / 通义 / Kimi / OpenAI 等主流模型，运行时切换无 lock-in；Agent 不感知调的是哪家 |
| 二 | **ReAct 循环** | 自实现 Agent 核心引擎：思考 → 调工具 → 看结果 → 继续推理，循环直到给出最终响应 |
| 三 | **Memory 三层记忆** | 会话记忆 + 长期记忆（`MEMORY.md`），跨对话记住用户偏好与项目背景；情景记忆与语义检索放扩展阶段 |
| 四 | **Tool 体系** | 内置文件 / Shell / HTTP / 记忆五个基础 Tool；Plugin Tool 三档接入，**主推零代码 SKILL.md + 复用社区 MCP server** |
| 五 | **Web Service** | 完整 REST API 把一切能力对外暴露，业务系统用 HTTP 接入——企业把 AI 嵌入已有系统的唯一通道 |

## 架构

<img src="doc/image/architecture.svg" alt="OryxOS 整体架构" width="100%"/>

Spring Boot 3.x 单体应用（JDK 21，可执行 JAR 单二进制部署），四层结构：

- **接入层** —— CLI Channel 与 Web Service 两个入口，消息汇入同一引擎；
- **引擎层** —— 自实现的 ReActLoop + PromptBuilder + ToolExecutor，是整个系统的中枢；
- **能力层** —— Provider（LLM 调用）、Memory（记忆）、Tool（执行）三块能力供养引擎；
- **基础层** —— Profile / Bootstrap / Skill 加载、Session 与审计存储（SQLite + 文件系统）、配置与密钥加载。

所有能力收敛到**一个引擎、一套存储、一个进程**；层与层之间通过抽象接口解耦，加新 Channel / Provider / Tool 只在边缘扩展，不动核心引擎。

### ReAct 循环：一条消息的旅程

<img src="doc/image/react-loop.svg" alt="ReAct 循环流程" width="100%"/>

几个工程上的关键取舍（详见[技术方案](doc/技术方案.md) 1.1 节）：

- **自实现 ReAct loop**，不依赖 Spring AI 的 Agent 抽象——核心循环约数十行 Java，完整可控；
- **Spring AI 只用一半**：只用它的 Provider 抽象、协议转换与 `@Tool` schema 生成，**禁用其自动 tool 执行**，tool 调度完全由 ReActLoop + ToolExecutor 控制；
- **审计 day one 落库**：`tool_invocations` 与 `llm_calls` 从核心阶段就写入 SQLite，可审计的地基从一开始就立起来。

## 快速开始

> 以下为目标体验预览，核心阶段开发中，命令将在 1.0 发布后可直接运行。

```bash
# 1. 初始化工作区（创建 .oryxos/ 目录、Bootstrap 文件、默认 Profile）
java -jar oryxos.jar init

# 2. 配置一个 Agent（YAML 描述，不用写代码）
#    编辑 .oryxos/profiles/default.yaml，填入 Provider 与 API key（环境变量注入）

# 3. 开聊
java -jar oryxos.jar chat
```

```text
> 查一下北京天气并告诉我穿什么
⚙ 调用 http_get → 天气 JSON
🤖 北京晴，-2~7°C，建议羽绒服 + 围巾。
```

### 零代码扩展：SKILL.md + MCP

业务方上线一个新场景不需要写代码，写一份 markdown 就行：

```markdown
<!-- .oryxos/skills/daily-pr-digest.md -->
---
name: daily-pr-digest
description: 汇总昨日 GitHub PR 评审进度并推送到 Slack
required_tools: [github-mcp, slack-mcp]
---
1. 用 github-mcp 列出昨日新增/更新的 PR（标题、作者、评审状态）
2. 用 slack-mcp 把汇总推送到 #eng-review 频道
```

```yaml
# .oryxos/mcp_servers.yaml —— 复用社区现成的 MCP server
mcp_servers:
  - name: github-mcp
    transport: stdio
    command: npx
    args: ["-y", "@modelcontextprotocol/server-github"]
    env:
      GITHUB_TOKEN: ${GITHUB_TOKEN}
```

Agent 启动后自己读 SKILL.md、自己组合调用 MCP 工具完成任务。需要深度集成时再升级到自写 MCP server（任何语言）或 Java `@Tool` 注解。

### 用 REST API 接入业务系统

```bash
# 创建会话
curl -X POST http://localhost:8080/api/v1/sessions
# 发消息（触发一轮完整 ReAct 循环）
curl -X POST http://localhost:8080/api/v1/sessions/{id}/messages \
  -d '{"content": "帮我看看 A 客户的背景"}'
```

核心阶段 10 个端点：

| 端点 | 说明 | 分类 |
| --- | --- | --- |
| `POST /api/v1/sessions` | 创建会话 | 会话管理 |
| `POST /api/v1/sessions/{id}/messages` | 发消息 | 会话管理 |
| `GET /api/v1/sessions/{id}` | 查询会话历史 | 会话管理 |
| `DELETE /api/v1/sessions/{id}` | 归档会话 | 会话管理 |
| `POST /api/v1/agents/{name}/invoke` | Agent 无状态调用 | Agent 调用 |
| `GET /api/v1/profiles` | 列 Profile | 信息查询 |
| `GET /api/v1/memory` | 查长期记忆 | 信息查询 |
| `GET /api/v1/tools` | 列可用 Tool | 信息查询 |
| `GET /api/v1/health` | 健康检查 | 系统状态 |
| `GET /api/v1/info` | 系统信息 | 系统状态 |

## 工程结构

Maven 多模块，共 9 个模块：

```
oryxos/
├── oryxos-core/          核心引擎：ReActLoop、PromptBuilder、ToolExecutor、ContextLoader
├── oryxos-provider/      能力一：ProviderService、Function Calling 适配
├── oryxos-memory/        能力三：MemoryService、LongTermMemory、MemoryTools
├── oryxos-tool/          能力四：内置 Tool、MCP Client、ToolRegistry、SandboxChecker
├── oryxos-web/           能力五：WebServer、6 个 ApiController、OpenAPI
├── oryxos-channel-cli/   支撑：CLI Channel
├── oryxos-storage/       支撑：SQLite（sessions / tool_invocations / llm_calls）
├── oryxos-cli/           支撑：Picocli 命令行（12 个子命令）
└── oryxos-boot/          支撑：Spring Boot 启动打包
```

技术栈：`JDK 21` · `Spring Boot 3.x` · `Spring AI Alibaba` · `SQLite + Spring Data JPA` · `Picocli` · `SnakeYAML` · `MCP Java SDK` · `Logback/SLF4J` · virtual thread 高并发。

## 实施路线

<img src="doc/image/roadmap.svg" alt="核心阶段实施路线" width="100%"/>

| 阶段 | 内容 | 状态 |
| --- | --- | --- |
| **核心阶段** | Agent OS 运行时内核：五大核心能力 + 5 个可演示 demo | 🚧 开发中 |
| **扩展阶段** | 企业 IM Channel（企业微信/飞书/钉钉）、Memory 语义检索与情景记忆、Skill 体系、Tool Policy、完整 Sandbox、Provider Fallback、SSE 流式、Web 仪表板、SSO 与多租户、完整审计 | 📋 规划 |
| **社区共建** | Skills Marketplace、多语言 SDK、可视化 Profile 编辑器、Kubernetes Operator、移动端管理台等 | 💛 开放认领 |

让 OryxOS 成为真正企业级 Agent OS 的**治理层**（多租户、SSO、完整审计、Tool 治理）是差异化终局，架构上已为其预留扩展点。安全是 day one 设计：来源受控、最小权限、强制沙箱、凭证不落地、全链路审计——不重蹈开放 skill 生态的覆辙。

## 文档

| 文档 | 回答的问题 |
| --- | --- |
| [业界调研](doc/业界调研.md) | **Why** —— Agent OS 是什么、业界格局、Java 生态的缺位与机会、OryxOS 的定位愿景 |
| [需求分析](doc/需求分析.md) | **What** —— 功能/非功能需求、三档分级、5 个验收 demo |
| [技术方案](doc/技术方案.md) | **How** —— 7 个关键决策、四层架构、9 模块职责、数据模型 |
| [AI 编程指南](doc/AI编程指南.md) | **Workflow** —— Spec-Kit 驱动的 5 个 user story 拆解与实施方法 |

## 参与贡献

- 认领 issue：关注 `good-first-issue`、`feature-request`、`long-term-goal` 标签；
- 开发流程：主体功能走 Spec-Kit（spec → plan → tasks → implement），增量改动走常规 PR；项目[宪章（constitution）](doc/AI编程指南.md)中的原则是非协商的；
- 提 PR 前请阅读[技术方案](doc/技术方案.md)对应模块的设计，保持行为与 spec 一致；
- 大 feature（新增模块、跨核心能力）请先开 issue 讨论。

## 致谢

- [OpenClaw](https://github.com/openclaw/openclaw)、[Hermes Agent](https://github.com/NousResearch/hermes-agent)：验证了开源 Agent OS 的产品形态与核心设计；
- [Spring AI](https://docs.spring.io/spring-ai) / [Spring AI Alibaba](https://java2ai.com)：Java 生态的 LLM 调用底座；
- [Model Context Protocol](https://modelcontextprotocol.io) 与 [agentskills.io](https://agentskills.io)：工具与技能生态的开放标准，OryxOS 的 SKILL.md 与其兼容，社区 Skill 经审查后可导入复用。

## 许可证

License 待定（计划采用 MIT，LICENSE 文件将随核心阶段首个可发布版本确定）。

---

<div align="center">

**统一 · 私有 · 易接入 · 可观测** —— 让企业装一个 Agent 底座，像装一个 Spring Boot 应用一样自然。

如果这个项目对你有帮助，欢迎 ⭐ Star 关注进展。

</div>
