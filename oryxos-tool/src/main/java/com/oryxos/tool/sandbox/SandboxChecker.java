package com.oryxos.tool.sandbox;

/**
 * Sandbox 白名单校验（技术方案 6.7，决策六）。
 *
 * <p>核心阶段用 Path/Pattern 白名单在应用层校验，配置在 application.yaml
 * （file.allowed_paths / shell.allowed_commands / http.allowed_domains）。
 * 不使用 Java SecurityManager（JDK 21 已不可用）。
 * 完整 bwrap/Docker 隔离放扩展阶段。
 *
 * TODO(US-2): checkHttpUrl 简化版（Demo 一只需要 URL 白名单）；
 * TODO(US-4): 完整版三个方法 + 配置加载。
 */
public class SandboxChecker {

    /** 路径标准化后比对白名单。 */
    public void checkFilePath(String path) throws SandboxViolationException {
        throw new UnsupportedOperationException("TODO(US-4)");
    }

    /** 拆出命令首个 token 比对白名单。 */
    public void checkShellCommand(String command) throws SandboxViolationException {
        throw new UnsupportedOperationException("TODO(US-4)");
    }

    /** 解析 host 后做通配符匹配。 */
    public void checkHttpUrl(String url) throws SandboxViolationException {
        throw new UnsupportedOperationException("TODO(US-2)");
    }
}
