# Capability 3 · Three-tier Memory

What separates an Agent OS from a chatbot: **state that survives conversations.** Three tiers — session, long-term, episodic; the core phase ships the first two.

## One facade

The ReAct loop talks only to `MemoryService`:

```
MemoryService
├── session memory   → SessionManager (SQLite; keyed by channel+user+profile)
└── long-term memory → LongTermMemory (.oryxos/memory/MEMORY.md)
```

Agents read/write memory through two built-in tools: `save_memory(content)` appends; `recall_memory(query)` keyword-searches.

## MEMORY.md

A plain Markdown list with date headers — no strict schema; the LLM understands whatever it wrote. Simple but effective. Truncated to the most recent ~4000 chars. Re-read (uncached) at every prompt assembly, so saves show up the very next turn.

## USER.md vs MEMORY.md

| | USER.md | MEMORY.md |
| --- | --- | --- |
| Written by | the user | the Agent (save_memory) |
| Nature | initial settings | growth record |

## Upgrade path reserved

`recallByKeyword` is designed to become `recall(mode)` (keyword | semantic) — swapping in a vector store (LanceDB Java / pgvector / JVector) later won't touch callers.

Core phase omits: auto-extraction, semantic search, episodic memory, claim/evidence wiki.
