# 能力二 · ReAct 循环（Agent 大脑）

ReAct = Reason + Act：LLM 思考要不要调工具、调哪个，执行后看结果，再决定下一步，直到给出最终响应。**这是 OryxOS 最核心的一段代码，且是自实现的**——不依赖 Spring AI 的 Agent 抽象，核心循环约数十行 Java，让实现者完整掌握 Agent 的工作机制。

## 循环流程

<img src="/react-loop.svg" alt="ReAct 循环" />

1. 用户消息追加到 Session 对话历史
2. PromptBuilder 组装四部分 Prompt
3. 调 ProviderService → LLM
4. 响应无 Tool 调用 → 返回最终响应
5. 有 Tool 调用 → Sandbox 校验 → ToolExecutor 执行 → 结果回填对话历史
6. 回到第 2 步；达到 MAX_ITERATIONS（默认 10）强制结束

## Prompt 的四部分

| 部分 | 来源 |
| --- | --- |
| system prompt | Profile identity prompt + Bootstrap 文件 + SKILL.md（ContextLoader） |
| Memory 注入 | 会话历史 + 长期记忆（MemoryService） |
| 对话历史 | Session messages，按 maxHistoryTurns 截断（默认 20 轮） |
| Tool 列表 | Profile 可用 Tool 子集，Function Calling 格式 |

## 设计要点

- **消息全程累积**：Session 包含完整 LLM 调用链与 Tool 调用链，对外可查可审计；
- **同步执行模型**：阻塞代码 + virtual thread，直观又能扛并发；
- **Spring AI 自动 tool 执行必须禁用**（否则 tool 被调两次）——这是本项目最常见的一类 bug。

核心阶段不做：Tool 并行调用、上下文动态压缩、Agent 间任务委托（sub-agent）。
