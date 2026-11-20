# Deployment Guide for AI Agents

This page is **written for coding agents (Claude Code, Copilot, …)**. Paste it into your agent so it can build and verify OryxOS according to the design contract.

````markdown
# OryxOS contract (for AI agents)

## One-liner
Java-native Agent OS: a Spring Boot 3.x monolith (JDK 21) where business Agents
share channels, model routing, memory, tools and audit.

## Stack (non-negotiable)
JDK 21 · Spring Boot 3.5.x · Spring AI 1.1.x + spring-ai-alibaba-starter-dashscope
· self-implemented ReAct loop · SQLite + Spring Data JPA + MEMORY.md · Picocli · virtual threads

## 9 modules & dependency direction (never break)
oryxos-core (abstractions + engine; everything depends on it)
← provider / memory / tool / web   ← storage / channel-cli / cli / boot
New channels/tools: add edge modules, never touch core.

## Red lines (violating any = rework)
1. Use Spring AI half-way: its provider abstraction, protocol conversion and
   @Tool schema generation only; DISABLE its automatic tool execution
   (otherwise tools get invoked twice).
2. ReAct loop is self-implemented (MAX_ITERATIONS default 10), not Spring AI's Agent abstraction.
3. Explicit provider name → ChatModel map; never scan ChatModel beans by type.
4. All tool code lives in one oryxos-tool module.
5. SKILL.md is NOT a tool — loaded by ContextLoader into the system prompt.
6. Audit tables tool_invocations & llm_calls are written from day one (not just logs).
7. Sandbox = app-level path/pattern allow-lists; SecurityManager is gone in JDK 21.
8. Out of core scope: auth, SSE, WebSocket, RBAC, rate limiting, fallback, parallel
   tool calls, semantic retrieval, multi-tenancy, SSO. Don't "helpfully" implement.

## Workflow
Spec-driven (Spec-Kit): constitution → specify → plan → tasks → implement,
run /speckit.analyze after each user story. Order: US-1 → US-2 → (US-3 ∥ US-4) → US-5.

## Acceptance = five demos
1. Weather+outfit via HTTP tool through the ReAct loop in `oryxos chat`
2. Preference remembered across restarts via save_memory/MEMORY.md
3. Zero-code PR digest: SKILL.md + community github-mcp/slack-mcp only
4. REST: create session → message → history → archive
5. Multi-endpoint flow: info/profiles/tools/invoke/memory
````

## For humans

The contract above condenses the four design docs under `doc/` in the repo. If your agent drifts, make it re-read this page — exactly how OryxOS itself is built.
