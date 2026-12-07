package com.ruralareas.worklog.service.impl;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.ruralareas.security.CurrentUser.Principal;
import com.ruralareas.worklog.entity.WorkLog;
import com.ruralareas.worklog.support.WorkLogRoles;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import java.util.Map;
import org.junit.jupiter.api.Test;

/**
 * 日志可见性回归测试：列表过滤规则需与详情校验规则保持一致。
 *
 * @author AI-Generated
 */
class WorkLogVisibilityTest {

    private static final Method APPLY_VISIBILITY;
    private static final Method CHECK_VISIBLE;

    static {
        try {
            APPLY_VISIBILITY = WorkLogServiceImpl.class.getDeclaredMethod(
                "applyVisibility", QueryWrapper.class, Principal.class);
            APPLY_VISIBILITY.setAccessible(true);
            CHECK_VISIBLE = WorkLogServiceImpl.class.getDeclaredMethod(
                "checkVisible", WorkLog.class, Principal.class);
            CHECK_VISIBLE.setAccessible(true);
        } catch (NoSuchMethodException error) {
            throw new ExceptionInInitializerError(error);
        }
    }

    private static WorkLogServiceImpl service() {
        return new WorkLogServiceImpl(null, null, null);
    }

    private static Principal principal(long roleId, long userId) {
        return new Principal(userId, "tester", roleId, null, null);
    }

    private static QueryWrapper<WorkLog> listFilter(long roleId, long userId) throws Exception {
        QueryWrapper<WorkLog> wrapper = new QueryWrapper<>();
        APPLY_VISIBILITY.invoke(service(), wrapper, principal(roleId, userId));
        return wrapper;
    }

    /** 把 MyBatis-Plus 占位符替换成实际值，便于断言生成的 SQL 条件。 */
    private static String rendered(QueryWrapper<WorkLog> wrapper) {
        String sql = wrapper.getCustomSqlSegment();
        for (Map.Entry<String, Object> entry : wrapper.getParamNameValuePairs().entrySet()) {
            sql = sql.replace("#{ew.paramNameValuePairs." + entry.getKey() + "}", String.valueOf(entry.getValue()));
        }
        return sql;
    }

    private static WorkLog log(String kind, String status, long reporterId) {
        WorkLog row = new WorkLog();
        row.setKind(kind);
        row.setStatus(status);
        row.setReporterId(reporterId);
        return row;
    }

    private static boolean detailVisible(WorkLog row, long roleId, long userId) throws Exception {
        try {
            CHECK_VISIBLE.invoke(service(), row, principal(roleId, userId));
            return true;
        } catch (InvocationTargetException error) {
            return false;
        }
    }

    @Test
    void ownerListIncludesPendingSupervision() throws Exception {
        String sql = rendered(listFilter(WorkLogRoles.ROLE_OWNER, 20L));
        assertTrue(sql.contains("approved"), sql);
        assertTrue(sql.contains("pending"), sql);
        assertTrue(sql.contains("supervision"), sql);
        assertFalse(sql.contains("construction"), sql);
        assertTrue(detailVisible(log("supervision", "pending", 30L), WorkLogRoles.ROLE_OWNER, 20L));
    }

    @Test
    void adminListIncludesBothPendingKinds() throws Exception {
        String sql = rendered(listFilter(WorkLogRoles.ROLE_ADMIN, 10L));
        assertTrue(sql.contains("approved"), sql);
        assertTrue(sql.contains("pending"), sql);
        assertTrue(sql.contains("construction"), sql);
        assertTrue(sql.contains("supervision"), sql);
    }

    @Test
    void ownerDetailConsistency() throws Exception {
        assertTrue(detailVisible(log("supervision", "pending", 30L), WorkLogRoles.ROLE_OWNER, 20L));
        assertTrue(detailVisible(log("construction", "approved", 30L), WorkLogRoles.ROLE_OWNER, 20L));
        assertFalse(detailVisible(log("construction", "pending", 30L), WorkLogRoles.ROLE_OWNER, 20L));
        assertFalse(detailVisible(log("supervision", "rejected", 30L), WorkLogRoles.ROLE_OWNER, 20L));
    }

    @Test
    void existingRolesUnchanged() throws Exception {
        String construction = rendered(listFilter(WorkLogRoles.ROLE_CONSTRUCTION, 30L));
        assertTrue(construction.contains("reporter_id"), construction);
        assertTrue(construction.contains("construction"), construction);

        String supervision = rendered(listFilter(WorkLogRoles.ROLE_SUPERVISION, 40L));
        assertTrue(supervision.contains("construction"), supervision);
        assertTrue(supervision.contains("supervision"), supervision);
        assertTrue(supervision.contains("reporter_id"), supervision);
        assertDoesNotThrow(() -> listFilter(WorkLogRoles.ROLE_SUPERVISION, 40L));
    }
}
