package com.ruralareas.nodeapproval.support;

import com.ruralareas.common.ApiResult;
import com.ruralareas.common.BizException;
import com.ruralareas.security.CurrentUser;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;

/**
 * 节点报验角色与状态规则。
 */
public final class NodeApprovalRoles {

    public static final long ROLE_ADMIN = 1L;
    public static final long ROLE_OWNER = 2L;
    public static final long ROLE_CONSTRUCTION = 3L;
    public static final long ROLE_SUPERVISION = 4L;
    public static final String STATUS_PENDING = "pending";
    public static final String STATUS_APPROVED = "approved";
    public static final String STATUS_REJECTED = "rejected";

    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private NodeApprovalRoles() {
    }

    public static CurrentUser.Principal requireUser() {
        CurrentUser.Principal user = CurrentUser.get();
        if (user == null) {
            throw new BizException(ApiResult.UNAUTHORIZED, "登录状态已失效，请重新登录");
        }
        if (!isKnownRole(user.roleId())) {
            throw new BizException("无权查看节点报验");
        }
        return user;
    }

    public static void requireSubmitter(Long roleId) {
        if (roleId == null || roleId != ROLE_CONSTRUCTION) {
            throw new BizException("只有施工单位可以报验");
        }
    }

    public static void requireReviewer(Long roleId) {
        if (roleId == null || roleId != ROLE_SUPERVISION) {
            throw new BizException("只有监理可以审核节点报验");
        }
    }

    public static boolean canSubmit(Long roleId) {
        return roleId != null && roleId == ROLE_CONSTRUCTION;
    }

    public static boolean canReview(Long roleId) {
        return roleId != null && roleId == ROLE_SUPERVISION;
    }

    public static boolean isStatus(String status) {
        return STATUS_PENDING.equals(status) || STATUS_APPROVED.equals(status)
            || STATUS_REJECTED.equals(status);
    }

    public static String format(LocalDateTime time) {
        return time == null ? "" : time.format(TIME_FORMAT);
    }

    private static boolean isKnownRole(Long roleId) {
        return roleId != null && (roleId == ROLE_ADMIN || roleId == ROLE_OWNER
            || roleId == ROLE_CONSTRUCTION || roleId == ROLE_SUPERVISION);
    }
}
