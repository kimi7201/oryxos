# Quick Start

> ⚠️ Core features under development. This page describes the **1.0 target experience**. To evaluate now, read the [deployment contract for AI Agents](./for-agent) and the repo docs.

## Three steps

### 1. Initialize the workspace

```bash
java -jar oryxos.jar init
```

Creates `.oryxos/`: `profiles/` (one YAML per Agent), `memory/MEMORY.md`, `skills/`, `mcp_servers.yaml`, `sessions/`, Bootstrap files (`AGENTS.md` / `SOUL.md` / `USER.md`), `oryxos.db`.

### 2. Configure an Agent (no code)

```yaml
name: default
identity:
  agent_name: Ory
  prompt: You are the team's ops assistant.
provider:
  name: deepseek      # explicit provider name, switchable at runtime
  model: deepseek-chat
tools: [http_get, read_file, save_memory, recall_memory]
```

API keys come from environment variables — never hard-coded in YAML.

### 3. Chat

```bash
java -jar oryxos.jar chat
```

```
> Check Beijing weather and tell me what to wear
⚙ http_get → weather JSON (ReAct round 1)
🤖 Clear, -2~7°C. Down jacket + scarf.
```

## REST API for business systems

```bash
curl -X POST http://localhost:8080/api/v1/sessions
curl -X POST http://localhost:8080/api/v1/sessions/{id}/messages
curl       http://localhost:8080/api/v1/sessions/{id}
curl -X DELETE http://localhost:8080/api/v1/sessions/{id}
```

Ten endpoints in the core phase — see [Web Service](./capabilities/web-service).

## Zero-code extension

Ship a new scenario with one `SKILL.md` plus community MCP servers — see [Tool System](./capabilities/tool).
