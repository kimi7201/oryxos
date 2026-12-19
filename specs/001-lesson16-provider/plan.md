# Implementation Plan: Provider——Agent 与大模型之间的统一对接层

**Branch**: `001-lesson16-provider` | **Date**: 2026-12-13 | **Spec**: [spec.md](./spec.md)

**Input**: Feature specification from `/specs/001-lesson16-provider/spec.md`

## Summary

为 OryxOS 交付核心能力一（US-1）：在 Spring AI 之上做薄包装 Provider 层。实例启动时按 `application.yaml` 全局层声明的 provider 列表**显式建表**（provider name → ChatModel，禁类型扫描），按 Profile 声明的 provider 名路由发起同步调用；工具说明只翻译（OryxTool → Spring AI ToolDefinition/ToolCallback）不执行（关闭 Spring AI 自动 tool 执行）；每次实际发出的 LLM 调用成败都落 `llm_calls` 表（含 success/error_message）。前置交付 Profile/ProfileLoader/ProfileRegistry（oryxos-core）。无 fallback/熔断/流式——故障直接上抛。

## Technical Context

**Language/Version**: Java 21（Temurin 21.0.13，`D:/Programs/jdk`；Maven `D:/Programs/dev-tools/apache-maven-3.9.16`）

**Primary Dependencies**: Spring Boot 3.5.10；Spring AI 1.1.2（`spring-ai-starter-model-openai`，已 dependency:tree 核实）；Spring AI Alibaba 1.1.2.3（`spring-ai-alibaba-starter-dashscope`，已核实）；SnakeYAML；Spring Data JPA + sqlite-jdbc；JUnit 5 + Mockito + AssertJ

**Storage**: SQLite（`.oryxos/oryxos.db`；本节只建 `llm_calls` 表，手工 SQL 建表脚本，不依赖 `hibernate.ddl-auto=update`）

**Testing**: JUnit 5（surefire 默认跑；`@Tag("integration")` 排除出 CI，本地 `-Dgroups=integration` 手动跑）

**Target Platform**: 单机私有部署（Linux/Windows 服务器），fat JAR 单进程

**Project Type**: Maven 多模块单体（9 模块，技术方案 §10），本节动 oryxos-core / oryxos-provider / oryxos-storage / oryxos-boot

**Performance Goals**: LLM 调用延迟以厂商为准；OryxOS 内部转发开销 ≤50ms（需求分析 NFR）；同步阻塞模型配合 virtual thread

**Constraints**: 凭证仅环境变量占位（`${DEEPSEEK_API_KEY:}` 式），不落明文；不做 fallback/hedge racing/熔断/流式/异步；避开 P3C/ASM 解析不了的 Java 18+ 语法形态（如增强 switch `default ->` 写法），静态检查是构建门禁

**Scale/Scope**: 核心阶段 2~3 个 provider 并存；单实例

## Constitution Check

*GATE: Must pass before Phase 0 research. Re-check after Phase 1 design.*

| 原则 | 判定 | 依据 |
| --- | --- | --- |
| I. JDK 21 + Spring Boot 3.x 单体（9 模块） | ✅ PASS | 落位严格照技术方案 §10：core/provider/storage/boot，不新增模块 |
| II. 五大核心能力优先 | ✅ PASS | 本节即能力一；治理层能力（查询界面/成本看板）明确不做 |
| III. 自实现 ReAct Loop | ✅ PASS（不适用但未违反） | ProviderService 不引入任何 Spring AI Agent/ChatClient 自动循环抽象；对外单方法 `chat(...)` 供后续 ReActLoop 调用 |
| IV. Spring AI 只用一半（NON-NEGOTIABLE） | ✅ PASS | 显式映射表（构造器逐条 put，无 `getBeansOfType`）；自动 tool 执行关闭（OpenAiChatOptions 内部执行开关置 false，见 research R2）；只用协议转换与 schema 生成 |
| V. Plugin Tool 三档接入 | ✅ PASS | 适配器在 oryxos-provider 内只做格式翻译，不建 Tool、不进 ToolRegistry、不动 oryxos-tool |
| VI. 存储与审计 day one 落库 | ✅ PASS | `llm_calls` 本节建表并写入（成功/失败都写），查询接口不做 |
| VII. Demo 驱动验收 | ✅ PASS | 验收锚点＝课件 harness（4 单测类+1 冒烟）＋US-2 后 Demo 一收口；无顺手优化项 |

**附加约束核对**：无认证/SSE/限流等越界项 ✅；单机部署 ✅；文档一致性（9 模块版）✅。

**Gate 结果：全部通过，Complexity Tracking 留空。**

## Project Structure

### Documentation (this feature)

```text
specs/001-lesson16-provider/
├── plan.md              # 本文件
├── research.md          # Phase 0：决策与依据（含 dependency:tree 核实结果）
├── data-model.md        # Phase 1：Profile/ProviderDef/LlmCall 结构与校验规则
├── quickstart.md        # Phase 1：验证/运行指南（含人工验收四步）
├── contracts/
│   ├── provider-service-api.md   # 对内服务契约：chat(sessionId, Profile, Prompt)
│   ├── config-schema.md          # 全局层 oryxos.providers + Profile 层 provider 段
│   └── llm-calls-ddl.md          # llm_calls 手工建表脚本契约
└── tasks.md             # /speckit-tasks 产出（本命令不创建）
```

### Source Code (repository root)

```text
oryxos-core/
└── src/main/java/com/oryxos/core/profile/
    ├── Profile.java              # 全字段记录类（含 provider 段 name/model/temperature）
    ├── ProfileLoader.java        # 扫 .oryxos/profiles/*.yaml，SnakeYAML 解析+校验
    └── ProfileRegistry.java      # Map<String, Profile> 内存索引
oryxos-provider/
└── src/main/java/com/oryxos/provider/
    ├── ProviderService.java      # 显式映射表 + chat(sessionId, Profile, Prompt)（骨架已存在，本节实现）
    ├── ProviderProperties.java   # oryxos.providers 全局层绑定
    ├── ToolSchemaAdapter.java    # OryxTool → Spring AI ToolDefinition/ToolCallback（只翻译）
    └── LlmCallAudit.java         # 用量记录门面（写经 oryxos-storage）
oryxos-storage/
└── src/main/java/com/oryxos/storage/
    ├── entity/LlmCall.java       # JPA 实体（含 success/error_message 列）
    └── repo/LlmCallRepository.java
oryxos-storage/src/main/resources/
    └── schema-oryxos.sql         # 手工建表脚本（llm_calls 首表）
oryxos-boot/src/main/resources/
    └── application.yaml          # 移除本节对应的骨架兜底；新增 oryxos.providers

测试随各模块 src/test/java；ProviderSmokeIT 在 oryxos-provider 测试目录，@Tag("integration")
```

**Structure Decision**: 沿用既有 9 模块骨架（技术方案 §10），四类产物各归其位：Profile 三件套归 core（provider 无关的抽象层）、模型对接归 provider、持久化归 storage、配置与自动配置收敛归 boot。跨模块依赖方向不变（provider→core，provider→storage 仅经 `LlmCallAudit` 接口注入实现于 boot 装配，避免 provider 直接依赖 storage 的实现细节——实现期若模块 pom 出现反向依赖诉求，触发软门禁停下讨论）。

## Post-Design Re-check（Phase 1 完成后）

data-model/contracts 未引入新对外概念：表列名、配置键、类名全部落在课件"本节交付物"与技术方案 §8.2/§9.2 既有命名内。Constitution 无新增违反。✅

**实现期备案（analyze I1/I2 处置，2026-12-14）**：课件第三步伪码 `profile.getProvider().getName()` / `prompt.getAvailableTools()` 为嵌套 getter 示意；实现沿用**骨架既有 `Profile` 扁平 record**（`providerName()`/`model()`）与 core `Prompt` record（`availableTools()`），不改既有字段面。第 17 节 ReActLoop 接线时按扁平访问器对齐课件。

## Complexity Tracking

> 无宪章违反，本表留空。
