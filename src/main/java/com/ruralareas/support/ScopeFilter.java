package com.ruralareas.support;

import com.ruralareas.common.ApiResult;
import com.ruralareas.common.BizException;
import com.ruralareas.security.CurrentUser;

/**
 * 数据范围过滤（契约 4）：非超管只能访问自己绑定的项目区（及标段）下的数据。
 *
 * <p>规则：
 * <ul>
 *   <li>超级管理员（roleId=1）：请求值原样透传，null 表示不过滤；</li>
 *   <li>其他角色：请求未传 projectId 时回填本人绑定的项目区；传了但与本人绑定不一致时
 *       抛 {@code BizException("无权访问该项目区")}。非超管账号若没有绑定项目区，一律拒绝而不是
 *       退化成“看全部”（pc 只在前端限制下拉，后端从不校验，本系统按契约 4 补齐）；</li>
 *   <li>标段：用户绑定了标段则同样收窄并校验，未绑定标段（项目管理员）时允许该项目区下的任意标段。</li>
 * </ul>
 *
 * <p>用法：service 在拼查询条件前调用 {@link #resolve}，把返回值作为 wrapper 条件；
 * 详情/写操作可用 {@link #checkProjectId} 只做校验不做回填。
 */
public final class ScopeFilter {

  private ScopeFilter() {
  }

  /** 生效后的过滤条件，字段为 null 表示该维度不过滤。 */
  public record Scope(Long projectId, Long tenderId) {

    public boolean hasProject() {
      return projectId != null;
    }

    public boolean hasTender() {
      return tenderId != null;
    }
  }

  /** 无登录态时抛未登录，其余交给 {@link #resolve(CurrentUser.Principal, Long, Long)}。 */
  public static Scope resolve(Long requestedProjectId, Long requestedTenderId) {
    return resolve(principal(), requestedProjectId, requestedTenderId);
  }

  /** 显式传入主体，便于测试与异步线程复用。 */
  public static Scope resolve(CurrentUser.Principal principal, Long requestedProjectId, Long requestedTenderId) {
    if (principal.isSuperAdmin()) {
      return new Scope(requestedProjectId, requestedTenderId);
    }
    // 契约 4：非超管只看自己绑定项目区。账号没绑定时不能退化成“看全部”，直接拒绝。
    if (principal.projectId() == null) {
      throw new BizException("当前账号未绑定项目区，无数据可见");
    }

    Long projectId = requestedProjectId;
    if (projectId == null) {
      projectId = principal.projectId();
    } else if (!principal.projectId().equals(projectId)) {
      throw new BizException("无权访问该项目区");
    }

    Long tenderId = requestedTenderId;
    if (tenderId == null) {
      tenderId = principal.tenderId();
    } else if (principal.tenderId() != null && !principal.tenderId().equals(tenderId)) {
      throw new BizException("无权访问该标段");
    }

    return new Scope(projectId, tenderId);
  }

  /** 只校验项目区（详情、增删改），超管直接放行。 */
  public static Long checkProjectId(Long requestedProjectId) {
    CurrentUser.Principal principal = principal();
    if (principal.isSuperAdmin()) {
      return requestedProjectId;
    }
    if (principal.projectId() == null) {
      throw new BizException("当前账号未绑定项目区，无数据可见");
    }
    if (requestedProjectId == null || principal.projectId().equals(requestedProjectId)) {
      return requestedProjectId;
    }
    throw new BizException("无权访问该项目区");
  }

  /** 只校验标段，超管与未绑定标段的用户放行。 */
  public static Long checkTenderId(Long requestedTenderId) {
    CurrentUser.Principal principal = principal();
    if (principal.isSuperAdmin() || requestedTenderId == null || principal.tenderId() == null) {
      return requestedTenderId;
    }
    if (!principal.tenderId().equals(requestedTenderId)) {
      throw new BizException("无权访问该标段");
    }
    return requestedTenderId;
  }

  /** 当前请求是否可见某项目区。 */
  public static boolean canSeeProject(Long targetProjectId) {
    CurrentUser.Principal principal = principal();
    if (principal.isSuperAdmin()) {
      return true;
    }
    if (principal.projectId() == null) {
      return false;
    }
    return targetProjectId == null || principal.projectId().equals(targetProjectId);
  }

  private static CurrentUser.Principal principal() {
    CurrentUser.Principal principal = CurrentUser.get();
    if (principal == null) {
      throw new BizException(ApiResult.UNAUTHORIZED, "登录状态已失效，请重新登录");
    }
    return principal;
  }
}
