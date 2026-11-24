package com.ruralareas.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruralareas.common.ApiResult;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.nio.charset.StandardCharsets;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import com.ruralareas.entity.SysUser;
import com.ruralareas.service.SysUserService;

@Component
public class AuthInterceptor implements HandlerInterceptor {

  public static final String TOKEN_HEADER = "token";

  private final JwtService jwtService;
  private final SysUserService userService;
  private final ObjectMapper objectMapper;

  public AuthInterceptor(JwtService jwtService, SysUserService userService, ObjectMapper objectMapper) {
    this.jwtService = jwtService;
    this.userService = userService;
    this.objectMapper = objectMapper;
  }

  @Override
  public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) throws Exception {
    if ("OPTIONS".equalsIgnoreCase(request.getMethod())) {
      return true;
    }
    // 同时接受 pc 遗留的 token 头与标准 Bearer 头
    String token = request.getHeader(TOKEN_HEADER);
    if (token == null || token.isBlank()) {
      String auth = request.getHeader("Authorization");
      if (auth != null && auth.startsWith("Bearer ")) {
        token = auth.substring(7);
      }
    }
    Claims claims = jwtService.parse(token);
    if (claims == null) {
      writeUnauthorized(response);
      return false;
    }
    Long userId = Long.valueOf(claims.getSubject());
    SysUser user = userService.getById(userId);
    if (user == null || user.getStatus() == null || user.getStatus() != 1) {
      writeUnauthorized(response);
      return false;
    }
    CurrentUser.set(new CurrentUser.Principal(
        userId, user.getUsername(), user.getRoleId(), user.getProjectId(), user.getTenderId()));
    return true;
  }

  @Override
  public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
    CurrentUser.clear();
  }

  private void writeUnauthorized(HttpServletResponse response) throws Exception {
    response.setStatus(HttpServletResponse.SC_OK);
    response.setCharacterEncoding(StandardCharsets.UTF_8.name());
    response.setContentType("application/json;charset=UTF-8");
    response.getWriter().write(objectMapper.writeValueAsString(
        ApiResult.fail(ApiResult.UNAUTHORIZED, "登录状态已失效，请重新登录")));
  }
}
