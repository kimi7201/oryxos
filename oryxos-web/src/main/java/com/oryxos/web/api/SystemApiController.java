package com.oryxos.web.api;

import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;
import java.util.Map;

/**
 * 系统状态端点（技术方案 7.2，核心 10 端点中的 2 个）。
 *
 * <p>TODO(US-5): /info 补充真实 Provider/模型清单与运行指标；
 * 其余 Session/Agent/Profile/Memory/Tool 五个 ApiController 随 US-5 实现。
 */
@RestController
@RequestMapping("/api/v1")
public class SystemApiController {

    @GetMapping("/health")
    public Map<String, Object> health() {
        return Map.of("status", "UP");
    }

    @GetMapping("/info")
    public Map<String, Object> info() {
        return Map.of(
                "name", "oryxos",
                "version", "0.1.0-SNAPSHOT",
                "providers", List.of()); // TODO(US-5): 接 ProviderService
    }
}
