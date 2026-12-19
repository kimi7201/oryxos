# 第 1 节：Agent Provider 原理解析、实现与代码讲解

> OryxOS 的第一块核心能力是 Provider，也就是对接大模型（LLM）的那一层。这节讲四件事：Provider 是什么、动手前该想清楚什么、代码怎么写、做完怎么验。
>
> 技术栈是 JDK 21 + Spring Boot 3.x + Spring AI Alibaba（版本矩阵锁死：Spring Boot 3.5.10 + Spring AI 1.1.2 + Spring AI Alibaba 1.1.2.3）。下面的代码是示意，`ChatModel` 的确切 API 以你用的 Spring AI 版本为准。对应 user story 是 US-1，拆解依据见《AI编程指南》4.1，设计依据见《技术方案》第 3 章。

---

## 一、Provider 是什么，干嘛用的

一句话：**Provider 就是 Agent 和大模型之间的一个前台**。

上层要跟大模型说话，但它不想操心"这次到底是调 DeepSeek 还是 Kimi、每家的接口格式还不一样"。于是这些事全交给 Provider：上层把要说的话递进去，Provider 负责挑对模型、用对方听得懂的格式发出去、再把回话拿回来。

放到 Agent 的整体里看会更清楚。我们说 **Agent = LLM + Tools + Memory + Loop + Environment**，其中 **LLM 是那个做决策的大脑**。Provider 就是把这个大脑接进系统的工程封装——ReAct 循环每转一圈，都要通过 Provider 调一次大模型。

具体怎么工作：上层传两样东西进来，一个 **Profile**（一份配置，写了这次用哪个 provider、哪个 model），一段 **Prompt**（要发给模型的内容）。Provider 按 Profile 挑出对应的模型，调用，把结果原样返回。好处是：以后想换模型，只改配置，ReAct 那边一行都不用动——这就是需求文档说的"**运行时切换无 lock-in**"。

```mermaid
flowchart TD
    A["上层 · ReAct 循环<br/>传入 Profile + Prompt"] --> B["ProviderService（前台 / 统一抽象层）<br/>按 Profile 选对应模型 · 屏蔽各家差异"]
    B --> C1["ChatModel · DeepSeek"]
    B --> C2["ChatModel · Kimi"]
    B --> C3["ChatModel · Qwen"]
    C1 --> D["各家 LLM API（OpenAI / Anthropic / Gemini 协议）"]
    C2 --> D
    C3 --> D
```

图里 `ChatModel` 是 Spring AI 里代表"一个具体大模型"的对象，一个 provider 对应一个。Provider 干的事，就是按 Profile 里的名字从表里取出对应的 ChatModel，发起调用。

这里还有一个容易搞混的点：**工具（Tool）这件事，Provider 只做翻译，不做执行**。

大模型能"调用工具"（业界叫 Function Calling），意思是：我们在发请求时，顺带告诉模型"你手上有哪些工具能用、每个工具要传什么参数"——这份工具说明叫 **schema**。模型看完可能回一句："我想调 `http_get`，参数是这些。" 注意，**模型只是说它想调，并不会真去调**。Provider 拿到这个请求后，原样交回给上层的循环，真正去执行 `http_get` 的是后面的 ToolExecutor。Provider 全程只负责把工具翻译成模型看得懂的格式，不碰执行。

---

## 二、动手前先想清楚几件事

写这种适配层，别急着敲代码。先把下面几件事定下来，代码基本就顺着出来了。

**第一，把职责划窄。** Provider 要做的事其实很少：挑对模型、发起一次调用、把结果拿回来。就这些。循环怎么转、工具怎么执行、上下文怎么拼，都不归它管。这个边界不划清楚，Provider 会越写越胖，最后和 ReActLoop 缠在一起分不开。

| Provider 负责 | Provider 不管 |
| --- | --- |
| 挑对哪家模型 | 循环怎么转 → ReActLoop |
| 组装并发起一次 LLM 调用 | 工具怎么执行 → ToolExecutor |
| 把工具翻译成各家能懂的格式 | 上下文怎么拼 → PromptBuilder |
| 记这次调用的用量 / 审计 | 记忆怎么存 → MemoryService |

**第二，哪些不自己造。** 各家大模型的协议不一样，OpenAI、Anthropic、Gemini 的工具格式各写各的。这些转换 Spring AI Alibaba 已经做好了，我们直接用，不重复造。我们要写的只是薄薄一层 ProviderService，套在它上面。

**第三，三个坑——这几个直接决定了架构长什么样。**

坑一：**多个 provider 时，怎么区分谁是谁**。你同时配了 DeepSeek 和 Kimi，它们在 Spring 容器里都是 `ChatModel` 类型，光靠"把容器里所有 ChatModel 扫出来"根本分不清哪个是哪个（类型一样，名字也未必对得上）。所以从一开始就得自己维护一张表：**provider 的名字 → 对应的 ChatModel，一一显式对应**。这是 constitution 原则四里的硬性条款，AI 代理写这类代码时最容易偷懒成类型扫描，要点名防住。

坑二：**Spring AI 会"自作主张"帮你执行工具**。Spring AI 自带一套自动执行工具的机制——模型说想调 `http_get`，它会自己跑个小循环，直接把工具执行了，再把结果喂回模型。听起来省事，但我们自己写了 ReActLoop 和 ToolExecutor 来管这件事。两套一起跑，**工具会被调两次**，而且执行绕过了我们的沙箱检查，出了事都不知道谁干的。所以**必须把 Spring AI 的自动执行关掉**，只留它的协议转换和 schema 生成，执行权攥在自己手里。

坑三：**教程里的 provider 名字只是示意，那家模型接不接得进来得先验证**。上面举例的 deepseek、kimi、qwen 都只是"provider 名字"的示意，不代表随手配一下就能用。Spring AI 生态里每家模型背后都是一个独立的 starter 依赖，这些依赖在你项目锁定的 BOM 版本里存不存在、版本号对不对，动手前先跑一遍 `mvn dependency:tree` 确认。本仓库已经踩过一个现成的坑（CLAUDE.md 有记录）：`spring-ai-alibaba-starter` 这个旧构件名只有 milestone 版、没有 1.0.0.2，GA 构件名是 `spring-ai-alibaba-starter-dashscope`（1.1.2.x 线）——写 pom 前不核实，构建直接挂。

这三个坑想清楚，Provider 长什么样就定了：**一个薄薄的抽象层，只管一次调用，靠一张显式表挑模型，关掉自动执行，接哪家先验证过依赖能用。**

---

## 三、代码怎么写

核心就一个类 `ProviderService`，外加两个配角：一个把工具转成 Spring AI 格式的适配器，一个写审计记录的。对外只露一个方法：`chat(sessionId, Profile, Prompt)`。

一次调用从头到尾是这样走的：

```mermaid
sequenceDiagram
    participant RL as ReActLoop
    participant PS as ProviderService
    participant CM as ChatModel
    RL->>PS: chat(...)
    PS->>PS: ① 从映射表取出 profile.provider 对应的 ChatModel
    PS->>PS: ② 组装消息 + 工具 schema（关掉自动执行）
    PS->>CM: 发起调用
    CM-->>PS: Response（可能带 tool 调用请求）
    PS->>PS: ③ 写 llm_calls（provider / model / token，成功失败都写）
    PS-->>RL: 返回 Response
```

对着这个流程，先补一个前置，再分四步写。

**第零步（前置）：Profile 的解析加载，这节一并交付。** Provider 是整个系统里第一个消费 Profile 的模块（要从里面读 provider 名、model、温度），所以"Profile 从 YAML 变成 Java 对象"这件事归这节负责，包含三样：

- **Profile**：一个承载全部字段的记录类——`name`、`description`、`identity`、`provider`（name/model/temperature）、`tools`、`skills`、`mcp_servers`、`channels`、`bootstrap`、`settings`。后面每节用到哪个字段就取哪个字段，类本身这节就建全。
- **ProfileLoader**：启动时扫 `.oryxos/profiles/` 下所有 YAML，用 SnakeYAML 解析成 Profile，逐个做合法性校验。本节先校验"provider 名能在全局层列表找到"这一条，后面各节的字段各自补自己的校验规则。坏的 Profile 记错误日志、不阻断启动。
- **ProfileRegistry**：解析好的 Profile 放进内存索引（`Map<String, Profile>`），按 name 查找。

**第一步：配置分两层，别搞混。** Provider 相关的配置其实分两层，职责不一样：

- **全局层**（`application.yaml`）：声明这个实例上到底接了哪些 provider、每家的凭证从哪个环境变量读。解决的是"**连不连得上**"的问题。
- **Profile 层**（每个 Agent 自己的 YAML）：声明这个 Agent 具体用哪个 provider、哪个 model、什么温度。解决的是"**这个 Agent 怎么用**"的问题。

```yaml
# application.yaml —— 全局层：声明有哪些 provider、凭证从哪来
oryxos:
  providers:
    - name: deepseek
      base-url: https://api.deepseek.com
      api-key: ${DEEPSEEK_API_KEY}
    - name: kimi
      base-url: https://api.moonshot.cn
      api-key: ${KIMI_API_KEY}
```

```yaml
# .oryxos/profiles/default.yaml —— Profile 层：这个 Agent 具体怎么用
provider:
  name: deepseek          # 必须能在全局层的 providers 列表里找到同名项
  model: deepseek-chat    # 用哪个模型，Profile 自己定
  temperature: 0.7
```

两层各管一段：全局层只管"连接"（provider 存不存在、key 有没有），Profile 层管"调用参数"。Profile 引用的 `provider.name` 如果在全局层找不到同名项，**必须直接报错**，不能悄悄用错或者留空跑过去。`${DEEPSEEK_API_KEY}` 表示运行时从环境变量取，代码和配置文件里都不会出现真实 key。

顺带一件实事：骨架期 `application.yaml` 里为"无密钥也能启动"做的兜底（`spring.ai.model.*: none`、占位 api-key），从这节开始要逐项移除——兜底不是架构，接 Provider 就是来拆它的。

**第二步：建映射表。** 启动时，按 `application.yaml` 里 `providers` 列表逐条创建对应的 ChatModel，把 name 和 ChatModel 存进一个 `Map<String, ChatModel>`。这就是前面说的坑一的解法——**显式建表，不靠类型扫描**。用 Spring 的 `@Qualifier` 也行、自己手动 put 进 Map 也行，原则就一条：**谁对谁必须写死、看得见。**

```java
@Service
public class ProviderService {

  /** provider name → ChatModel 的显式映射表（坑一的解法：不扫容器、按名字寻址） */
  private final Map<String, ChatModel> providerMap;
  private final ToolSchemaAdapter adapter;
  private final LlmCallAudit audit;

  public ProviderService(OryxosProviderProperties props,
                         ToolSchemaAdapter adapter, LlmCallAudit audit) {
    this.adapter = adapter;
    this.audit = audit;
    Map<String, ChatModel> map = new HashMap<>();
    for (ProviderDef def : props.getProviders()) {
      // api-key 已由 Spring 从环境变量解析；缺失就快速失败，错误信息点名是哪个 provider
      if (def.getApiKey() == null || def.getApiKey().isBlank()) {
        throw new IllegalStateException("Provider " + def.getName() + " 的 API key 未配置");
      }
      map.put(def.getName(), OpenAiChatModel.builder()
          .openAiApi(OpenAiApi.builder()
              .baseUrl(def.getBaseUrl())
              .apiKey(def.getApiKey())
              .build())
          .build());
    }
    this.providerMap = Map.copyOf(map);
  }
  // ... chat 方法见第三步
}
```

每家都走 OpenAI 兼容协议（DeepSeek、Kimi 都支持，这是业界事实标准），所以构建代码长得一样——将来接 Anthropic 这类不同协议的，换对应 ChatModel 实现往表里放即可，映射结构不动。

**第三步：写 chat 方法。这是整个 Provider 的核心**，骨架长这样：

```java
public ChatResponse chat(String sessionId, Profile profile, Prompt prompt) {
  ChatModel model = providerMap.get(profile.getProvider().getName());   // 按名字取模型

  if (model == null) {
    throw new ProviderNotFoundException(profile.getProvider().getName());
  }

  var tools = adapter.toSpringAiTools(prompt.getAvailableTools());   // 只翻译，不执行
  long startedAt = System.currentTimeMillis();
  try {
    ChatResponse resp = model.call(
        request(prompt, tools, /* autoExecuteTools */ false));       // 关掉自动执行
    audit.record(sessionId, profile.getProvider().getName(), profile.getProvider().getModel(),
        resp.usage(), true, null, System.currentTimeMillis() - startedAt);
    return resp;
  } catch (RuntimeException e) {
    audit.record(sessionId, profile.getProvider().getName(), profile.getProvider().getModel(),
        null, false, e.getMessage(), System.currentTimeMillis() - startedAt);
    throw e;   // 调用失败也留痕，再把错误抛给上层处理
  }
}
```

一行行看它在干嘛：

- `chat(String sessionId, ...)`——多传一个 sessionId，是因为审计记录要落到 llm_calls 表，那张表按 session 关联，方法签名不带这个参数，审计那一步就没法写。
- `providerMap.get(profile.getProvider().getName())`——拿着 Profile 里写的 provider 名字，去表里取对应的模型。取不到就直接抛异常，别让它悄悄用了个错的。
- `adapter.toSpringAiTools(...)`——把这次能用的工具翻译成 Spring AI 的格式（只生成 schema，也就是工具说明，**不执行**）。
- `model.call(request(..., false))`——发起真正的调用。最后那个 `false` 就是关掉自动执行，对应坑二。
- `audit.record(..., true, null, ...)`——调用成功，把用了哪个 provider、哪个 model、花了多少 token、耗时多久记一笔，success 记 true。
- `catch (RuntimeException e) { audit.record(..., false, ...); throw e; }`——调用失败（超时、限流、模型报错）**同样要记一笔**，success 记 false，把错误信息存进 error_message，再把异常继续往上抛。**这一步很容易漏**：只记成功不记失败，一次真实事故在系统里就完全没留下痕迹。
- 最后返回 ChatResponse。响应里可能带着模型"想调某个工具"的请求，但**执行不在这儿**——原样交回上层。

> `model.call` 和关闭自动执行的确切写法跟 Spring AI 版本有关（本仓库锁 1.1.2，OpenAI 协议侧对应 `internalToolExecutionEnabled(false)` 这类开关），动手前先核一下你用的版本怎么写。

**第四步：工具适配和审计。** 适配器负责把我们自己的 `OryxTool.getInputSchema()` 转成 Spring AI 的工具描述——注意，**还是只翻译、不执行**。

审计要记两种情况：调用成功，把 provider、model、token 用量写进 `llm_calls`；调用失败（超时、限流、模型报错），也要写一条，`success` 记 false、`error_message` 记原因。所以 **`llm_calls` 表本身得有 `success`/`error_message` 这两列**——不然模型调用失败时，这次事故在数据库里完全没有痕迹，跟工具那边的 `tool_invocations` 表比就不对称，"可审计"这个卖点就打了折扣。这张表的 JPA 实体、Repository 和建表脚本也归这节交付；注意 **SQLite 的 ALTER TABLE 很弱**，建表用手工维护的脚本，别指望 `hibernate.ddl-auto=update` 做迁移。

**有几样先别做。** fallback（一家挂了换另一家）、hedge racing（同时发几家抢最快的）、熔断，这些都放到扩展阶段；现在故障就直接把错误抛给上层。成本看板也放后面，眼下只落 llm_calls 这张表，够审计用就够了。**核心阶段的目标是"能稳定调通一次"，别一上来就求全。**

**本节交付物**（Spec-Kit 拆解锚点）：

- 代码：`Profile`、`ProfileLoader`、`ProfileRegistry`、`ProviderService`（含 `chat(sessionId, Profile, Prompt)`）、工具格式适配器、`LlmCall` 实体 + `LlmCallRepository`
- 测试：`ProfileLoaderTest`、`ProviderServiceTest`、`ToolSchemaAdapterTest`、`LlmCallRepositoryTest`、`ProviderSmokeIT`（见第四部分的验收 harness）
- 配置：`application.yaml` 的 `oryxos.providers` 全局层；Profile YAML 的 provider 段
- 表：`llm_calls`（含 success/error_message 列，手工建表脚本）

---

## 四、验收 harness：把验收标准变成可执行的测试

前面讲过：**SDD 给目标，Harness 给边界**。这一节的 Harness 就是一套测试——AI 写的实现对不对，不靠人盯着代码看，靠这套测试跑绿。所以测试清单要在**实现之前（或同时）定下来**，`/speckit-implement` 产出的代码必须让它们全绿，这就是"验收"的工程化形态。

先定分层：什么用单测，什么用集成冒烟。**判断标准就一条——要不要碰真实网络**：

- **单测**（默认全跑）：路由、校验、审计、翻译，全部把 ChatModel mock 掉，不花一分钱、不依赖网络，秒级跑完。**这是 harness 的主体**。
- **集成冒烟**（打 `@Tag("integration")`，本地手动跑）：真调一次模型，验证"key 对、依赖对、真的通"。CI 里默认跳过——不能让外部 API 的可用性变成自己流水线的可用性。

四个单测类，逐条对应验收标准：

| 测试类 | 覆盖的验收点 |
| --- | --- |
| `ProfileLoaderTest` | 合法 YAML 全字段解析；引用不存在的 provider 报错清晰；坏文件不阻断其余加载；`${ENV:}` 占位从环境变量解析 |
| `ProviderServiceTest` | 双 provider 按名路由不串台；未知名抛异常；成功/失败都落审计；自动执行关闭 |
| `ToolSchemaAdapterTest` | OryxTool 的 schema 翻译成 Spring AI 格式后字段一一对齐；只翻译、产物里不含任何执行逻辑 |
| `LlmCallRepositoryTest` | 手工建表脚本建出的 `llm_calls` 能存能读，success/error_message 两列真实存在 |

最值钱的三个测试方法，写出来看。都在 `ProviderServiceTest` 里，mock 两个 ChatModel 就能测：

```java
@Test
void 按名路由_两个provider不串台() {
  var deepseek = mock(ChatModel.class);
  var kimi = mock(ChatModel.class);
  var service = new ProviderService(Map.of("deepseek", deepseek, "kimi", kimi), adapter, audit);

  service.chat("s-1", profileUsing("kimi"), prompt);

  verify(kimi, times(1)).call(any());        // 调的是 kimi
  verify(deepseek, never()).call(any());     // deepseek 一次都没被碰——"不串台"的直接证据
}

@Test
void 调用失败_审计必须留下success为false的记录() {
  when(chatModel.call(any())).thenThrow(new RuntimeException("connect timeout"));

  assertThrows(RuntimeException.class,
      () -> service.chat("s-1", profileUsing("deepseek"), prompt));   // 异常继续上抛

  verify(audit).record(eq("s-1"), eq("deepseek"), any(), isNull(),
      eq(false), contains("timeout"), anyLong());    // 但审计先落了：success=false + 原因
}

@Test
void 带工具schema调用_请求里关闭了自动执行() {
  service.chat("s-1", profileUsing("deepseek"), promptWithTools(httpGetTool));

  var captured = ArgumentCaptor.forClass(Prompt.class);
  verify(chatModel).call(captured.capture());
  // 断言捕获到的请求 options 里自动执行是关的——坑二的守门测试，这条红了就说明 tool 会被调两次
}
```

最后还有 `/speckit.analyze`：US-1 实施完跑一遍，检查 spec、plan、tasks 和代码有没有漂移（比如 task 里承诺了显式映射、代码却偷偷扫了容器），这是每个 user story 之后的硬性环节。

---

## 五、做完怎么验

Provider 单独没有用户可见的 demo——所以按"**测试跑绿 → 真调一次 → 换家再调一次 → 故意搞坏一次**"四步走，全过才算这节收口：

1. **CI 全绿**：四个单测类 + `/speckit.analyze` + 构建打包门禁（`mvn -B clean package`），先证明逻辑对。
2. **本地冒烟**：`export DEEPSEEK_API_KEY=...`，跑 `ProviderSmokeIT`，真调一次模型拿到回复；然后去 `llm_calls` 表里看——多了一行，provider、model、prompt/completion/total token 三样都有值。harness 验的是"设计对"，这一步验的是"协议真的通"，互相替不了。
3. **换模型验证无 lock-in**：同时配好 deepseek 和 kimi，只把 Profile YAML 里 `provider.name` 改一行（Java 代码零改动），两边各跑通一次，`llm_calls` 里两行分别记着各自的 provider。**这一步过了，"运行时切换无 lock-in"才算从口号变成了事实。**
4. **故障留痕**：故意把 key 设错再调一次，确认两件事：错误直接抛给上层（没有自动切备——核心阶段就该如此，做出 fallback 反而越界要删）；`llm_calls` 里留下一条 `success=false`、带错误原因的记录。

终局验收在下一节：US-2 完成后跑 **Demo 一——"查一下北京天气并告诉我穿什么"**。那个 demo 里跟这节相关的三条证据链：ReAct 多轮思考每轮都经过 ProviderService；天气工具只被 ToolExecutor 执行了一次（自动执行确实关掉了）；每轮 LLM 调用在 `llm_calls` 里都有对应行。三条都成立，US-1 才算真正落地——git commit 保持可回退，进第 2 节 ReAct 循环。
