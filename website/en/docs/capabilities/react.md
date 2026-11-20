# Capability 2 · ReAct Loop (the Agent brain)

ReAct = Reason + Act: the LLM decides whether/which tool to call, sees the result, iterates until the final answer. **The single most critical piece of code — self-implemented in roughly tens of lines of Java**, not delegated to Spring AI's Agent abstraction, so the mechanism is fully mastered.

## The loop

<img src="/react-loop.svg" alt="ReAct loop" />

1. Append user message to Session history
2. PromptBuilder assembles the 4-part prompt
3. Call LLM via ProviderService
4. No tool call → return final response
5. Tool call → sandbox check → execute → append result to history
6. Repeat from 2; hard stop at MAX_ITERATIONS (default 10)

## The four prompt parts

| Part | Source |
| --- | --- |
| system prompt | identity prompt + Bootstrap files + SKILL.md (ContextLoader) |
| memory injection | session history + long-term memory (MemoryService) |
| history | Session messages, truncated to maxHistoryTurns (default 20) |
| tool list | the Profile's allowed tools, in Function Calling format |

## Design notes

- Full accumulation: Session holds the entire LLM + tool call chain — queryable and auditable;
- Synchronous model + virtual threads: plain code, thousands of concurrent sessions;
- Spring AI's automatic tool execution must stay disabled (the classic double-invocation bug).

Out of core scope: parallel tool calls, dynamic context compression, sub-agent delegation.
