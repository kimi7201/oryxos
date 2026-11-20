import { defineConfig } from 'vitepress'

// 结构参考 robustmq/mq9：自定义 Home 组件做产品化首页 + zh 主站 / en 双语镜像
// 注意：刻意不引用 Google Fonts 等境外 CDN 资源（国内可达性差）
export default defineConfig({
  lang: 'zh-CN',
  title: 'OryxOS',
  titleTemplate: ':title — OryxOS',
  description:
    'OryxOS 是企业能完全掌控的 Java 原生 Agent OS：私有部署、完全可审计、不锁生态。多 Agent 共享渠道接入、模型路由、记忆、工具与审计底座。',
  // GitHub Pages 项目页子路径 = 仓库名（全小写），必须逐字符一致
  base: '/oryxos/',
  cleanUrls: true,
  appearance: 'force-light',

  head: [
    // head 资源不会自动加 base 前缀，需手写完整路径（base 改动时同步这里）
    ['link', { rel: 'icon', type: 'image/svg+xml', href: '/oryxos/favicon.svg' }],
    ['meta', { name: 'author', content: 'OryxOS' }],
    ['meta', { name: 'keywords', content: 'OryxOS, Agent OS, Java, Spring Boot, Spring AI Alibaba, AI Agent, 私有部署, 可审计, MCP, SKILL.md, 多 Agent 底座' }],
    ['meta', { name: 'robots', content: 'index, follow' }],
    ['meta', { property: 'og:type', content: 'website' }],
    ['meta', { property: 'og:site_name', content: 'OryxOS' }],
    ['meta', { property: 'og:title', content: 'OryxOS — 企业能完全掌控的 Java 原生 Agent OS' }],
    ['meta', { property: 'og:description', content: '私有部署、完全可审计、不锁生态的多 Agent 统一底座。' }],
    ['meta', { name: 'twitter:card', content: 'summary_large_image' }],
    ['meta', { name: 'twitter:title', content: 'OryxOS — Java 原生 Agent OS' }],
    ['meta', { name: 'twitter:description', content: '私有部署、完全可审计、不锁生态的多 Agent 统一底座。' }],
  ],

  locales: {
    root: {
      label: '简体中文',
      lang: 'zh-CN',
      themeConfig: {
        nav: [
          { text: '首页', link: '/' },
          { text: '指南', link: '/docs/what' },
          { text: '快速开始', link: '/docs/quick-start' },
          { text: '写给 AI Agent', link: '/docs/for-agent' },
          { text: 'GitHub', link: 'https://github.com/kimi7201/oryxos' },
        ],
        sidebar: {
          '/docs/': [
            {
              text: '开始',
              items: [
                { text: 'OryxOS 是什么', link: '/docs/what' },
                { text: '快速开始', link: '/docs/quick-start' },
                { text: '写给 AI Agent 的部署指南', link: '/docs/for-agent' },
              ],
            },
            {
              text: '五大核心能力',
              items: [
                { text: '一 · 对接 LLM', link: '/docs/capabilities/llm' },
                { text: '二 · ReAct 循环', link: '/docs/capabilities/react' },
                { text: '三 · Memory 三层记忆', link: '/docs/capabilities/memory' },
                { text: '四 · Tool 体系', link: '/docs/capabilities/tool' },
                { text: '五 · Web Service', link: '/docs/capabilities/web-service' },
              ],
            },
          ],
        },
        socialLinks: [{ icon: 'github', link: 'https://github.com/kimi7201/oryxos' }],
        footer: {
          message: '统一 · 私有 · 易接入 · 可观测',
          copyright: 'OryxOS 开源项目',
        },
      },
    },
    // 注意：locale key 必须用裸名 'en'（VitePress 1.6.4 会把 key 拼成 `/${key}/` 当正则匹配，
    // 写成 '/en/' 会变成 '//en//' 导致 locale 永不生效）
    en: {
      label: 'English',
      lang: 'en-US',
      title: 'OryxOS',
      description:
        'OryxOS is a Java-native Agent OS fully under enterprise control: private deployment, fully auditable, no ecosystem lock-in.',
      themeConfig: {
        nav: [
          { text: 'Home', link: '/en/' },
          { text: 'Guide', link: '/en/docs/what' },
          { text: 'Quick Start', link: '/en/docs/quick-start' },
          { text: 'For AI Agents', link: '/en/docs/for-agent' },
          { text: 'GitHub', link: 'https://github.com/kimi7201/oryxos' },
        ],
        sidebar: {
          '/en/docs/': [
            {
              text: 'Getting Started',
              items: [
                { text: 'What is OryxOS', link: '/en/docs/what' },
                { text: 'Quick Start', link: '/en/docs/quick-start' },
                { text: 'Deployment Guide for AI Agents', link: '/en/docs/for-agent' },
              ],
            },
            {
              text: 'Five Core Capabilities',
              items: [
                { text: '1 · LLM Providers', link: '/en/docs/capabilities/llm' },
                { text: '2 · ReAct Loop', link: '/en/docs/capabilities/react' },
                { text: '3 · Three-tier Memory', link: '/en/docs/capabilities/memory' },
                { text: '4 · Tool System', link: '/en/docs/capabilities/tool' },
                { text: '5 · Web Service', link: '/en/docs/capabilities/web-service' },
              ],
            },
          ],
        },
        socialLinks: [{ icon: 'github', link: 'https://github.com/kimi7201/oryxos' }],
        footer: {
          message: 'Unified · Private · Easy to Integrate · Observable',
          copyright: 'OryxOS Open Source Project',
        },
      },
    },
  },
})
