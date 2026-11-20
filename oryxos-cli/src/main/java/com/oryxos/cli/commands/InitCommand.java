package com.oryxos.cli.commands;

import picocli.CommandLine.Command;

import java.util.concurrent.Callable;

/**
 * oryxos init（技术方案 8.1 / 需求文档 5.1）：创建 .oryxos/ 工作目录——
 * profiles/、memory/MEMORY.md、skills/、mcp_servers.yaml、sessions/、logs/、
 * AGENTS.md/SOUL.md/USER.md、oryxos.db，并生成默认 Profile。
 *
 * TODO(US-2): 目录创建与默认模板写入。
 */
@Command(name = "init", description = "初始化 OryxOS 工作区 .oryxos/")
public class InitCommand implements Callable<Integer> {

    @Override
    public Integer call() {
        System.out.println("oryxos init - TODO(US-2): 工作区初始化尚未实现");
        return 0;
    }
}
