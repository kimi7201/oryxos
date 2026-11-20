package com.oryxos.core.context;

/**
 * 上下文加载（技术方案 8.3）：Bootstrap 文件与 SKILL.md 的统一加载器。
 *
 * <p>两者本质相同——都是注入 system prompt 的 markdown 上下文，只是来源不同。
 * 按 Profile 的 bootstrap / skills 字段从 .oryxos/ 读取 AGENTS.md、SOUL.md、
 * USER.md 与 skills/ 下引用的 SKILL.md，拼接后提供给 PromptBuilder。
 *
 * <p>注意（constitution 原则五相关）：SKILL.md 不是 Tool，它的加载归本类，
 * 不在 oryxos-tool 模块。每次组装 prompt 时重新加载不做缓存，用户修改立即生效。
 *
 * TODO(US-4): SKILL.md 加载；TODO(US-5): Bootstrap 加载补全并与 PromptBuilder 集成。
 */
public class ContextLoader {
}
