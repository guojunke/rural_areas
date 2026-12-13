package com.ruralareas.supervisornotice.support;

import com.ruralareas.common.ApiResult;
import com.ruralareas.common.BizException;
import com.ruralareas.security.CurrentUser;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.List;

/**
 * 通知单角色与状态常量。
 *
 * @author AI-Generated
 */
public final class NoticeRoles {

    public static final long ROLE_ADMIN = 1L;
    public static final long ROLE_OWNER = 2L;
    public static final long ROLE_CONSTRUCTION = 3L;
    public static final long ROLE_SUPERVISION = 4L;
    public static final String PHASE_ISSUE = "issue";
    public static final String PHASE_REPLY = "reply";
    public static final String STATUS_PENDING = "pending";
    public static final String STATUS_REPLIED = "replied";
    public static final String STATUS_APPROVED = "approved";
    public static final String STATUS_REJECTED = "rejected";
    private static final DateTimeFormatter TIME_FORMAT = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm:ss");

    private NoticeRoles() {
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
     * 判断角色是否可发起通知单。
     *
     * @param roleId 角色 id
     * @return 是否可发起
     */
    public static boolean canIssue(Long roleId) {
        return roleId != null && roleId == ROLE_SUPERVISION;
    }

    /**
     * 判断角色是否可回复通知单。
     *
     * @param roleId 角色 id
     * @return 是否可回复
     */
    public static boolean canReply(Long roleId) {
        return roleId != null && roleId == ROLE_CONSTRUCTION;
    }

    /**
     * 判断角色是否可审核回复。
     *
     * @param roleId 角色 id
     * @return 是否可审核
     */
    public static boolean canReview(Long roleId) {
        return roleId != null && roleId == ROLE_SUPERVISION;
    }

    /**
     * 判断角色是否可看到通知单菜单。
     *
     * @param roleId 角色 id
     * @return 是否可见
     */
    public static boolean canView(Long roleId) {
        return roleId != null
            && (roleId == ROLE_OWNER || roleId == ROLE_CONSTRUCTION || roleId == ROLE_SUPERVISION);
    }

    /**
     * 校验发起权限。
     *
     * @param roleId 角色 id
     */
    public static void requireIssuer(Long roleId) {
        if (!canIssue(roleId)) {
            throw new BizException("只有监理可以发起通知单");
        }
    }

    /**
     * 校验回复权限。
     *
     * @param roleId 角色 id
     */
    public static void requireReplier(Long roleId) {
        if (!canReply(roleId)) {
            throw new BizException("只有施工单位可以回复通知单");
        }
    }

    /**
     * 校验审核权限。
     *
     * @param roleId 角色 id
     */
    public static void requireReviewer(Long roleId) {
        if (!canReview(roleId)) {
            throw new BizException("无权审核通知单回复");
        }
    }

    /**
     * 取角色可见的通知单状态集合。
     *
     * @param roleId 角色 id
     * @return 可见状态，null 表示全部
     */
    public static List<String> visibleStatuses(Long roleId) {
        if (roleId != null && roleId == ROLE_OWNER) {
            return List.of(STATUS_APPROVED);
        }
        if (canView(roleId)) {
            return null;
        }
        throw new BizException("无权查看该通知单");
    }
}
