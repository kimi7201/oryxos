package com.oryxos.cli;

import com.oryxos.cli.commands.InitCommand;
import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;
import picocli.CommandLine;
import picocli.CommandLine.Command;

/**
 * Picocli 命令行入口（技术方案 8.6），注册 12 个子命令： init / status / chat / serve / gateway / profile
 * list|create|show|delete / provider list / tool list / session list。
 *
 * <p>不需要 Spring 上下文的命令（init、profile list）直接走文件操作启动快； 需要 LLM 调用的命令（chat、serve、gateway）启动 Spring 上下文。
 *
 * <p>TODO(US-2): chat/init 最小可用；TODO(US-5): 12 个命令补全；Spring 装配由 oryxos-boot 桥接。
 */
@Command(
    name = "oryxos",
    mixinStandardHelpOptions = true,
    version = "oryxos 0.1.0-SNAPSHOT",
    description = "OryxOS - 企业能完全掌控的 Java 原生 Agent OS",
    subcommands = {InitCommand.class})
public class OryxOsCli {

  public static void main(String[] args) {
    System.exit(run(args));
  }

  @SuppressFBWarnings(
      value = "ISC_INSTANTIATE_STATIC_CLASS",
      justification = "picocli 要求 @Command 根命令以实例承载子命令注册，非误用静态工具类")
  public static int run(String[] args) {
    return new CommandLine(new OryxOsCli()).execute(args);
  }
}
