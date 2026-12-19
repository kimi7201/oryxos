package com.oryxos.channel.cli;

import com.oryxos.core.service.AgentService;
import edu.umd.cs.findbugs.annotations.SuppressFBWarnings;

/**
 * CLI Channel（技术方案 8.4）：oryxos chat 命令的实现，读 stdin 写 stdout 交互式对话， 维护当前 Session，每次输入调
 * AgentService.process，支持 /quit 退出。
 *
 * <p>所有 Channel 底层都调同一个 AgentService，Agent 逻辑只实现一次。 TODO(US-2): 实现交互循环。
 */
public class CliChannel {

  @SuppressFBWarnings(value = "URF_UNREAD_FIELD", justification = "US-2 骨架预留依赖，实现交互循环后即被读取")
  private final AgentService agentService;

  public CliChannel(AgentService agentService) {
    this.agentService = agentService;
  }
}
