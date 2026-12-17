package com.ruralareas.worklog.support;

import com.ruralareas.common.ApiResult;
import com.ruralareas.common.BizException;
import com.ruralareas.security.CurrentUser;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 日志模块角色与状态常量。
 *
 * @author AI-Generated
 */
public final class WorkLogRoles {

    public static final long ROLE_ADMIN = 1L;
    public static final long ROLE_OWNER = 2L;
    public static final long ROLE_CONSTRUCTION = 3L;
    public static final long ROLE_SUPERVISION = 4L;
    public static final String KIND_CONSTRUCTION = "construction";
    public static final String KIND_SUPERVISION = "supervision";
    public static final String STATUS_PENDING = "pending";
    public static final String STATUS_APPROVED = "approved";
    public static final String STATUS_REJECTED = "rejected";
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private WorkLogRoles() {
    }

    /**
     * 格式化时间。
     *
     * @param time 时间
     * @return 格式化后的字符串
     */
    public static String format(LocalDateTime time) {
        return time == null ? "" : time.format(TIME_FORMAT);
    }

    /**
     * 取当前登录用户。
     *
     * @return 当前用户
     */
    public static CurrentUser.Principal requireUser() {
        CurrentUser.Principal user = CurrentUser.get();
        if (user == null) {
            throw new BizException(ApiResult.UNAUTHORIZED, "登录状态已失效，请重新登录");
        }
        return user;
    }

    /**
     * 取角色可上报的类型。
     *
     * @param roleId 角色 id
     * @return 可上报类型
     */
    public static List<String> submitKinds(Long roleId) {
        if (roleId != null && roleId == ROLE_CONSTRUCTION) {
            return List.of(KIND_CONSTRUCTION);
        }
        if (roleId != null && roleId == ROLE_SUPERVISION) {
            return List.of(KIND_SUPERVISION);
        }
        return List.of();
    }

    /**
     * 取角色可审核的类型。
     *
     * @param roleId 角色 id
     * @return 可审核类型
     */
    public static List<String> reviewKinds(Long roleId) {
        if (roleId == null) {
            return List.of();
        }
        if (roleId == ROLE_OWNER) {
            return List.of(KIND_SUPERVISION);
        }
        if (roleId == ROLE_SUPERVISION) {
            return List.of(KIND_CONSTRUCTION);
        }
        return List.of();
    }

    /**
     * 取角色可见的日志菜单类型。
     *
     * @param roleId 角色 id
     * @return 可见日志类型
     */
    public static List<String> visibleKinds(Long roleId) {
        if (roleId == null) {
            return List.of();
        }
        if (roleId == ROLE_OWNER) {
            return List.of(KIND_CONSTRUCTION, KIND_SUPERVISION);
        }
        if (roleId == ROLE_CONSTRUCTION) {
            return List.of(KIND_CONSTRUCTION);
        }
        if (roleId == ROLE_SUPERVISION) {
            return List.of(KIND_CONSTRUCTION, KIND_SUPERVISION);
        }
        return List.of();
    }

    /**
     * 判断角色是否可审核指定类型。
     *
     * @param roleId 角色 id
     * @param kind 日志类型
     * @return 是否可审核
     */
    public static boolean canReview(Long roleId, String kind) {
        return reviewKinds(roleId).contains(kind);
    }

    /**
     * 取上报类型。
     *
     * @param roleId 角色 id
     * @return 上报类型
     */
    public static String requireSubmitKind(Long roleId) {
        List<String> kinds = submitKinds(roleId);
        if (kinds.isEmpty()) {
            throw new BizException("无权上报该类型日志");
        }
        return kinds.get(0);
    }

    /**
     * 校验审核权限。
     *
     * @param roleId 角色 id
     * @param kind 日志类型
     */
    public static void requireReviewer(Long roleId, String kind) {
        if (!canReview(roleId, kind)) {
            throw new BizException("无权审核该类型日志");
        }
    }
}
