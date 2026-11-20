# OryxOS 是什么

**OryxOS 是一个运行和管理 AI Agent 的底座系统（Agent OS）**。它装在企业自己的机器上，向上为各类 Agent（运维助手、客服助手、HR 助手、销售助手等）提供统一的运行环境，向下接入模型、渠道、工具、记忆、身份和审计基础设施。

一句话：Agent OS 解决的是——**用户要同时跑 N 个 Agent 时，这些 Agent 共享的基础设施层应该长什么样**。

## 一个合格的 Agent OS 必备五件事

1. **Agent 配置和生命周期管理**：Agent 在底座上配置出来，不是写代码写出来的；
2. **统一对外渠道接入**：IM、邮件、Web、HTTP API 共用一套渠道层；
3. **统一对内系统接入**：LLM Provider、工具、企业 IT 系统、知识库共享一套接入层；
4. **统一记忆**：跨 Session 长期记忆、可复用 Skill、跨 Agent 知识沉淀；
5. **Tool 调用和沙箱执行**：Function Calling 调用 Tool，沙箱保证安全边界。

## 跟相邻概念的边界

| | 框架（Spring AI、LangChain） | 编排平台（Dify、Coze） | **OryxOS（Agent OS）** |
| --- | --- | --- | --- |
| 产物 | 代码 | 一条 workflow | 配置出来的常驻 Agent |
| 比喻 | 给你材料自己盖房 | 给你流程跑在运行时上 | **拎包入住** |
| 关系 | 被 OryxOS 复用 | 可跑在 OryxOS 之上 | 它自己 |

**runtime 让一个 Agent 跑起来，Agent OS 让一群 Agent 在企业里被管起来。** OryxOS 做运行时这一层，不做可视化编排——与编排平台互补而非竞争。

## OryxOS 把自己锚在哪里

不锚在"Agent OS 这个概念"上，而锚在不会变的企业刚需上：**严监管企业（银行、政府、电信、能源、医疗）需要一个自己能完全掌控的 Agent 底座**——数据不出企业、系统完全可审计、跟现有 Java 技术栈对齐。

而 Java 生态在 Agent OS 这一层恰好是空的：OpenClaw 是 Node.js、Hermes 是 Python，Java 体系的企业用它们就得在技术栈接缝处写大量胶水。OryxOS 补上这个缺位——一个 Java 原生的、跟整套 Spring 基础设施咬合的实现。

## 当前交付边界

核心阶段交付的是 **Agent OS 的运行时内核**（对齐业界开源 Agent OS 基础层）；让 OryxOS 成为真正企业级 Agent OS 的治理层（多租户、SSO、完整审计、Tool Policy）是终局，由扩展与社区阶段补齐。核心阶段是地基，企业级治理是终局。

---

*延伸阅读：仓库内 [业界调研](https://github.com/kimi7201/oryxos/blob/main/doc/业界调研.md) · [需求分析](https://github.com/kimi7201/oryxos/blob/main/doc/需求分析.md) · [技术方案](https://github.com/kimi7201/oryxos/blob/main/doc/技术方案.md)*
