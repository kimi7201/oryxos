package com.oryxos.web.api;

import java.time.Instant;

/**
 * 统一成功响应体（oryxos-init skill 步骤 6）：{@code {code, message, data, timestamp}}。
 *
 * <p>错误响应为 {@code {errorCode, message, timestamp}}（技术方案 7.1）， 由 {@link GlobalExceptionHandler}
 * 转换，两套结构不互相覆盖。
 */
public record ApiResponse<T>(int code, String message, T data, Instant timestamp) {

  /** 成功码，与技术方案错误码语义区分 */
  public static final int CODE_OK = 0;

  public static <T> ApiResponse<T> ok(T data) {
    return new ApiResponse<>(CODE_OK, "ok", data, Instant.now());
  }

  public static <T> ApiResponse<T> ok() {
    return ok(null);
  }
}
