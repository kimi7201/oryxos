package com.oryxos.memory;

import java.util.List;

/**
 * 长期记忆核心读写（技术方案 5.1），底层操作 .oryxos/memory/MEMORY.md。
 *
 * <p>接口预留向量检索升级空间：recallByKeyword 设计成可升级为 recall（带 mode 参数，
 * 支持 keyword + semantic），切换底层实现不影响上层 Tool。扩展阶段三选一
 * （LanceDB Java GA / pgvector / JVector，技术方案 9.1）。
 *
 * TODO(US-3): 实现四个方法；截断阈值默认 4000 字。
 */
public class LongTermMemory {

    /** 追加内容，自动加日期 header。 */
    public void append(String content) {
        throw new UnsupportedOperationException("TODO(US-3)");
    }

    /** 加载整个文件，超阈值截断。 */
    public String load() {
        throw new UnsupportedOperationException("TODO(US-3)");
    }

    /** 按关键词检索，返回匹配行。 */
    public List<String> recallByKeyword(String query) {
        throw new UnsupportedOperationException("TODO(US-3)");
    }

    /** 超过 4000 字保留最近内容。 */
    public void truncateIfNeeded() {
        throw new UnsupportedOperationException("TODO(US-3)");
    }
}
