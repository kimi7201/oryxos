package com.oryxos.web.api;

import java.time.Instant;
import java.util.Map;
import java.util.NoSuchElementException;
import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.http.converter.HttpMessageNotReadableException;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

/**
 * 统一异常处理（技术方案 7.1，oryxos-init skill 步骤 6）： 把异常转成标准 JSON 错误响应（errorCode、message、timestamp），响应不回传堆栈。
 *
 * <p>错误码规范（技术方案 7.4）：400 参数错误、404 资源不存在、500 内部错误、503 Provider 故障。 日志携带
 * traceId（TraceIdFilter），可凭时间戳+traceId 检索完整链路。
 */
@RestControllerAdvice
public class GlobalExceptionHandler {

  /** 参数校验失败（@Valid）→ 400 */
  @ExceptionHandler(MethodArgumentNotValidException.class)
  public ResponseEntity<Map<String, Object>> handleValidation(MethodArgumentNotValidException e) {
    String detail =
        e.getBindingResult().getFieldErrors().stream()
            .map(f -> f.getField() + ": " + f.getDefaultMessage())
            .reduce((a, b) -> a + "; " + b)
            .orElse("invalid request");
    return error(HttpStatus.BAD_REQUEST, "PARAM_ERROR", detail);
  }

  /** 请求体不可读（非法 JSON 等）→ 400 */
  @ExceptionHandler(HttpMessageNotReadableException.class)
  public ResponseEntity<Map<String, Object>> handleUnreadable(HttpMessageNotReadableException e) {
    return error(HttpStatus.BAD_REQUEST, "BAD_REQUEST", "malformed request body");
  }

  /** 资源不存在 → 404 */
  @ExceptionHandler(NoSuchElementException.class)
  public ResponseEntity<Map<String, Object>> handleNotFound(NoSuchElementException e) {
    return error(HttpStatus.NOT_FOUND, "RESOURCE_NOT_FOUND", String.valueOf(e.getMessage()));
  }

  // TODO(US-1): ProviderService 抛出 Provider 故障异常后映射为 503 PROVIDER_UNAVAILABLE
  //  （技术方案 7.4：503 Provider 故障）。

  /** 兜底 → 500，堆栈只进日志不进响应 */
  @ExceptionHandler(Exception.class)
  public ResponseEntity<Map<String, Object>> handle(Exception e) {
    return error(
        HttpStatus.INTERNAL_SERVER_ERROR, "INTERNAL_ERROR", String.valueOf(e.getMessage()));
  }

  private ResponseEntity<Map<String, Object>> error(
      HttpStatus status, String errorCode, String message) {
    return ResponseEntity.status(status)
        .body(
            Map.of(
                "errorCode", errorCode,
                "message", message,
                "timestamp", Instant.now().toString()));
  }
}
