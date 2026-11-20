# 快速开始

> ⚠️ 核心功能开发中，本页描述 **1.0 目标体验**，命令将在发布后可直接运行。当前想评估项目请阅读[写给 AI Agent 的部署指南](./for-agent)与仓库文档。

## 三步跑起来

### 1. 初始化工作区

```bash
java -jar oryxos.jar init
```

在当前目录创建 `.oryxos/` 工作区：

```
.oryxos/
├── profiles/            # Profile 配置（每个 Agent 一个 YAML）
├── memory/MEMORY.md     # 长期记忆
├── skills/              # SKILL.md 技能
├── mcp_servers.yaml     # MCP server 配置
├── sessions/            # 会话数据（SQLite）
├── AGENTS.md / SOUL.md / USER.md   # Bootstrap 文件
└── oryxos.db
```

### 2. 配置 Agent（不写代码）

编辑 `profiles/default.yaml`：

```yaml
name: default
identity:
  agent_name: 小羚羊
  prompt: 你是团队的运维助手，回答简洁，行动前确认。
provider:
  name: deepseek        # 显式 provider name，运行时可切换无 lock-in
  model: deepseek-chat
tools: [http_get, read_file, save_memory, recall_memory]
```

API key 通过环境变量注入（如 `DEEPSEEK_API_KEY`），不写死在 YAML 里。

### 3. 开聊

```bash
java -jar oryxos.jar chat
```

```
> 查一下北京天气并告诉我穿什么
⚙ http_get → 天气 JSON（ReAct 循环第 1 轮）
🤖 北京晴，-2~7°C，建议羽绒服加围巾。
```

## 给业务系统用（REST API）

```bash
# 创建会话 → 发消息 → 查历史 → 归档
curl -X POST  http://localhost:8080/api/v1/sessions
curl -X POST  http://localhost:8080/api/v1/sessions/{id}/messages
curl          http://localhost:8080/api/v1/sessions/{id}
curl -X DELETE http://localhost:8080/api/v1/sessions/{id}
```

核心阶段共 10 个端点，详见 [Web Service](./capabilities/web-service)。

## 零代码扩展一个新场景

写一份 `SKILL.md` + 复用社区 MCP server，不写一行代码上线新 Agent 场景——见 [Tool 体系 · 方式一](./capabilities/tool)。
