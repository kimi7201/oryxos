# Tasks: 对接 LLM 与 ReAct 循环（机制层）

**Input**: Design documents from `specs/001-provider-react-loop/`

**Prerequisites**: plan.md, spec.md, research.md, data-model.md, contracts/ (provider-service / react-loop / audit-events), quickstart.md

**Tests**: 包含——spec 验收（SC-001~006）以自动化机制验证为硬条件（quickstart 步骤 2），故测试任务内建于各 story 阶段。

**Organization**: 按 user story 分组；US1=机制循环（P1，MVP）、US2=多 Provider 按名选用（P2）、US3=留痕与报错（P3）。

## Path Conventions

Maven 九模块骨架已存在，路径为模块相对：`oryxos-core/src/main/java/com/oryxos/core/...`；
测试在对应模块 `src/test/java`。

## Phase 1: Setup (Shared Infrastructure)

**Purpose**: 依赖与配置就绪

- [ ] T001 核对根 `pom.xml` 依赖矩阵（Spring Boot 3.5.10 / Spring AI 1.1.2 / spring-ai-alibaba-starter-dashscope 1.1.2.3，research D3；确认 dashscope 与 openai connector 在 `oryxos-provider/pom.xml` 可解析，禁用构件名 spring-ai-alibaba-starter 不得出现）
- [ ] T002 在 `oryxos-boot/src/main/resources/application.yaml` 新增 `oryxos.providers` 配置段（格式依 contracts/provider-service.md 配置契约），并按 research D8 定点移除 model 装配相关启动兜底、保留数据源排除与占位 key 兜底

## Phase 2: Foundational (Blocking Prerequisites)

**Purpose**: 跨 story 共享的数据类型、注册表、审计器、加载器与装配

**⚠️ CRITICAL**: 本阶段完成前不得开始任何 user story

- [ ] T003 [P] 新建 LLM 调用数据类型 LlmRequest/LlmResponse/ToolSchema/ToolCallIntent/Usage（record）在 `oryxos-core/src/main/java/com/oryxos/core/provider/`——字段与规则依 contracts/provider-service.md C1；Usage 的"不可得"语义依 `data-model.md` LlmCallRecord.inputTokens / LlmCallRecord.outputTokens 的可空规则（本任务补充：内存类型用 `Usage.UNAVAILABLE` 常量表达）
- [ ] T004 [P] 扩展 `oryxos-core/src/main/java/com/oryxos/core/model/Message.java` 支持工具调用意图与工具结果条目——role 三值与 content 结构依 `data-model.md` Message.role / Message.content（含"assistant 携意图时 toolCalls 为独立字段"的本任务收窄）与"循环内追加序"小节
- [ ] T005 [P] 新建 ProviderConfig 与 ProviderException 在 `oryxos-provider/src/main/java/com/oryxos/provider/`——name 必填唯一、apiKeyRef 禁明文、timeoutSeconds 默认 300 依 `data-model.md` ProviderConfig.name / ProviderConfig.model / ProviderConfig.apiKeyRef / ProviderConfig.baseUrl / ProviderConfig.timeoutSeconds（timeout 默认值为 research D7 的本任务补充）；异常类型枚举依 research D7
- [ ] T006 新建 `oryxos-provider/src/main/java/com/oryxos/provider/ProviderRegistry.java`：显式 name→ChatModel 映射、重名注册报错、UNAVAILABLE 标记与查询接口——状态语义依 `data-model.md` ProviderConfig"状态"小节（READY ⇄ UNAVAILABLE），解析规则依 research D2
- [ ] T007 新建 AuditRecorder/AuditSink/JsonlSink 在 `oryxos-core/src/main/java/com/oryxos/core/audit/`——事件字段依 `data-model.md` LlmCallRecord（timestamp/profileName/sessionId/provider/model/inputTokens/outputTokens/status/error）与 ToolCallRecord（timestamp/profileName/sessionId/toolName/argsSummary/status/attempts/error）字段行；行格式、路径、写入失败告警语义依 contracts/audit-events.md；AuditSink 为唯一写通道（不变式 4）
- [ ] T008 [P] 新建 `oryxos-core/src/main/java/com/oryxos/core/profile/ProfileLoader.java`：SnakeYAML 加载 `.oryxos/profiles/<name>.yaml` + 校验——约束依 `data-model.md` Profile.name / Profile.providerName / Profile.maxIterations / Profile.tools / Profile.bootstrap；"启动告警不阻断、使用时报错"依 spec FR-005
- [ ] T009 [P] 新建 `oryxos-core/src/main/java/com/oryxos/core/session/SessionManager.java` 内存版——Session.id 派生规则依 `data-model.md` Session.id（channel+userId+profileName），累积不截断依 Session.messages 行，归档/清零状态流转依 Session.status 行（active → archived，本任务补充：归档后同键新建即新会话，FR-013）
- [ ] T010 新建 OryxOSProperties 与 ProviderAutoConfiguration 在 `oryxos-boot/src/main/java/com/oryxos/config/`：绑定 `oryxos.*`，按 providers 段手工构造 ChatModel 注册进 ProviderRegistry（research D3，规避 starter 自动装配歧义），校验失败走告警+UNAVAILABLE（D2）

**Checkpoint**: 类型/注册表/审计器/装配就绪，story 可开工

## Phase 3: User Story 1 - 对话循环机制 (Priority: P1) 🎯 MVP

**Goal**: 命令行问 Agent，模型决定调工具→执行→回填→再推理→终答；迭代触顶明确终止

**Independent Test**: 假 ChatModel 脚本序列驱动循环全链路（quickstart 步骤 2 前四条 + T017）

- [ ] T011 [P] [US1] 新建测试夹具 ScriptedLlmClient（实现 LlmClient 接口、可编程返回"assistant+toolCalls→assistant 终答"脚本，驱动循环层测试）与 EchoTool（注册即可用的回声工具）在 `oryxos-core/src/test/java/com/oryxos/core/testutil/`——夹具语义依 research D9；EchoTool 仅经 --demo-tools 开关或测试注册（contracts/react-loop.md）；provider 层的假 ChatModel 见 T021
- [ ] T012 [US1] 新建 LlmClient 接口于 `oryxos-core/src/main/java/com/oryxos/core/provider/LlmClient.java`，并在 `oryxos-provider/src/main/java/com/oryxos/provider/ProviderService.java` 实现基础调用路径（单 Provider 直调 ChatModel.call，绕自动执行，research D1）——请求/响应结构依 contracts/provider-service.md
- [ ] T013 [P] [US1] 实现 `oryxos-core/src/main/java/com/oryxos/core/engine/PromptBuilder.java`：identity/Bootstrap + 全量历史 + 工具清单组装，不截断——组装内容依 research D5/契约 react-loop.md ②；Bootstrap 缺失跳过依 D10
- [ ] T014 [US1] 新建 ToolRegistry PORT 接口于 `oryxos-core/src/main/java/com/oryxos/core/tool/ToolRegistry.java`、SandboxChecker 接口于 `oryxos-core/src/main/java/com/oryxos/core/sandbox/SandboxChecker.java`、ToolExecutor 于 `oryxos-core/src/main/java/com/oryxos/core/engine/ToolExecutor.java`（查表→SandboxChecker→执行→指数退避≤3→留痕调用）；新建两枚最小实现于 oryxos-tool（归属依技术方案第 10 章，依赖方向 tool→core）：`oryxos-tool/src/main/java/com/oryxos/tool/MemoryToolRegistry.java` 与 `oryxos-tool/src/main/java/com/oryxos/tool/AllowAllSandboxChecker.java`（如缺则补 `oryxos-core` 依赖声明于 oryxos-tool/pom.xml）——语义依 contracts/react-loop.md"工具槽位"；ToolCallRecord.attempts 依 `data-model.md`（本任务补充：attempts 由 ToolExecutor 计数）
- [ ] T015 [US1] 实现 `oryxos-core/src/main/java/com/oryxos/core/engine/ReActLoop.java` 主循环（七步、串行多工具、maxIterations 触顶固定终止语）——每轮序列依 contracts/react-loop.md ReActLoop 小节；状态机依 `data-model.md` 循环轮次
- [ ] T016 [US1] 新建 `oryxos-core/src/main/java/com/oryxos/core/service/DefaultAgentService.java`：Session 就绪（T009）→ ReActLoop.process → 返回终答，完成 Spring 装配接线
- [ ] T017 [US1] 新建 `oryxos-core/src/test/java/com/oryxos/core/engine/ReActLoopTest.java`：US1 场景 1-4、FR-009 触顶、未注册工具 Edge、FR-011 工具失败重试（attempts=3 交回模型）、历史追加序断言——脚本夹具 T011，判据依 spec Acceptance Scenarios 与 SC-001/002
- [ ] T018 [P] [US1] 实现 `oryxos-channel-cli/src/main/java/com/oryxos/channel/cli/CliChannel.java` 对话循环与 `oryxos-cli/src/main/java/com/oryxos/cli/commands/ChatCommand.java`（`oryxos chat --profile <name>`，REPL，Ctrl+D/exit），并支持 `--demo-tools=echo` 开关：装配层把 EchoTool 注册进 MemoryToolRegistry（演示路径依 contracts/react-loop.md，quickstart 步骤 3 依赖）

**Checkpoint**: `oryxos chat` 可演示完整循环（US1 独立成立）

## Phase 4: User Story 2 - 多供应商按名显式选用 (Priority: P2)

**Goal**: 多 Provider 并存零歧义：显式映射、未知名报错不回退、改引用即换供应商

**Independent Test**: 双假 ChatModel 并存按名调用 20 次核对目标一致（T021）

- [ ] T019 [US2] 实现 `oryxos-provider/src/main/java/com/oryxos/provider/FunctionCallingAdapter.java`：OryxTool schema→请求注入、ChatResponse→ToolCallIntent 提取，零执行零回调注册——规则依 contracts/provider-service.md 语义表与宪章 IV
- [ ] T020 [US2] 改造 `oryxos-provider/src/main/java/com/oryxos/provider/ProviderService.java` 将 T012 调用路径接入 Registry 显式解析：未知名 ProviderException(CONFIG)、UNAVAILABLE 使用时报错、按 ProviderConfig.timeoutSeconds 生效超时——依 research D2/D7；ProviderConfig.name 依 `data-model.md`
- [ ] T021 [P] [US2] 新建 `oryxos-provider/src/test/java/com/oryxos/provider/ProviderRegistryTest.java` 与 `oryxos-provider/src/test/java/com/oryxos/provider/ProviderServiceTest.java`：以假 ChatModel（provider 层脚本实现，与 core 层 ScriptedLlmClient 分层对应，research D9）驱动：重名注册失败、未知名不回退、双 provider 各 10 次调用目标一致、FR-006 配置变更仅重启后生效（运行期 Registry 不随 yaml 外部改动变化）（SC-006、US2 场景 1/3）
- [ ] T022 [US2] Profile 引用贯通端到端测试在 `oryxos-core/src/test/java/com/oryxos/core/service/DefaultAgentServiceTest.java`：改 profile 引用名（重启语义下）→ 后续调用换目标（US2 场景 2）；Profile.providerName 依 `data-model.md`

**Checkpoint**: 多供应商语义完整，US1 回归不破

## Phase 5: User Story 3 - 全程留痕与故障明确报错 (Priority: P3)

**Goal**: 每次模型调用/工具执行皆留痕、错误指明对象与类型、0 静默失败

**Independent Test**: 成功+故障混合跑一轮，逐条核对 JSONL 与报错文案（quickstart 步骤 4）

- [ ] T023 [US3] 实现异常映射与包裹：connector 异常→ProviderException 六类、message 必含 provider name+类型；超时强制终止归 TIMEOUT 在 `oryxos-provider/src/main/java/com/oryxos/provider/ProviderExceptionMapper.java`——依 research D7；终态唯一依 `data-model.md` 调用生命周期
- [ ] T024 [P] [US3] 新建留痕集成测试 `oryxos-core/src/test/java/com/oryxos/core/audit/AuditRecorderTest.java` 与 `oryxos-provider/src/test/java/com/oryxos/provider/ProviderAuditIT.java`：行数==调用数、字段齐全（SC-004）、用量缺失写 "unavailable" 不伪造（US3 场景 3）、FAILED 亦留痕（SC-005）——schema 依 contracts/audit-events.md，LlmCallRecord.status / LlmCallRecord.inputTokens 依 `data-model.md`
- [ ] T025 [P] [US3] 新建 `oryxos-provider/src/test/java/com/oryxos/provider/LiveProviderSmokeTest.java`（`@EnabledIfEnvironmentVariable` 开关，真实 Provider 1 次文本+1 次工具意图调用）——场景依 quickstart 步骤 3 与 D9

**Checkpoint**: US1+US2+US3 全部独立可验

## Phase 6: Polish & Cross-Cutting

- [ ] T026 核对 `.oryxos/audit/*.jsonl` 字段与技术方案第 10 章 llm_calls/tool_invocations 列的对齐性并补映射注记在 `specs/001-provider-react-loop/contracts/audit-events.md`（D4 不变式 3 的收尾）
- [ ] T027 执行 `specs/001-provider-react-loop/quickstart.md` 全部四步验证并记录结果
- [ ] T028 对 `specs/001-provider-react-loop/` 下的 spec.md、plan.md、tasks.md 运行 `/speckit-analyze` 跨 artifact 一致性检查，修复发现的漂移（宪章硬性环节）
- [ ] T029 更新 `CLAUDE.md` 技术栈小节中的"骨架阶段启动兜底"说明：记录本特性已定点移除项与仍保留项（仅限该段落，纯文档，不触碰 constitution 相关与其他章节）

---

## Dependencies & Execution Order

### Phase Dependencies

- Setup（P1 阶段 T001-T002）→ Foundational（T003-T010，BLOCKING）→ US1（T011-T018）→ US2（T019-T022）→ US3（T023-T025）→ Polish（T026-T029）
- US2/US3 理论上可并行于 US1 之后，但 T020/T023 与 T012 同文件（ProviderService.java）——按序执行避免冲突；单人推进即严格串行

### Within Each User Story

- 夹具/测试（T011）先写先红 → 实现 → 转绿；T015 依赖 T013/T014/T012；T016 依赖 T015

### Parallel Opportunities

- T001/T002；T003-T009 大部（不同文件）；T011 与 T013；T018 与 T017；T021/T024/T025（不同测试文件）

## Parallel Example: Foundational

```text
并行组：T003（core/provider 类型）| T004（Message）| T005（provider 类型）| T008（ProfileLoader）| T009（SessionManager）
串行依赖：T006 依赖 T005；T007 依赖 T003；T010 依赖 T006
```

## Implementation Strategy

### MVP First

1. Phase 1+2 → Checkpoint
2. Phase 3（US1）→ 独立验证"机制循环可演示" → 即 MVP，可打 commit
3. Phase 4（US2）→ Phase 5（US3）→ 各自独立回归后合并

### 注意

- Demo 一完整闭环不在本特性（工具收缩定案），Polish 后仅机制 demo；
- 每完成一个 Phase 建议 git commit（宪章工作流）；T028 analyze 不可跳。

## Notes

- [P]=不同文件可并行；[USn]=story 归属；文件路径即改动点
- 本清单每任务的字段约束引用均指向 `data-model.md` 对应 `Entity.field`（canonical source）
