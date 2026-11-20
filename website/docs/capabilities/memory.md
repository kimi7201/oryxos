# 能力三 · Memory 三层记忆

Memory 是 Agent OS 区别于普通 chatbot 的核心能力：**跨对话保留状态**。三层设计（会话 / 长期 / 情景），核心阶段做前两层，情景记忆放扩展。

## 架构：一个门面

对 ReAct 循环只暴露一个 `MemoryService`，内部委托：

```
MemoryService（统一门面）
├── 会话记忆 → SessionManager（SQLite，按 channel+user+profile 联合标识）
└── 长期记忆 → LongTermMemory（.oryxos/memory/MEMORY.md 文件）
```

Agent 通过两个内置 Tool 主动读写记忆：`save_memory(content)` 追加、`recall_memory(query)` 关键词检索。

## MEMORY.md 长什么样

一个朴素的 Markdown 列表 + 日期 header，格式不做强约束——Agent 写什么 LLM 自己看得懂，简单但有效。超过 4000 字保留最近内容。

每次组装 Prompt 时整个文件重新读（不缓存），所以 `save_memory` 之后下一轮立刻生效。

## USER.md 与 MEMORY.md 的区别

| | USER.md | MEMORY.md |
| --- | --- | --- |
| 谁写 | 用户手写 | Agent 通过 save_memory 写 |
| 性质 | 初始设定 | 成长记录 |

两者都进 system prompt，来源和生命周期不同。

## 核心阶段不做

自动抽取（由 LLM 自己决定何时记）、语义检索、情景记忆、Memory Wiki（claim/evidence/矛盾检测）。

**升级空间已预留**：`recallByKeyword` 设计为可升级为带 mode 参数的 `recall`（keyword | semantic），扩展阶段切向量库（LanceDB Java / pgvector / JVector 三选一）不影响上层。
