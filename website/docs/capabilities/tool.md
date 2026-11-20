# 能力四 · Tool 体系（让 Agent 能干事）

Tool 是 Agent 调用的外部能力。内置 Tool + Plugin Tool 两类，全部统一为 `OryxTool` 抽象注册到 ToolRegistry——**ReAct 循环不感知 Tool 的来源**。

## 内置 Tool（五个起步）

| 组 | Tool | 约束 |
| --- | --- | --- |
| File | read_file / write_file / list_dir | 路径白名单 |
| Shell | shell | 命令白名单 + 超时 |
| HTTP | http_get / http_post | 域名白名单 |
| Memory | save_memory / recall_memory | 归 Memory 模块，按内置 Tool 注册 |

覆盖"读写文件、跑命令、调 API、记事"的最短链路。

## Plugin Tool 三档接入

> 选择标准：能用方式一就不用方式二，能用方式二就不用方式三。

### 方式一 · 零代码（主推）：SKILL.md + 复用社区 MCP

业务方写一份 markdown 描述意图 + 引用现成 MCP server（GitHub、Slack、Notion……），LLM 自己理解任务、自己组合调用。OryxOS 不解析步骤、不做工作流引擎——**把意图交给 LLM，把能力交给基础设施**。

```markdown
---
name: daily-pr-digest
description: 汇总昨日 GitHub PR 评审进度推送到 Slack
---
用 github-mcp 列昨日 PR，用 slack-mcp 推送到 #eng-review
```

注：SKILL.md 兼容 agentskills.io 开放标准——**OpenClaw / Hermes 社区的优质 Skill 经审查后可直接导入 OryxOS**。

### 方式二 · 轻代码：自写 MCP server

任何语言实现 MCP server，`mcp_servers.yaml` 声明连接。OryxOS 作为 MCP Client：启动时连接、tools/list 注册、调用经 JSON-RPC（stdio 优先）转发。适合接自家 ERP/CRM/CMDB。

### 方式三 · 重代码：Java @Tool 注解

直接写 Spring Bean，进程内调用，性能与集成深度最好；适合复用企业现有 Java 服务。

## Sandbox

核心阶段 = 应用层 Path/Pattern 白名单（文件/命令/域名三张名单），违规抛 `SandboxViolationException` 终止执行。不用 SecurityManager（JDK 21 已废）。Docker/bwrap 完整隔离放扩展。
