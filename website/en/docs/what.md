# What is OryxOS

**OryxOS is a base system that runs and manages AI Agents (an Agent OS).** It installs on the enterprise's own machines, providing a unified runtime for business Agents (ops, support, HR, sales…) above, and plugging into models, channels, tools, memory, identity and audit infrastructure below.

In one line: Agent OS answers *what the shared infrastructure layer should look like when you run N Agents at once*.

## Five things an Agent OS must have

1. **Agent configuration & lifecycle** — Agents are configured, not coded;
2. **Unified outbound channels** — IM, email, Web, HTTP API share one channel layer;
3. **Unified inbound integrations** — LLM providers, tools, enterprise IT systems, knowledge bases;
4. **Unified memory** — long-term memory across sessions, reusable Skills, cross-Agent knowledge;
5. **Tool execution in a sandbox** — Function Calling with enforced security boundaries.

## Boundaries with neighbors

| | Frameworks (Spring AI, LangChain) | Orchestrators (Dify, Coze) | **OryxOS (Agent OS)** |
| --- | --- | --- | --- |
| Deliverable | Code | A workflow | A configured, resident Agent |
| Metaphor | Materials for you to build | Processes on someone's runtime | **A finished house, move-in ready** |
| Relation | Reused by OryxOS | Can run on top of OryxOS | Itself |

*A runtime makes one Agent run; an Agent OS governs a fleet of Agents.* OryxOS stays at the runtime layer — no visual orchestration.

## What we anchor to

Not to the term "Agent OS", but to the durable need of strictly-regulated enterprises (banking, government, telecom, energy, healthcare): **a fully controllable Agent base — data stays in, everything auditable, aligned with their Java stack.** Node.js/Python bases leave glue code at the seams of a Java estate; OryxOS closes that gap natively.

## Current delivery scope

The core phase delivers the **runtime kernel** of an Agent OS; the governance layer (multi-tenancy, SSO, full audit, tool policy) is the endgame, built out in extension & community phases.
