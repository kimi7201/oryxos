package com.oryxos.storage.repository;

import com.oryxos.storage.entity.LlmCall;
import org.springframework.data.jpa.repository.JpaRepository;

/** llm_calls 数据访问（第16节）。核心阶段只保证写入与数据源就绪， 查询/统计接口归扩展阶段（技术方案 9.2 调整说明、spec FR-009）。 */
public interface LlmCallRepository extends JpaRepository<LlmCall, String> {}
