package com.ruralareas.common;

import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.http.HttpStatus;
import org.springframework.validation.BindException;
import org.springframework.validation.FieldError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.MissingServletRequestParameterException;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.ResponseStatus;
import org.springframework.web.bind.annotation.RestControllerAdvice;
import org.springframework.web.multipart.MaxUploadSizeExceededException;

@RestControllerAdvice
public class GlobalExceptionHandler {

  private static final Logger log = LoggerFactory.getLogger(GlobalExceptionHandler.class);

  @ExceptionHandler(BizException.class)
  public ApiResult<Void> handleBiz(BizException ex) {
    return ApiResult.fail(ex.getErrorCode(), ex.getMessage());
  }

  @ExceptionHandler({MethodArgumentNotValidException.class, BindException.class})
  public ApiResult<Void> handleValidation(BindException ex) {
    FieldError first = ex.getBindingResult().getFieldErrors().stream().findFirst().orElse(null);
    String message = first == null ? "参数校验失败" : first.getField() + " " + first.getDefaultMessage();
    return ApiResult.fail(ApiResult.BIZ_ERROR, message);
  }

  @ExceptionHandler(MissingServletRequestParameterException.class)
  public ApiResult<Void> handleMissingParam(MissingServletRequestParameterException ex) {
    return ApiResult.fail(ApiResult.BIZ_ERROR, "缺少参数 " + ex.getParameterName());
  }

  @ExceptionHandler(MaxUploadSizeExceededException.class)
  public ApiResult<Void> handleUploadSize(MaxUploadSizeExceededException ex) {
    return ApiResult.fail(ApiResult.BIZ_ERROR, "上传文件超出大小限制");
  }

  @ExceptionHandler(Exception.class)
  @ResponseStatus(HttpStatus.OK)
  public ApiResult<Void> handleOther(Exception ex) {
    log.error("未处理异常", ex);
    return ApiResult.fail(ApiResult.SERVER_ERROR, "服务器内部错误：" + ex.getMessage());
  }
}
