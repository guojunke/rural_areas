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

  /**
   * 角色语义（与 sys_role.id 对应）：
   * <ul>
   *   <li>1 超级管理员：全量可见、可修改、可管理用户；</li>
   *   <li>2 业主：全量可见、可修改、可管理用户；</li>
   *   <li>3 施工单位：仅本人绑定标段可见、仅白名单业务接口可写；</li>
   *   <li>4 监理：仅本人绑定标段可见、仅白名单业务接口可写。</li>
   * </ul>
   */
  public record Principal(Long userId, String username, Long roleId, Long projectId, Long tenderId) {

    public boolean isSuperAdmin() {
      return roleId != null && roleId == 1L;
    }

    public boolean isOwner() {
      return roleId != null && roleId == 2L;
    }

    public boolean isContractor() {
      return roleId != null && roleId == 3L;
    }

    public boolean isSupervisor() {
      return roleId != null && roleId == 4L;
    }

    /** 是否可查看全部数据：仅超管与业主；施工单位、监理一律限定在本人绑定标段。 */
    public boolean canViewAll() {
      return isSuperAdmin() || isOwner();
    }

    /** 是否可修改数据（整站写入/管理类数据）：仅超管(1)与业主(2)；施工单位(3)、监理(4)仅在 AuthInterceptor 白名单内可写。 */
    public boolean canWrite() {
      return isSuperAdmin() || isOwner();
    }

    /** 是否可管理用户：超管与业主。 */
    public boolean canManageUsers() {
      return isSuperAdmin() || isOwner();
    }
  }
}
