package com.ruralareas.common;

/**
 * 统一响应信封，字段沿用 pc 前端消费的契约：errorCode 为字符串 "0" 表示成功。
 * pc 的 axios 包装层用 res.errorCode === '0' 严格判断，改成数字或 "success" 会让所有请求走进 reject 分支。
 */
public class ApiResult<T> {

  public static final String OK = "0";
  public static final String BIZ_ERROR = "1";
  public static final String UNAUTHORIZED = "401";
  public static final String SERVER_ERROR = "500";

  private String errorCode;
  private String message;
  private boolean success;
  private T data;

  public ApiResult() {
  }

  public ApiResult(String errorCode, String message, boolean success, T data) {
    this.errorCode = errorCode;
    this.message = message;
    this.success = success;
    this.data = data;
  }

  public static <T> ApiResult<T> ok(T data) {
    return new ApiResult<>(OK, "", true, data);
  }

  public static <T> ApiResult<T> ok() {
    return ok(null);
  }

  public static <T> ApiResult<T> fail(String errorCode, String message) {
    return new ApiResult<>(errorCode, message, false, null);
  }

  public static <T> ApiResult<T> fail(String message) {
    return fail(BIZ_ERROR, message);
  }

  public String getErrorCode() {
    return errorCode;
  }

  public void setErrorCode(String errorCode) {
    this.errorCode = errorCode;
  }

  public String getMessage() {
    return message;
  }

  public void setMessage(String message) {
    this.message = message;
  }

  public boolean isSuccess() {
    return success;
  }

  public void setSuccess(boolean success) {
    this.success = success;
  }

  public T getData() {
    return data;
  }

  public void setData(T data) {
    this.data = data;
  }
}
