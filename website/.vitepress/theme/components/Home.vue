<script setup lang="ts">
import { useData, withBase } from 'vitepress'

const { lang } = useData()
const en = lang.value === 'en-US'
const p = en ? '/en' : ''

const t = en
  ? {
      tagline: 'A Java-native Agent OS fully under enterprise control',
      sub: 'Private deployment · Fully auditable · No ecosystem lock-in. Business teams configure Agents — no Agent backend code.',
      cta1: 'Quick Start', cta2: 'What is OryxOS',
      valuesTitle: 'Built for hard-regulated enterprises',
      values: [
        { k: 'Unified', v: 'Many business Agents share one runtime: channels, model routing, memory, tools, audit.' },
        { k: 'Private', v: 'Runs on your K8s / servers. Data never leaves your infrastructure — even with external LLM APIs.' },
        { k: 'Easy to integrate', v: 'A standard Spring Boot app: plugs into existing Java ops, security and audit pipelines as-is.' },
        { k: 'Observable', v: 'Structured logs, health checks, Prometheus-ready; tool & LLM calls recorded from day one.' },
      ],
      capsTitle: 'Five core capabilities',
      caps: [
        { k: 'LLM Providers', v: 'DeepSeek, Qwen, Kimi, OpenAI… switch at runtime, no lock-in.', href: '/docs/capabilities/llm' },
        { k: 'ReAct Loop', v: 'Self-implemented engine (~tens of LOC): think, act on tools, iterate.', href: '/docs/capabilities/react' },
        { k: 'Three-tier Memory', v: 'Cross-chat preferences via MEMORY.md + session history.', href: '/docs/capabilities/memory' },
        { k: 'Tool System', v: 'Built-in tools + 3-tier plugins; zero-code SKILL.md + MCP as flagship.', href: '/docs/capabilities/tool' },
        { k: 'Web Service', v: 'REST API — the only channel to embed AI into existing systems.', href: '/docs/capabilities/web-service' },
      ],
      tryTitle: 'Try it in three commands', tryNote: '(1.0 target experience — core development in progress)',
      pathsTitle: 'Two ways in',
      paths: [
        { k: 'For Engineers', v: 'Understand the positioning, architecture and boundaries before you deploy.', href: '/docs/what', btn: 'Read the guide' },
        { k: 'For AI Agents', v: 'A deployment contract written for coding agents: steps, rules, verification.', href: '/docs/for-agent', btn: 'Hand it to your agent' },
      ],
      archTitle: 'One engine, one storage, one process',
      standards: 'Compatible with open standards: MCP · agentskills.io SKILL.md · Spring AI / Spring AI Alibaba',
    }
  : {
      tagline: '企业能完全掌控的 Java 原生 Agent OS',
      sub: '私有部署 · 完全可审计 · 不锁生态。业务方在底座上配置 Agent，不写 Agent 后端代码。',
      cta1: '快速开始', cta2: '了解是什么',
      valuesTitle: '为严监管企业而设计',
      values: [
        { k: '统一', v: '多个业务 Agent 共享一套运行时：渠道、模型路由、记忆、工具、审计。' },
        { k: '私有', v: '装在企业自己的 K8s / 服务器上，数据不出企业基础设施——即便调用外部 LLM API。' },
        { k: '易接入', v: '就是一个标准 Spring Boot 应用，直接纳入现有运维、安全与审计体系。' },
        { k: '可观测', v: '结构化日志、健康检查、Prometheus 就绪；Tool 与 LLM 调用 day one 落库留痕。' },
      ],
      capsTitle: '五大核心能力',
      caps: [
        { k: '对接 LLM', v: 'DeepSeek、通义、Kimi、OpenAI… 运行时切换，无 lock-in。', href: '/docs/capabilities/llm' },
        { k: 'ReAct 循环', v: '自实现核心引擎（约数十行 Java）：思考、调工具、迭代。', href: '/docs/capabilities/react' },
        { k: '三层记忆', v: 'MEMORY.md + 会话历史，跨对话记住偏好与项目背景。', href: '/docs/capabilities/memory' },
        { k: 'Tool 体系', v: '内置工具 + 三档扩展，主推 SKILL.md + MCP 零代码接入。', href: '/docs/capabilities/tool' },
        { k: 'Web Service', v: 'REST API——把 AI 能力嵌入已有业务系统的唯一通道。', href: '/docs/capabilities/web-service' },
      ],
      tryTitle: '三条命令上手', tryNote: '（1.0 目标体验，核心功能开发中）',
      pathsTitle: '两种打开方式',
      paths: [
        { k: '给工程师', v: '部署前先理解定位、架构与边界。', href: '/docs/what', btn: '阅读指南' },
        { k: '给 AI Agent', v: '写给编码代理的部署契约：步骤、红线、验收。', href: '/docs/for-agent', btn: '直接交给你的 Agent' },
      ],
      archTitle: '一个引擎、一套存储、一个进程',
      standards: '兼容开放标准：MCP · agentskills.io SKILL.md · Spring AI / Spring AI Alibaba',
    }
</script>

<template>
  <div class="ox-home">
    <!-- Hero -->
    <section class="hero">
      <img class="logo" :src="withBase('/logo.svg')" alt="OryxOS" />
      <h1>{{ t.tagline }}</h1>
      <p class="sub">{{ t.sub }}</p>
      <div class="cta">
        <a class="btn primary" :href="p + '/docs/quick-start'">{{ t.cta1 }}</a>
        <a class="btn ghost" :href="p + '/docs/what'">{{ t.cta2 }}</a>
      </div>
    </section>

    <!-- 设计目标 4 卡 -->
    <section>
      <h2>{{ t.valuesTitle }}</h2>
      <div class="grid cols-4">
        <div class="card" v-for="v in t.values" :key="v.k">
          <div class="k">{{ v.k }}</div>
          <p>{{ v.v }}</p>
        </div>
      </div>
    </section>

    <!-- 五大能力 -->
    <section>
      <h2>{{ t.capsTitle }}</h2>
      <div class="grid cols-5">
        <a class="card cap" v-for="c in t.caps" :key="c.k" :href="p + c.href">
          <div class="k">{{ c.k }}</div>
          <p>{{ c.v }}</p>
        </a>
      </div>
    </section>

    <!-- 三条命令 -->
    <section>
      <h2>{{ t.tryTitle }}</h2>
      <p class="note">{{ t.tryNote }}</p>
      <div class="code">
<pre><code># 初始化工作区
java -jar oryxos.jar init

# 配置 default.yaml 中的 Provider 与 API key（环境变量注入）后，开聊
java -jar oryxos.jar chat

# 或通过 REST API 接入业务系统
curl -X POST http://localhost:8080/api/v1/sessions</code></pre>
      </div>
    </section>

    <!-- 双读者入口（参考 mq9 的 for-engineer / for-agent） -->
    <section>
      <h2>{{ t.pathsTitle }}</h2>
      <div class="grid cols-2">
        <div class="card path" v-for="v in t.paths" :key="v.k">
          <div class="k">{{ v.k }}</div>
          <p>{{ v.v }}</p>
          <a class="btn small" :href="p + v.href">{{ v.btn }} →</a>
        </div>
      </div>
    </section>

    <!-- 架构图 -->
    <section>
      <h2>{{ t.archTitle }}</h2>
      <a :href="p + '/docs/what'"><img :src="withBase('/architecture.svg')" alt="OryxOS Architecture" /></a>
    </section>

    <section class="standards">{{ t.standards }}</section>
  </div>
</template>

<style scoped>
.ox-home { max-width: 1152px; margin: 0 auto; padding: 24px 32px 96px; }
.ox-home section { margin-top: 72px; }
.ox-home h2 { font-size: 22px; font-weight: 700; margin-bottom: 24px; color: var(--vp-c-text-1); }

.hero { text-align: center; padding-top: 48px; }
.hero .logo { width: 280px; }
.hero h1 { font-size: 40px; line-height: 1.2; font-weight: 800; letter-spacing: -0.02em; margin: 24px 0 12px; }
.hero .sub { font-size: 17px; color: var(--vp-c-text-2); max-width: 640px; margin: 0 auto 32px; }
.cta { display: flex; gap: 16px; justify-content: center; }

.btn { display: inline-block; padding: 10px 24px; border-radius: 8px; font-weight: 600; font-size: 15px; text-decoration: none; }
.btn.primary { background: var(--vp-c-brand-1); color: #fff; }
.btn.primary:hover { background: var(--vp-c-brand-2); }
.btn.ghost { border: 1px solid var(--vp-c-divider); color: var(--vp-c-text-1); }
.btn.ghost:hover { border-color: var(--vp-c-brand-1); color: var(--vp-c-brand-1); }
.btn.small { margin-top: 12px; padding: 6px 14px; font-size: 13px; border: 1px solid var(--vp-c-divider); color: var(--vp-c-brand-1); }
.btn.small:hover { border-color: var(--vp-c-brand-1); }

.grid { display: grid; gap: 20px; }
.cols-4 { grid-template-columns: repeat(4, 1fr); }
.cols-5 { grid-template-columns: repeat(5, 1fr); }
.cols-2 { grid-template-columns: repeat(2, 1fr); }

.card { border: 1px solid var(--vp-c-divider); border-radius: 12px; padding: 20px; background: var(--vp-c-bg-soft); }
.card .k { font-weight: 700; margin-bottom: 8px; color: var(--vp-c-brand-1); }
.card p { margin: 0; font-size: 14px; line-height: 1.65; color: var(--vp-c-text-2); }
a.card { text-decoration: none; display: block; }
a.card:hover { border-color: var(--vp-c-brand-1); }

.note { font-size: 13px; color: var(--vp-c-text-3); margin: -12px 0 16px; }
.code { border-radius: 12px; background: #0f172a; padding: 20px 24px; overflow-x: auto; }
.code code { font-size: 13.5px; line-height: 1.7; color: #e2e8f0; background: none; }

section > a img { width: 100%; border: 1px solid var(--vp-c-divider); border-radius: 12px; }
.standards { text-align: center; font-size: 13px; color: var(--vp-c-text-3); border-top: 1px solid var(--vp-c-divider); padding-top: 32px; }

@media (max-width: 959px) {
  .cols-4, .cols-5 { grid-template-columns: repeat(2, 1fr); }
  .cols-2 { grid-template-columns: 1fr; }
  .hero h1 { font-size: 30px; }
}
</style>
