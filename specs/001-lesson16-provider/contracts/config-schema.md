# Contract: 配置模式（全局层 + Profile 层）

两层配置各管一段：全局层解决"连不连得上"，Profile 层解决"这个 Agent 怎么用"（课件第一步；字面量与课件逐字对齐）。

## 1. 全局层：`oryxos-boot/src/main/resources/application.yaml`

```yaml
oryxos:
  providers:
    - name: deepseek                 # 必填，全局唯一
      base-url: https://api.deepseek.com   # 必填，OpenAI 兼容端点
      api-key: ${DEEPSEEK_API_KEY:}        # 占位从环境变量解析；解析后为空→启动点名报错
    - name: kimi
      base-url: https://api.moonshot.cn
      api-key: ${KIMI_API_KEY:}
```

规则：

- 列表为空/键缺失 → 允许（无 provider 实例仍可启动跑单测）；但任一条目字段非法 → 启动失败。
- `name` 重复 → `IllegalStateException` 点名冲突值（FR-001）。
- 骨架期兜底项处置：`spring.ai.model.*: none` 对 openai **保留**（R1）；数据源相关排除项移除并接 SQLite（R5）；dashscope/openai 的 starter 级 `api-key` 占位配置删除（凭证唯一入口改为上面 `oryxos.providers[].api-key`）。

## 2. Profile 层：`.oryxos/profiles/*.yaml`

```yaml
name: default          # 必填（本节唯一必填的顶层字段）
description: ...
provider:              # 必填段
  name: deepseek       # 必须命中全局层同名项，否则加载报错点名（不静默回退）
  model: deepseek-chat # 必填：调用与 llm_calls 的模型名取此值
  temperature: 0.7     # 可选
# 以下字段本节透传不校验（R7）：identity / tools / skills / mcp_servers / channels / bootstrap / settings
```

规则：

- 一个 YAML 文件一个 Profile；`.oryxos/profiles/` 不存在 → 空注册表 + WARN 日志，不报错。
- 任一 Profile 解析/校验失败 → ERROR 日志点名文件与原因，**不阻断其余 Profile 加载**（技术方案 §8.2）。

## 3. 环境变量约定

| 变量 | 用途 |
| --- | --- |
| `DEEPSEEK_API_KEY` | deepseek 接入项凭证（冒烟必需其一） |
| `KIMI_API_KEY` | kimi 接入项凭证（无 lock-in 验证用） |

明文密钥不得出现在任何提交文件（SC-005）。
