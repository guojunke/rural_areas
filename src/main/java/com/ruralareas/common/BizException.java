package com.ruralareas.common;

public class BizException extends RuntimeException {

  private final String errorCode;

  public BizException(String message) {
    this(ApiResult.BIZ_ERROR, message);
  }

  public BizException(String errorCode, String message) {
    super(message);
    this.errorCode = errorCode;
  }

  public String getErrorCode() {
    return errorCode;
  }
}
