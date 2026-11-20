package com.oryxos.tool.sandbox;

/**
 * 白名单校验失败时抛出，Tool 执行终止（技术方案 6.7）。
 */
public class SandboxViolationException extends Exception {

    public SandboxViolationException(String message) {
        super(message);
    }
}
