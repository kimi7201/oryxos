# Capability 4 · Tool System

Built-in + plugin tools, all wrapped into one `OryxTool` abstraction and registered in ToolRegistry — **the ReAct loop cannot tell where a tool came from.**

## Built-in tools (five)

| Group | Tools | Constraint |
| --- | --- | --- |
| File | read_file / write_file / list_dir | path allow-list |
| Shell | shell | command allow-list + timeout |
| HTTP | http_get / http_post | domain allow-list |
| Memory | save_memory / recall_memory | registered as built-in tools |

## Three tiers of plugin tools

> Rule: if tier 1 suffices, don't use tier 2; if tier 2 suffices, don't use tier 3.

### Tier 1 · Zero code (flagship): SKILL.md + community MCP servers

Write one Markdown describing intent, reference ready-made MCP servers (GitHub, Slack, Notion…). The LLM understands the task and composes calls itself. OryxOS parses no workflow — **intent to the LLM, capability to the infrastructure.**

SKILL.md follows the agentskills.io open standard: quality community Skills (from OpenClaw/Hermes ecosystems) can be imported after enterprise review.

### Tier 2 · Light code: your own MCP server

Any language; declared in `mcp_servers.yaml`. OryxOS acts as MCP client: connect at startup, register via `tools/list`, forward calls over JSON-RPC (stdio first). Ideal for internal ERP/CRM/CMDB.

### Tier 3 · Heavy code: Java @Tool beans

In-process invocation, best performance and integration depth (Spring Security, existing services).

## Sandbox

Core phase: application-level allow-lists (path/command/domain); violations throw `SandboxViolationException` and abort. SecurityManager is unavailable on JDK 21 by design. Full container isolation comes in the extension phase.
