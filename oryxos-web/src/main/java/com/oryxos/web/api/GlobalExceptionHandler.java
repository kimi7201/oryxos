package com.oryxos.web.api;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

import java.time.Instant;
import java.util.Map;

/**
 * 统一异常处理（技术方案 7.1）：把异常转成标准 JSON 错误响应（errorCode、message、timestamp）。
 *
 * <p>错误码规范（技术方案 7.4）：400 参数错误、404 资源不存在、500 内部错误、503 Provider 故障。
 * TODO(US-5): 细分业务异常到对应状态码。
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

    @ExceptionHandler(Exception.class)
    public ResponseEntity<Map<String, Object>> handle(Exception e) {
        return ResponseEntity.status(HttpStatus.INTERNAL_SERVER_ERROR).body(Map.of(
                "errorCode", "INTERNAL_ERROR",
                "message", String.valueOf(e.getMessage()),
                "timestamp", Instant.now().toString()));
    }
}
