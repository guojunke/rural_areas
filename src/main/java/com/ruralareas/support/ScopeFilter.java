package com.ruralareas.support;

import com.ruralareas.common.ApiResult;
import com.ruralareas.common.BizException;
import com.ruralareas.security.CurrentUser;

/**
 * 数据范围过滤（契约 4 + 角色权限）。
 *
 * <p>角色规则：
 * <ul>
 *   <li>超级管理员(1)、业主(2)、监理(4)：可见全部数据，请求值原样透传，null 表示不过滤；</li>
 *   <li>施工单位(3)：只能访问本人绑定的标段，强制回填本人 tenderId/projectId；
 *       传了与本人绑定不一致的标段/项目区一律拒绝，未绑定标段则无数据可见。</li>
 * </ul>
 *
 * <p>注意：只读/可写由 {@link com.ruralareas.security.AuthInterceptor} 在入口按角色拦截，
 * 本类只负责"看哪些数据"，两者互不替代。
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
    if (principal.canViewAll()) {
      return new Scope(requestedProjectId, requestedTenderId);
    }
    // 施工单位：只看本人标段，未绑定标段时不能退化成"看全部"。
    if (principal.tenderId() == null) {
      throw new BizException("当前账号未绑定标段，无数据可见");
    }
    if (requestedTenderId != null && !principal.tenderId().equals(requestedTenderId)) {
      throw new BizException("无权访问该标段");
    }
    if (requestedProjectId != null && principal.projectId() != null
        && !principal.projectId().equals(requestedProjectId)) {
      throw new BizException("无权访问该项目区");
    }
    return new Scope(principal.projectId(), principal.tenderId());
  }

  /** 只校验标段（详情、增删改），全量可见角色直接放行。 */
  public static Long checkTenderId(Long requestedTenderId) {
    CurrentUser.Principal principal = principal();
    if (principal.canViewAll() || requestedTenderId == null) {
      return requestedTenderId;
    }
    if (principal.tenderId() == null) {
      throw new BizException("当前账号未绑定标段，无数据可见");
    }
    if (!principal.tenderId().equals(requestedTenderId)) {
      throw new BizException("无权访问该标段");
    }
    return requestedTenderId;
  }

  /** 按标段归属校验（新增、编辑时先按 tenderId 反查其 projectId）。 */
  public static Long checkTenderOwnership(Long tenderId, Long ownerProjectId) {
    checkTenderId(tenderId);
    CurrentUser.Principal principal = principal();
    if (principal.canViewAll()) {
      return ownerProjectId;
    }
    if (principal.projectId() != null && ownerProjectId != null
        && !principal.projectId().equals(ownerProjectId)) {
      throw new BizException("无权访问该项目区");
    }
    return ownerProjectId;
  }

  /** 只校验项目区（详情、增删改），全量可见角色直接放行。 */
  public static Long checkProjectId(Long requestedProjectId) {
    CurrentUser.Principal principal = principal();
    if (principal.canViewAll()) {
      return requestedProjectId;
    }
    if (principal.projectId() == null) {
      throw new BizException("当前账号未绑定标段，无数据可见");
    }
    if (requestedProjectId == null || principal.projectId().equals(requestedProjectId)) {
      return requestedProjectId;
    }
    throw new BizException("无权访问该项目区");
  }

  /** 当前请求是否可见某项目区。 */
  public static boolean canSeeProject(Long targetProjectId) {
    CurrentUser.Principal principal = principal();
    if (principal.canViewAll()) {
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
