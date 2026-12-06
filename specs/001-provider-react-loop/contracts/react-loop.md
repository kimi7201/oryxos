# Contract: ReAct 循环与工具槽位（core ⇄ cli）

## AgentService（对话唯一入口）

```java
// com.oryxos.core.service.AgentService（已存在）
String process(Profile profile, Session session, String userMessage);
// DefaultAgentService：Session 就绪 → ReActLoop.process → 返回终答
```

## ReActLoop

```java
// com.oryxos.core.engine.ReActLoop（骨架空壳 → 本特性实现）
String process(Profile profile, Session session, String userMessage);
```

每轮固定序列（D5，全部追加进 session.messages）：
①user 消息 → ②PromptBuilder 组装（identity/Bootstrap + 全量历史 + 工具清单；不截断）
→ ③`LlmClient.chat` → ④无 toolCalls 返回终答；有则 ⑤assistant(+toolCalls) + 逐条
tool 结果 → 回②。迭代计数达 `profile.maxIterations`（默认 10）→ 返回固定"未完成任务"
说明（FR-009）。同一响应多 toolCalls 按序串行（FR-010）。

## 工具槽位（机制层，零业务工具）

端口在 core、实现在 oryxos-tool（技术方案第 10 章"三合一勿再拆"，依赖方向 tool→core）：

```java
// com.oryxos.core.tool.OryxTool（已存在）：getName / getDescription / getInputSchema / execute
// com.oryxos.core.tool.ToolRegistry（新增，PORT 接口）
void register(OryxTool tool);              // 重名报错
Optional<OryxTool> lookup(String name);
List<ToolSchema> schemasFor(Collection<String> profileToolNames);  // 供 PromptBuilder
// 实现：com.oryxos.tool.MemoryToolRegistry（oryxos-tool，内存 Map，本特性唯一实现）

// com.oryxos.core.sandbox.SandboxChecker（新增接口）：SandboxDecision check(OryxTool, args)
// 实现：com.oryxos.tool.AllowAllSandboxChecker（oryxos-tool，恒 ALLOW；US-4 换真实策略不动循环）

// com.oryxos.core.engine.ToolExecutor（新增）
ToolResult execute(ToolCallIntent intent); // 查表→SandboxChecker→执行→指数退避重试≤3→留痕
```

- 未注册工具名/参数非法 → `ToolResult.failed("unknown tool / bad args")` 交回模型，不中断循环（Edge case）。
- Echo 测试工具不进默认装配；演示注册路径：`oryxos chat --demo-tools=echo` 在装配层把
  EchoTool 实例注册进 MemoryToolRegistry（quickstart 步骤 3 依赖此开关）。

## CLI 入口（最小）

```text
oryxos chat --profile <name>
  → ProfileLoader.load(.oryxos/profiles/<name>.yaml)   # 缺失/非法：清晰报错退出
  → Session(channel="cli", user=系统用户名, profile)   # 同一进程内复用
  → REPL: stdin → AgentService.process → stdout，Ctrl+D/exit 结束（D10）
```
