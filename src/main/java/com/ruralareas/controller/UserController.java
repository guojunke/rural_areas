package com.ruralareas.controller;

import com.ruralareas.common.ApiResult;
import com.ruralareas.dto.ApiDtos.IdRequest;
import com.ruralareas.dto.ApiDtos.LoginRequest;
import com.ruralareas.dto.ApiDtos.PasswordResetRequest;
import com.ruralareas.dto.ApiDtos.UserCreateRequest;
import com.ruralareas.dto.ApiDtos.UserPageRequest;
import com.ruralareas.dto.ApiDtos.UserUpdateRequest;
import com.ruralareas.security.AuthInterceptor;
import com.ruralareas.service.SysUserService;
import com.ruralareas.vo.LoginVo;
import jakarta.servlet.http.HttpServletResponse;
import jakarta.validation.Valid;
import org.springframework.http.HttpHeaders;
import org.springframework.http.ResponseCookie;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/api/user")
public class UserController {

  private final SysUserService userService;

  public UserController(SysUserService userService) {
    this.userService = userService;
  }

  @PostMapping("/login")
  public ApiResult<?> login(@Valid @RequestBody LoginRequest request, HttpServletResponse response) {
    LoginVo vo = userService.login(request);
    // <img>/<a> 直链无法带 token 头；HttpOnly Cookie 只用于 /file/download 的鉴权兜底。
    ResponseCookie cookie = ResponseCookie.from(AuthInterceptor.TOKEN_COOKIE, vo.getToken())
        .httpOnly(true)
        .path("/")
        .sameSite("Lax")
        .build();
    response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    return ApiResult.ok(vo);
  }

  @PostMapping("/logout")
  public ApiResult<Void> logout(HttpServletResponse response) {
    ResponseCookie cookie = ResponseCookie.from(AuthInterceptor.TOKEN_COOKIE, "")
        .httpOnly(true)
        .path("/")
        .sameSite("Lax")
        .maxAge(0)
        .build();
    response.addHeader(HttpHeaders.SET_COOKIE, cookie.toString());
    return ApiResult.ok();
  }

  @PostMapping("/getPages")
  public ApiResult<?> pages(@RequestBody UserPageRequest request) {
    int pageNum = request.pageNum() == null ? 1 : Math.max(1, request.pageNum());
    int pageSize = request.pageSize() == null ? 20 : Math.min(100, Math.max(1, request.pageSize()));
    return ApiResult.ok(userService.page(request.keyword(), pageNum, pageSize));
  }

  @PostMapping("/create")
  public ApiResult<Void> create(@Valid @RequestBody UserCreateRequest request) {
    userService.create(request);
    return ApiResult.ok();
  }

  @PostMapping("/update")
  public ApiResult<Void> update(@Valid @RequestBody UserUpdateRequest request) {
    userService.update(request);
    return ApiResult.ok();
  }

  @PostMapping("/resetPassword")
  public ApiResult<Void> resetPassword(@Valid @RequestBody PasswordResetRequest request) {
    userService.resetPassword(request);
    return ApiResult.ok();
  }

  @PostMapping("/delete")
  public ApiResult<Void> delete(@Valid @RequestBody IdRequest request) {
    userService.delete(request.id());
    return ApiResult.ok();
  }

  @PostMapping("/getRole")
  public ApiResult<?> roles() {
    return ApiResult.ok(userService.roles());
  }
}
