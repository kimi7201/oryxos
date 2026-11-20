package com.oryxos.core.service;

import com.oryxos.core.profile.Profile;
import com.oryxos.core.session.Session;

/**
 * Agent 处理的统一入口：接收一条用户消息，跑一轮完整 ReAct 循环，返回最终响应。
 *
 * <p>CLI Channel 与 Web Service 两个对外入口最终都汇聚到这里（技术方案第 2 章），
 * Agent 逻辑只实现一次。
 *
 * TODO(US-2): 由 ReActLoop 提供实现并完成 Spring 装配。
 */
public interface AgentService {

    String process(Profile profile, Session session, String userMessage);
}
