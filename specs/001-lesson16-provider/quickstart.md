# Quickstart: Provider（第 16 节）

接口契约见 [contracts/](./contracts/)，字段与校验规则见 [data-model.md](./data-model.md)。

## 前置

- JDK 21（本机 `D:/Programs/jdk`，`JAVA_HOME` 指过去）；Maven `D:/Programs/dev-tools/apache-maven-3.9.16`
- 冒烟验证需要真实凭证：`DEEPSEEK_API_KEY`（必需其一）、`KIMI_API_KEY`（无 lock-in 验证需要）
- 工作区样例：`.oryxos/profiles/default.yaml`（按 [config-schema.md](./contracts/config-schema.md) §2 建立）

## 自动化验证（CI 等价，不碰网络）

```bash
export JAVA_HOME="D:/Programs/jdk"
D:/Programs/dev-tools/apache-maven-3.9.16/bin/mvn.cmd -B clean verify
```

**预期**：BUILD SUCCESS；harness 四类测试全绿——`ProfileLoaderTest`、`ProviderServiceTest`（含三条关键回归：按名路由不串台 / 失败先落 success=false 再上抛 / 带 schema 请求关自动执行）、`ToolSchemaAdapterTest`、`LlmCallRepositoryTest`；`ProviderSmokeIT` 被 surefire 排除不执行（R6）；Spotless/P3C/SpotBugs/FindSecBugs/PMD 检查通过。

## 集成冒烟（本地手动，碰真实网络）

```bash
export DEEPSEEK_API_KEY=<真实key>
D:/Programs/dev-tools/apache-maven-3.9.16/bin/mvn.cmd -B test -pl oryxos-provider \
  -Dtest=ProviderSmokeIT -Dsurefire.excludedGroups= -DfailIfNoTests=true
```

**预期**：真实模型返回非空答复；`.oryxos/oryxos.db` 的 `llm_calls` 新增一行，provider/model/token 三元组/latency/status=success 均有值。缺 key 时该 IT 自动跳过（不失败）。

## 人工验收四步（课件"五、做完怎么验"）

1. **测试跑绿** → 上节命令即证据。
2. **真调一次** → 冒烟命令 + `llm_calls` 查行（可用 `sqlite3 .oryxos/oryxos.db "select provider,model,total_tokens,status from llm_calls order by started_at desc limit 5"`）。
3. **换模型无 lock-in** → 只改 `default.yaml` 的 `provider.name: deepseek → kimi`（零代码改动），两边各跑通一次，llm_calls 两行分别记各自 provider。
4. **故意搞坏** → 把 key 设错再跑冒烟：错误直接上抛（无自动切备）、llm_calls 留一条 status=error 带原因。

终局验收（跨节）：第 17 节完成后跑 Demo 一"查一下北京天气并告诉我穿什么"，核对本节三条证据链——每轮思考经 ProviderService、工具只被 ToolExecutor 执行一次、每轮调用有 llm_calls 行。

## 失败排障入口

| 症状 | 先看 |
| --- | --- |
| 启动报 "Provider xxx 的 API key 未配置" | 环境变量名拼写 / `config-schema.md` §1 |
| 冒烟 401/403 | key 失效或 base-url 与厂商不符 |
| llm_calls 无行 | 调用是否根本没发出（解析失败不记，见 data-model §3）|
