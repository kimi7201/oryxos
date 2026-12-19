# Tasks: Provider——Agent 与大模型之间的统一对接层

**Input**: Design documents from `/specs/001-lesson16-provider/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/, quickstart.md

**Tests**: INCLUDED — spec 验收标准明确要求课件"验收 harness"测试套件承载验收；测试任务一律先于/伴随对应实现任务（harness 先行，红→绿）。

**Organization**: 按 spec.md 的 4 个用户故事分组；Foundational 承载三故事共用的 Profile/配置/存储基座。

## Format: `[ID] [P?] [Story] Description`

- **[P]**: 可并行（不同文件、无未完成依赖）
- **[Story]**: US1~US4 对应 spec.md 用户故事
- 路径为仓库真实模块路径（见 plan.md §Project Structure）

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: 构建与依赖就绪（多数骨架已存在，本节只做增量）

- [x] T001 [P] 核对并按需补齐 oryxos-storage/pom.xml 的 sqlite-jdbc 与 spring-boot-starter-data-jpa 依赖（缺则加，版本由父 pom 管理）
- [x] T002 根 pom.xml 的 maven-surefire-plugin 配置 `<excludedGroups>integration</excludedGroups>`（决策 R6），并在 oryxos-provider/pom.xml 确认 mockito 测试依赖存在
- [x] T003 [P] 按 .oryxos/profiles/default.yaml 建示例 Profile（字段与约束以 data-model.md §2 为准；name/provider.name/provider.model 必填）

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: Profile 三件套、全局配置绑定、llm_calls 落库通道——所有故事的地基

**⚠️ CRITICAL**: 本阶段完成前不得开始任何用户故事

- [x] T004 [P] 先写失败测试 oryxos-core/src/test/java/com/oryxos/core/profile/ProfileLoaderTest.java，覆盖课件 harness 表四验收点：合法 YAML 全字段解析 / 引用不存在的 provider 报错清晰 / 坏文件不阻断其余加载 / `${ENV:}` 占位从环境变量解析（此时因 ProfileLoader 未实现应红；`@Disabled` 与删断言禁止）
- [x] T005 [P] Profile 记录类 oryxos-core/src/main/java/com/oryxos/core/profile/Profile.java，字段以 data-model.md §2 为准（本阶段仅 name、provider.name、provider.model 参与校验，其余字段声明并透传，校验归后续节——决策 R7）
- [x] T006 ProfileLoader + ProfileRegistry oryxos-core/src/main/java/com/oryxos/core/profile/ProfileLoader.java 与 ProfileRegistry.java，使 T004 全绿（provider 段必填约束见 data-model.md §2；坏 Profile 记 ERROR 不阻断启动）
- [x] T007 [P] ProviderProperties oryxos-provider/src/main/java/com/oryxos/provider/ProviderProperties.java 绑定 `oryxos.providers`（字段/唯一性/空值约束以 data-model.md §1 为准：name 全局唯一、apiKey 解析后为空即非法）
- [x] T008 oryxos-boot/src/main/resources/application.yaml 接线：新增 `oryxos.providers` 全局层（契约 contracts/config-schema.md §1）；移除数据源/JPA 排除兜底并配 SQLite datasource 指向 .oryxos/oryxos.db、`ddl-auto=none`、schema 脚本初始化（决策 R5）；`spring.ai.model` 的 openai 自动配置保持关闭（决策 R1）
- [x] T009 [P] 手工建表脚本 oryxos-storage/src/main/resources/schema-oryxos.sql 建 llm_calls 表，逐列照抄 contracts/llm-calls-ddl.md（含 status/error_message 列与两个索引）
- [x] T010 [P] 先写失败测试 oryxos-storage/src/test/java/com/oryxos/storage/repository/LlmCallRepositoryTest.java，断言以 data-model.md §3 为准（能存能读；status 与 error_message 两列真实存在且可空性符合；error 无原因被拒绝或补全——当前无实体应红）
- [x] T011 LlmCall 实体 + LlmCallRepository oryxos-storage/src/main/java/com/oryxos/storage/entity/LlmCall.java 与 oryxos-storage/src/main/java/com/oryxos/storage/repository/LlmCallRepository.java，使 T010 全绿（列名/可空性以 data-model.md §3 为准，实体只映射不生成 DDL）
- [x] T012 LlmCallAudit oryxos-provider/src/main/java/com/oryxos/provider/LlmCallAudit.java，签名与语义按 contracts/provider-service-api.md 行为契约行 3/4/6（成功/失败都记；写入自身失败降级见 research.md 消解记录）

**Checkpoint**: Foundation ready——US1 可开工

## Phase 3: User Story 1 - 按配置用一个大模型完成一次对话调用 (Priority: P1) 🎯 MVP

**Goal**: ProviderService 显式映射表 + chat 主链路 + 用量成败留痕

**Independent Test**: 配置一个接入项（mock ChatModel 注入即可离线验证）：调用得到响应；失败路径先落审计再上抛；未知名报出含该名称的错误

### Tests for User Story 1

- [x] T013 [US1] 先写失败测试 oryxos-provider/src/test/java/com/oryxos/provider/ProviderServiceTest.java（本故事部分）：未知 provider 名 → 抛错点名且 0 次模型调用 0 条用量（data-model.md §1 语义，行为契约行 2）；调用抛 RuntimeException → 审计先落 status=error+原因 再原样上抛（行 3；对应课件回归点②，方法名英文、@DisplayName 存中文原文）

### Implementation for User Story 1

- [x] T014 [US1] 实现 oryxos-provider/src/main/java/com/oryxos/provider/ProviderService.java：构造器按 ProviderProperties 逐条建 OpenAiChatModel 显式入表（决策 R1；key 缺失/名字重复启动快速失败，约束见 data-model.md §1.name/§1.apiKey）；`chat(String, Profile, Prompt)` 主链路（不含工具，T021 补）使 T013 全绿；新建 ProviderNotFoundException（同包）。**H3 写前门禁**：先对 spring-ai-openai-1.1.2 核实 `internalToolExecutionEnabled` 与 OpenAiApi/OpenAiChatOptions 实际 API，核实不到即停（R2）
- [x] T015 [US1] 补成功路径审计测试并跑通（同文件追加）：成功后 llm_calls 记 provider/model/token 三元组/latency/status=success，model 取 Profile 声明值（data-model.md §3；Clarifications Q2）
- [x] T016 [US1] oryxos-provider/src/test/java/com/oryxos/provider/ProviderSmokeIT.java：`@Tag("integration")` + `@EnabledIfEnvironmentVariable(named="DEEPSEEK_API_KEY", matches=".+")`，真调一次并核 llm_calls 落行（research.md 消解记录；运行方式见 quickstart.md）

**Checkpoint**: US1 独立可验——单家模型调通且留痕

## Phase 4: User Story 2 - 改一行配置切换模型，上层零改动 (Priority: P2)

**Goal**: 多 provider 并存按名路由不串台、加载期引用校验

**Independent Test**: mock 双 provider 各调一次，被引用户精确命中；Profile 引用缺失名在加载期报错点名

### Tests for User Story 2

- [x] T017 [US2] ProviderServiceTest 追加关键回归①"按名路由_两个provider不串台"（mock 双 ChatModel，kimi times(1)/deepseek never()，逐断言对齐课件第四节测试代码原文，@DisplayName 存原文）于 oryxos-provider/src/test/java/com/oryxos/provider/ProviderServiceTest.java
- [x] T018 [US2] ProviderServiceTest 追加：重复 provider name 启动报冲突点名（data-model.md §1.name）；ProfileLoaderTest 复核"引用不存在 provider 加载期报错、不静默回退"已随 T004/T006 覆盖，缺则补（对应 FR-005/010）

### Implementation for User Story 2

- [x] T019 [US2] 按 T017/T018 结果修 ProviderService/ProviderProperties（预期主逻辑 T014 已满足，本任务以验证与小修为内容，文件同 T014/T007）

**Checkpoint**: US1+US2——多 provider 路由可信

## Phase 5: User Story 3 - 携带工具说明发起调用，模型的工具意图原样交回 (Priority: P3)

**Goal**: OryxTool → Spring AI schema 翻译；Provider 绝无执行路径

**Independent Test**: 构造带工具请求（mock 模型回 tool_calls）：schema 字段一一对齐；意图原样返回且任何回调执行计数为 0

### Tests for User Story 3

- [x] T020 [P] [US3] 先写失败测试 oryxos-provider/src/test/java/com/oryxos/provider/ToolSchemaAdapterTest.java：OryxTool 的 name/description/parametersSchemaJson 翻译后与 ToolDefinition 字段一一对齐；产物不含执行逻辑（以 data-model.md §4 为准）
- [x] T021 [US3] ProviderServiceTest 追加关键回归③"带工具schema调用_请求里关闭了自动执行"：ArgumentCaptor 捕获请求 options 断言自动执行为关闭；mock 响应带 tool_calls 时完整交回、执行计数 0（对应 FR-006/007 行为契约行 5）

### Implementation for User Story 3

- [x] T022 [US3] 实现 oryxos-provider/src/main/java/com/oryxos/provider/ToolSchemaAdapter.java 使 T020 全绿（只读 schema 回调抛异常保险，决策 R3）；chat 主链路接入工具清单使 T021 全绿（同包 ProviderService.java）

**Checkpoint**: US3——"只翻译不执行"有守门测试

## Phase 6: User Story 4 - 凭证安全与用量可查 (Priority: P3)

**Goal**: 缺 key 快速失败点名、provider 清单查询面、无明文密钥

**Independent Test**: 清空环境变量启动得点名错误；providerNames() 返回配置清单；密钥扫描 0 命中

### Tests for User Story 4

- [x] T023 [P] [US4] ProviderServiceTest 追加：apiKey 解析后为空 → IllegalStateException 点名 provider 与环境变量位置（data-model.md §1.apiKey；FR-011）

### Implementation for User Story 4

- [x] T024 [US4] ProviderService 增加 `providerNames()`（FR-002，行为契约"接口面"），T023 全绿；全仓 grep 明文密钥扫描 `sk-|api-key: [^$]` 命中即清（SC-005，config-schema.md §3）

**Checkpoint**: US4——安全与查询面收口

## Phase 7: Polish & Cross-Cutting Concerns

- [x] T025 全量门禁：`export JAVA_HOME=D:/Programs/jdk && D:/Programs/dev-tools/apache-maven-3.9.16/bin/mvn.cmd -B clean verify` 全绿（含 P3C/SpotBugs/FindSecBugs/PMD/Spotless；确认 ProviderSmokeIT 被排除）
- [x] T026 跨节回归确认：Phase 2~6 全部测试连同既有骨架测试一次跑绿（本节前序=空，此为后续节基线）
- [x] T027 按 quickstart.md 人工验收四步交用户执行（真 key 冒烟/换模型/搞坏 key——harness 判不了的部分，留人工）
- [x] T028 跑 `/speckit-analyze` 核 spec-plan-tasks-代码一致性（lesson-dev 第 6 步；漂移修复方向由人定）

### analyze 后补登（漂移 E1 处置：artifacts 追平代码，2026-12-14）

- [x] T029 装配 LLM 审计 JPA 实现 oryxos-boot/src/main/java/com/oryxos/boot/audit/JpaLlmCallAudit.java（plan §Structure Decision"boot 桥接 provider 接口与 storage 仓库"的落地件；降级契约行 6 在实现内 try/catch）
- [x] T030 装配 Spring 配置 oryxos-boot/src/main/java/com/oryxos/boot/config/OryxosProviderConfiguration.java（@EnableConfigurationProperties + ProviderService/ProfileRegistry 两 Bean，knownProviderNames 取全局层——core 对 provider 零依赖的方向约束）

---

## Dependencies & Execution Order

### Phase Dependencies

- **Setup (T001~T003)**: 立即可始
- **Foundational (T004~T012)**: 依赖 Setup；**阻塞所有故事**（内部顺序：T004→T005/T007/T009/T010 → T006/T008/T011 → T012）
- **US1 (T013~T016)**: 依赖 Foundational
- **US2 (T017~T019)**: 依赖 US1（同文件 ProviderServiceTest 追加，避免并行冲突）
- **US3 (T020~T022)**: T020 依赖 Foundational（与 US1 实现无文件冲突可并行）；T021/T022 依赖 T014 完成（同文件）
- **US4 (T023~T024)**: 依赖 US1
- **Polish (T025~T028)**: 依赖全部故事

### Within Each User Story

- 测试先写、先红、后实现（反作弊条款：禁止改测试迁就实现）
- T014 的 H3 核实步骤前置到任何 ChatModel API 书写之前

### Parallel Opportunities

- T001/T003、T004/T005/T007/T009/T010 各为 [P]（不同文件）
- Foundational 内：core 线（T004→T005→T006）与 storage 线（T009→T010→T011）与 provider 配置线（T007）可并行
- T020（adapter 测试，独立新文件）可与 US1 实现并行

## Parallel Example: Foundational

```bash
# 三线并行启动：
Task: "ProfileLoaderTest（先红）in oryxos-core/src/test/java/.../ProfileLoaderTest.java"
Task: "llm_calls DDL 脚本 in oryxos-storage/src/main/resources/schema-oryxos.sql"
Task: "ProviderProperties in oryxos-provider/src/main/java/.../ProviderProperties.java"
```

## Implementation Strategy

### MVP First (US1)

1. Phase 1 → Phase 2（地基）→ Phase 3（US1）
2. **STOP & VALIDATE**: ProviderServiceTest + LlmCallRepositoryTest 全绿即 MVP 成立（单家调通 + 留痕）
3. 本节无独立 demo，MVP 后继续 US2~4；终局验证在第 17 节 Demo 一

### Incremental Delivery

US2（不串台）→ US3（工具翻译守门）→ US4（安全收口）→ Polish（全量门禁 + analyze）。每故事完成跑该模块测试，红了当场修（lesson-dev 写后 DoD）。

## Notes

- 关键回归①②③（T017/T013/T021）断言逻辑逐条对齐课件原文，方法名英文 + `@DisplayName` 存课件中文原文以便对号
- 新增对外类 LlmCallAudit/ProviderProperties/ProviderNotFoundException 均在课件正文（第三步代码骨架）中点名，非清单外发明；若实现中需要其他新对外概念 → 软门禁停下
- 测试全绿 ≠ 完成：T027 人工项由用户过
