# Quickstart: 验证 Provider 抽象 + ReAct 循环机制

**Date**: 2026-12-06 | 本特性验收=机制链路（SC-001 定案）：假 ChatModel 自动化 +
Echo 测试工具人工演示 + 真实 Provider 冒烟。Demo 一完整闭环留待工具 feature 后复验。

## 前置

- JDK 21（PATH）；Maven：`D:/Programs/dev-tools/apache-maven-3.9.16/bin/mvn.cmd`（JAVA_HOME → JDK 21）
- 冒烟步骤需一家真实 Provider 密钥（建议 DeepSeek 或通义），环境变量注入
- 工作区：任意目录 `mkdir -p .oryxos/profiles && mkdir -p .oryxos/audit`，
  写 `default.yaml`（profile 名、providerName 引用、maxIterations 可选）

## 步骤

1. **构建**

   ```bash
   D:/Programs/dev-tools/apache-maven-3.9.16/bin/mvn.cmd -B clean package
   ```

   预期：9 模块 BUILD SUCCESS（storage/tool/memory/web 应零改动）。

2. **机制自动化验证（无密钥、无网络）**

   ```bash
   ...mvn.cmd -B test -pl oryxos-core,oryxos-provider
   ```

   预期全绿，逐条对应 spec：
   - ScriptedLlmClient 脚本序列 `[assistant+toolCalls(echo), assistant(终答)]` →
     循环两轮完成、历史含 tool 结果消息、Echo 结果进终答（US1 场景 1/4，SC-001；
     provider 层映射/留痕测试用假 ChatModel，分层依 research D9）
   - 无 toolCalls 单轮直答（US1 场景 2）；10 轮触顶强制终止+明确说明（FR-009/Edge）
   - 未注册工具名 → 失败结果交回模型不中断（Edge）
   - 重名 Provider 启动失败；未知名/缺凭证使用时报指明性错误（US2 场景 3，SC-005）
   - 每次调用后 `.oryxos/audit/*.jsonl` 各多一行且字段符合 schema（US3，SC-004）

3. **人工演示（真实模型，可选密钥）**

   ```bash
   export DEEPSEEK_API_KEY=sk-...
   java -jar oryxos-boot/target/oryxos-boot-0.1.0-SNAPSHOT.jar chat --profile default
   ```

   演示装配经 `oryxos chat --profile default --demo-tools=echo` 注册 Echo 工具（T018）：
   - 问"把'hello'用工具原样读给我"→ 观察其调用 Echo 后作答（US1 场景 1）
   - 问"你好"→ 单轮直答（US1 场景 2）
   - 连续多轮后引用首轮内容 → 回答体现记忆（US1 场景 3，SC-003）

4. **留痕与故障核对**

   ```bash
   wc -l .oryxos/audit/llm-calls.jsonl        # 行数 == 演示轮数（SC-002/004）
   tail -1 .oryxos/audit/tool-invocations.jsonl
   ```

   改错 key 再问一次：收到含 provider+类型 的错误、对话不崩、FAILED 行落盘（SC-005）。

## 通过判据

步骤 2 全绿为硬条件；步骤 3/4 人工过一遍即"可演示"达成。任一不符 → 记缺陷任务，
不带病进 `/speckit-analyze`。
