# Implementation Plan: 对接 LLM 与 ReAct 循环（机制层）

**Branch**: `001-provider-react-loop` | **Date**: 2026-12-06 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `specs/001-provider-react-loop/spec.md`

## Summary

Provider 抽象 + 自实现 ReAct 循环的机制层：ProviderService 按显式 name→ChatModel
映射调用 LLM（绕过 Spring AI 自动 tool 执行）；ReActLoop 完成"组装→调用→工具执行
槽位→回填→再推理"多轮循环（默认 10 轮，Profile 可覆盖）；Session 内存版跨提问累积、
不截断；Profile YAML 加载；`oryxos chat` 命令行入口；审计以追加式 JSONL 事件文件
先行落盘（字段对齐 llm_calls/tool_invocations，SQLite 落库归存储 feature）。
不做：具体业务工具、沙箱策略、截断/压缩、fallback、热重载（spec Clarifications 定案）。

## Technical Context

**Language/Version**: Java 21（JDK 21 在 PATH；Maven 走 `D:/Programs/dev-tools/apache-maven-3.9.16/bin/mvn.cmd`）

**Primary Dependencies**: Spring Boot 3.5.10、Spring AI 1.1.2、Spring AI Alibaba 1.1.2.3
（`spring-ai-alibaba-starter-dashscope`）、Picocli、SnakeYAML、SLF4J/Logback、JUnit 5

**Storage**: 无数据库。审计=本地追加式 JSONL（`.oryxos/audit/llm-calls.jsonl`、
`tool-invocations.jsonl`）；会话=内存版；配置=application.yaml + Profile YAML

**Testing**: JUnit 5 + Spring Boot Test；假 ChatModel 单测（无网络）、`@EnabledIfEnvironmentVariable`
真实冒烟；机制链路用注册的 Echo 测试工具驱动

**Target Platform**: 单机 fat JAR（`java -jar`），Linux 主流发行版部署 / Windows 开发

**Project Type**: 单体服务，Maven 9 模块骨架已存在，本特性不动模块布局

**Performance Goals**: 内部转发开销 ≤50ms（需求 8.1）；循环每轮为一次串行 LLM 调用

**Constraints**: 无 fallback/并行工具/截断/流式；启动对配置错误告警不阻断、使用时报错；
LLM 调用受可配置兜底超时

**Scale/Scope**: 触碰模块 `oryxos-core`（主体）、`oryxos-provider`、`oryxos-boot`、
`oryxos-tool`（仅两枚最小实现）、`oryxos-channel-cli`、`oryxos-cli`（chat 最小实现）；
预计新增/改动 18-24 个 Java 文件 + 配置

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| 原则 | 评估 | 结论 |
|---|---|---|
| I. 9 模块单体 | 不增删模块，布局不动 | PASS |
| II. 五大能力优先 | 恰为能力一+二机制，无治理层内容 | PASS |
| III. 自实现 ReAct | 本特性即 ReActLoop 实现，不引 Spring AI Agent 抽象 | PASS |
| IV. Spring AI 只用一半 | 直调 ChatModel 绕自动执行（D1）；显式 name 映射注册表（D2） | PASS（设计重点） |
| V. Tool 三档/SKILL.md | ToolRegistry/SandboxChecker 实现归 oryxos-tool（端口在 core），不拆模块；OryxTool 接口留 core；无 SKILL.md 加载 | PASS |
| VI. 审计 day one 落库 | 追加式 JSONL 即持久化留痕，字段对齐终表；SQLite 写入按 clarify 定案归存储 feature（核心阶段内完成） | PASS（载体为定案口径） |
| VII. 每个 user story 有可演示 demo | 演示=demo：`oryxos chat` 多轮问答 + Echo 测试工具走通循环；Demo 一完整闭环随工具 feature 复验（用户明确收缩） | PASS（附注） |

**Gate 结果：通过，无 Complexity Tracking。**

## Project Structure

### Documentation (this feature)

```text
specs/001-provider-react-loop/
├── plan.md              # 本文件
├── research.md          # Phase 0
├── data-model.md        # Phase 1
├── quickstart.md        # Phase 1
├── contracts/           # Phase 1
│   ├── provider-service.md
│   ├── react-loop.md
│   └── audit-events.md
└── tasks.md             # Phase 2（/speckit-tasks 产物，非本命令）
```

### Source Code (repository root)

```text
oryxos-core/                     # com.oryxos.core —— 本特性主战场之一
├── engine/ReActLoop.java                # 空壳→主循环（迭代控制/工具槽位/消息累积）
├── engine/PromptBuilder.java            # 空壳→人格+Bootstrap+历史+工具清单组装（不截断）
├── engine/ToolExecutor.java             # 新增：意图→OryxTool.execute 的串行执行槽位（依赖 core 内接口）
├── service/AgentService.java            # 已存在接口；新增 DefaultAgentService 实现（装配 Session+Loop）
├── session/Session.java                 # 已存在；补消息追加/读取；SessionManager 新增（内存 Map）
├── profile/Profile.java                 # 已存在 record；ProfileLoader 新增（SnakeYAML+校验，启动告警不阻断）
├── tool/OryxTool.java                   # 已存在接口
├── tool/ToolRegistry.java               # 新增：注册表 PORT 接口（core 只见接口）
├── sandbox/SandboxChecker.java          # 新增：校验挂点接口（本特性恒 ALLOW 实现）
└── audit/AuditRecorder.java             # 新增：LLM/工具调用→追加式 JSONL（字段对齐终表）

oryxos-provider/                 # com.oryxos.provider
├── ProviderService.java                 # 空壳→chat() 实现（解析 name→调 ChatModel→LlmResponse）
├── ProviderRegistry.java                # 新增：显式 name→ChatModel 映射 + 重名校验 + 不可用标记
├── ProviderConfig.java                  # 新增：name/model/apiKeyRef/baseUrl/timeout
├── FunctionCallingAdapter.java          # 新增：schema 注入 + tool call 意图解析（零执行）
└── ProviderException.java               # 新增：provider + 失败类型（CONFIG/NETWORK/TIMEOUT/AUTH/QUOTA/UPSTREAM）

oryxos-boot/                     # com.oryxos
├── config/ProviderAutoConfiguration.java # 新增：读 providers 段建 ChatModel 注册进 Registry
├── config/OryxOSProperties.java          # 新增：oryxos.* 配置绑定（providers、audit 目录、超时默认）
└── resources/application.yaml            # providers 段 + 移除本特性对应的启动兜底项

oryxos-tool/                     # com.oryxos.tool ——仅两枚最小实现，归属守技术方案第 10 章
├── MemoryToolRegistry.java                # 新增：ToolRegistry 接口的内存实现（本特性唯一实现）
└── AllowAllSandboxChecker.java            # 新增：SandboxChecker 恒 ALLOW 实现（US-4 换真实策略）

oryxos-channel-cli/              # CliChannel：接 AgentService.process 的对话循环
oryxos-cli/                      # ChatCommand（oryxos chat --profile <name>）最小实现
oryxos-storage/ oryxos-memory/ oryxos-web/   # 本特性零改动
```

**Structure Decision**: 9 模块布局不动。抽象与机制在 core（其他模块只依赖 core 的接口），
Provider 实现集中在 oryxos-provider，Spring 装配收敛 oryxos-boot，CLI 入口走
channel-cli + cli。**ToolRegistry/SandboxChecker 按技术方案第 10 章归 oryxos-tool**——
core 定义端口接口、oryxos-tool 提供最小实现（MemoryToolRegistry/AllowAllSandboxChecker
两文件），依赖方向仍是 tool→core、core 不感知实现；"三合一勿再拆"由此保住。
storage/memory/web 零改动符合"范围收缩到机制层"的定案。

## Complexity Tracking

> 无宪章违规，本节留空。
