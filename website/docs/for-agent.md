# 写给 AI Agent 的部署指南

这一页**不是给人看的，是给 Claude Code / Copilot 这类编码代理看的**。把它整页粘贴给你的 Agent，它就能按 OryxOS 的设计契约完成开发与验收——这与项目本身的 Spec-Driven 开发方式一致。

````markdown
# OryxOS 部署/开发契约（供 AI Agent 阅读）

## 项目一句话
Java 原生 Agent OS：Spring Boot 3.x 单体（JDK 21），多业务 Agent 共享渠道、
模型路由、记忆、工具、审计底座。Agent 是配置出来的，不是写出来的。

## 技术栈（非协商）
JDK 21 · Spring Boot 3.5.x · Spring AI 1.1.x + spring-ai-alibaba-starter-dashscope
· 自实现 ReAct loop · SQLite + Spring Data JPA + MEMORY.md 文件 · Picocli · virtual thread

## 九模块与依赖方向（不许破坏）
oryxos-core（抽象与引擎，所有模块依赖它）
← provider / memory / tool / web（四个能力模块，只依赖 core）
← storage / channel-cli / cli / boot（支撑模块）
加新 Channel/Tool 只在边缘加模块，不动 core。

## 红线（违反任何一条 = 返工）
1. Spring AI 只用一半：允许 Provider 抽象、协议转换、@Tool schema 生成；
   【禁止】它的自动 tool 执行——必须禁用，否则 tool 被调两次。
2. ReAct loop 自实现，不用 Spring AI 的 Agent 抽象；MAX_ITERATIONS 默认 10。
3. Provider 用显式 provider name → ChatModel 映射表，【禁止】扫描容器 ChatModel Bean。
4. Tool 相关合并于 oryxos-tool 一个模块，不拆 builtin/skill/mcp。
5. SKILL.md 不是 Tool：由 core 的 ContextLoader 加载进 system prompt。
6. 审计 day one 落库：tool_invocations 与 llm_calls 写 SQLite，不能只打日志。
7. Sandbox 用 Path/Pattern 白名单在应用层校验，不用 SecurityManager（JDK 21 已不可用）。
8. 核心阶段不做：认证/SSE/WebSocket/RBAC/限流/fallback/并行 Tool 调用/语义检索/
   多租户/SSO——留给扩展阶段，不要"顺手实现"。

## 开发流程
主体功能走 Spec-Kit：constitution → specify → plan → tasks → implement，
每个 user story 完成跑 /speckit.analyze 防漂移，git commit 标记。
推进顺序按依赖：US-1(对接LLM) → US-2(ReAct) → US-3(Memory)∥US-4(Tool) → US-5(Web)。

## 验收 = 五个 demo（全部可跑才算完成）
1. 查天气穿衣：oryxos chat 输入天气问题，Agent 走 ReAct 调 HTTP Tool 回复穿衣建议
2. 跨对话记偏好：对话一说"我项目用 Spring Boot"，Agent 调 save_memory；重启后对话二
   提问时能引用该记忆
3. 零代码 PR digest：只写 daily-pr-digest.md + 配置 github-mcp，Agent 自动拉 PR 汇总
4. Web 同步调用：外部系统 POST /sessions → messages → GET 历史 → DELETE 归档全链路
5. Web 多端点联动：info/profiles/tools/invoke/memory 五端点协同一次业务流程

## 环境事实
- 构建：mvn clean package；产物 oryxos-boot/target/oryxos-boot-*.jar，java -jar 启动
- 配置与密钥：环境变量注入（Profile 里 ${ENV_VAR} 占位），不明文落 YAML
- 骨架阶段 application.yaml 有"启动兜底"（排除数据源/JPA、model.*: none、占位 api-key），
  US-1 接 Provider、US-5 接存储时必须逐项移除
````

## 给人类读者

上面的契约浓缩自仓库 `doc/` 四份设计文档。如果你的 Agent 干活跑偏，让它重读这一页——这正是 OryxOS 自己开发时使用的工作方式。
