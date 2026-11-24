package com.ruralareas.security;

/** 请求级当前登录用户，由拦截器写入、Controller 与 Service 读取。 */
public final class CurrentUser {

  private static final ThreadLocal<Principal> HOLDER = new ThreadLocal<>();

  private CurrentUser() {
  }

  public static void set(Principal principal) {
    HOLDER.set(principal);
  }

  public static Principal get() {
    return HOLDER.get();
  }

  public static void clear() {
    HOLDER.remove();
  }

  public record Principal(Long userId, String username, Long roleId, Long projectId, Long tenderId) {

    public boolean isSuperAdmin() {
      return roleId != null && roleId == 1L;
    }
  }
}
