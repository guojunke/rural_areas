package com.ruralareas.security;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruralareas.common.ApiResult;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.Cookie;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import java.nio.charset.StandardCharsets;
import java.util.Set;
import org.springframework.stereotype.Component;
import org.springframework.web.servlet.HandlerInterceptor;
import com.ruralareas.entity.SysUser;
import com.ruralareas.service.SysUserService;

@Component
public class AuthInterceptor implements HandlerInterceptor {

  public static final String TOKEN_HEADER = "token";

  /** 登录时写入的 HttpOnly Cookie，供 `<img src="/file/download">` 等无法带自定义头的场景使用。 */
  public static final String TOKEN_COOKIE = "rural_token";

  /** 使用 POST 但语义为查询/退出的接口：只读角色仍需放行。 */
  private static final Set<String> READ_ONLY_POSTS = Set.of(
      "/api/user/getPages",
      "/api/user/getRole",
      "/api/user/logout");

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
    // 图片/链接等浏览器直发请求带不了自定义头，用登录时下发的 HttpOnly Cookie 兜底。
    if (token == null || token.isBlank()) {
      Cookie[] cookies = request.getCookies();
      if (cookies != null) {
        for (Cookie cookie : cookies) {
          if (TOKEN_COOKIE.equals(cookie.getName())) {
            token = cookie.getValue();
            break;
          }
        }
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
    CurrentUser.Principal principal = new CurrentUser.Principal(
        userId, user.getUsername(), user.getRoleId(), user.getProjectId(), user.getTenderId());
    CurrentUser.set(principal);

    // 只读角色（施工单位、监理）：拦截所有写操作；GET 与查询类 POST 放行。
    // 写权限以 Principal.canWrite() 为准（仅超管、业主可写），前端隐藏入口仅为一层，这里强制兜底。
    if (!principal.canWrite() && isWriteRequest(request)) {
      writeForbidden(response);
      return false;
    }
    return true;
  }

  /** GET/HEAD/OPTIONS 与查询类 POST 视为读，其余（POST/PUT/DELETE/PATCH）视为写。 */
  private boolean isWriteRequest(HttpServletRequest request) {
    String method = request.getMethod();
    if ("GET".equalsIgnoreCase(method) || "HEAD".equalsIgnoreCase(method)
        || "OPTIONS".equalsIgnoreCase(method)) {
      return false;
    }
    return !READ_ONLY_POSTS.contains(request.getRequestURI());
  }

  @Override
  public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
    CurrentUser.clear();
  }

  private void writeUnauthorized(HttpServletResponse response) throws Exception {
    writeEnvelope(response, ApiResult.fail(ApiResult.UNAUTHORIZED, "登录状态已失效，请重新登录"));
  }

  private void writeForbidden(HttpServletResponse response) throws Exception {
    writeEnvelope(response, ApiResult.fail("403", "当前角色只有查看权限，无法修改数据"));
  }

  private void writeEnvelope(HttpServletResponse response, ApiResult<?> result) throws Exception {
    response.setStatus(HttpServletResponse.SC_OK);
    response.setCharacterEncoding(StandardCharsets.UTF_8.name());
    response.setContentType("application/json;charset=UTF-8");
    response.getWriter().write(objectMapper.writeValueAsString(result));
  }
}
