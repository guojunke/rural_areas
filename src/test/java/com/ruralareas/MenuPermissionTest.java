package com.ruralareas;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.ruralareas.security.CurrentUser;
import com.ruralareas.security.CurrentUser.Principal;
import com.ruralareas.supervisornotice.mapper.SupervisorNoticeMapper;
import com.ruralareas.supervisornotice.service.impl.SupervisorNoticeServiceImpl;
import com.ruralareas.supervisornotice.vo.SupervisorNoticeVos.PermissionVo;
import com.ruralareas.worklog.mapper.WorkLogMapper;
import com.ruralareas.worklog.service.impl.WorkLogServiceImpl;
import com.ruralareas.worklog.support.WorkLogRoles;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;

class MenuPermissionTest {

    @AfterEach
    void clearCurrentUser() {
        CurrentUser.clear();
    }

    @Test
    void ownerWorkLogPermissionHasPendingSupervisionUnreadCount() {
        WorkLogMapper mapper = mock(WorkLogMapper.class);
        when(mapper.selectCount(any())).thenReturn(7L);
        CurrentUser.set(principal(20L, WorkLogRoles.ROLE_OWNER));

        com.ruralareas.worklog.vo.WorkLogVos.PermissionVo permission =
            new WorkLogServiceImpl(mapper, null, null).permissions();

        assertTrue(permission.visibleKinds().contains(WorkLogRoles.KIND_CONSTRUCTION));
        assertTrue(permission.visibleKinds().contains(WorkLogRoles.KIND_SUPERVISION));
        assertEquals(0L, permission.unreadCounts().get(WorkLogRoles.KIND_CONSTRUCTION));
        assertEquals(7L, permission.unreadCounts().get(WorkLogRoles.KIND_SUPERVISION));
    }

    @Test
    void supervisorNoticePermissionHasRepliedUnreadCount() {
        SupervisorNoticeMapper mapper = mock(SupervisorNoticeMapper.class);
        when(mapper.selectCount(any())).thenReturn(6L);
        CurrentUser.set(new Principal(40L, "tester", WorkLogRoles.ROLE_SUPERVISION, null, 100L));

        PermissionVo permission = new SupervisorNoticeServiceImpl(mapper, null, null).permissions();

        assertTrue(permission.menuVisible());
        assertTrue(permission.canReview());
        assertEquals(6L, permission.unreadCount());
    }

    @Test
    void adminHasNoNoticeMenu() {
        SupervisorNoticeMapper mapper = mock(SupervisorNoticeMapper.class);
        CurrentUser.set(principal(10L, WorkLogRoles.ROLE_ADMIN));

        PermissionVo permission = new SupervisorNoticeServiceImpl(mapper, null, null).permissions();

        assertFalse(permission.menuVisible());
        assertFalse(permission.canReview());
        assertEquals(0L, permission.unreadCount());
    }

    private static Principal principal(long userId, long roleId) {
        return new Principal(userId, "tester", roleId, null, null);
    }
}
