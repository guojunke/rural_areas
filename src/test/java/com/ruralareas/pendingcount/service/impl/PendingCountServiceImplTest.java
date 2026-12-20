package com.ruralareas.pendingcount.service.impl;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.ruralareas.common.BizException;
import com.ruralareas.nodeapproval.mapper.NodeApprovalMapper;
import com.ruralareas.pendingcount.vo.PendingCountVo;
import com.ruralareas.security.CurrentUser;
import com.ruralareas.security.CurrentUser.Principal;
import com.ruralareas.supervisornotice.mapper.SupervisorNoticeMapper;
import com.ruralareas.worklog.mapper.WorkLogMapper;
import com.ruralareas.worklog.support.WorkLogRoles;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

class PendingCountServiceImplTest {

    @AfterEach
    void clearCurrentUser() {
        CurrentUser.clear();
    }

    @Test
    void supervisorGetsAllFourPendingCounts() {
        WorkLogMapper workLogMapper = mock(WorkLogMapper.class);
        SupervisorNoticeMapper noticeMapper = mock(SupervisorNoticeMapper.class);
        NodeApprovalMapper nodeApprovalMapper = mock(NodeApprovalMapper.class);
        when(workLogMapper.selectCount(any())).thenReturn(3L, 5L);
        when(noticeMapper.selectCount(any())).thenReturn(7L);
        when(nodeApprovalMapper.selectCount(any())).thenReturn(11L);
        CurrentUser.set(principal(40L, WorkLogRoles.ROLE_SUPERVISION, 100L));

        PendingCountVo result = service(workLogMapper, noticeMapper, nodeApprovalMapper)
            .query(null, null);

        assertEquals(Map.of(
            PendingCountServiceImpl.MENU_CONSTRUCTION_LOG, 3L,
            PendingCountServiceImpl.MENU_SUPERVISION_LOG, 5L,
            PendingCountServiceImpl.MENU_SUPERVISOR_NOTICE, 7L,
            PendingCountServiceImpl.MENU_NODE_APPROVAL, 11L),
            result.counts());
        ArgumentCaptor<QueryWrapper> workLogCaptor = ArgumentCaptor.forClass(QueryWrapper.class);
        verify(workLogMapper, org.mockito.Mockito.times(2)).selectCount(workLogCaptor.capture());
        for (QueryWrapper wrapper : workLogCaptor.getAllValues()) {
            String sql = wrapper.getCustomSqlSegment();
            assertTrue(sql.contains("tender_id"), sql);
        }
    }

    @Test
    void supervisionCannotQueryAnotherTender() {
        CurrentUser.set(principal(40L, WorkLogRoles.ROLE_SUPERVISION, 100L));

        assertThrows(BizException.class,
            () -> service(mock(WorkLogMapper.class), mock(SupervisorNoticeMapper.class),
                mock(NodeApprovalMapper.class)).query(101L, null));
    }

    @Test
    void ownerOnlyGetsSupervisionLogPendingCount() {
        WorkLogMapper workLogMapper = mock(WorkLogMapper.class);
        SupervisorNoticeMapper noticeMapper = mock(SupervisorNoticeMapper.class);
        NodeApprovalMapper nodeApprovalMapper = mock(NodeApprovalMapper.class);
        when(workLogMapper.selectCount(any())).thenReturn(9L);
        CurrentUser.set(principal(20L, WorkLogRoles.ROLE_OWNER, null));

        PendingCountVo result = service(workLogMapper, noticeMapper, nodeApprovalMapper)
            .query(null, null);

        assertEquals(9L, result.counts().get(PendingCountServiceImpl.MENU_SUPERVISION_LOG));
        assertEquals(0L, result.counts().get(PendingCountServiceImpl.MENU_CONSTRUCTION_LOG));
        assertEquals(0L, result.counts().get(PendingCountServiceImpl.MENU_SUPERVISOR_NOTICE));
        assertEquals(0L, result.counts().get(PendingCountServiceImpl.MENU_NODE_APPROVAL));
    }

    @Test
    void constructionMenuQueryUsesBoundTenderAndReporter() {
        WorkLogMapper workLogMapper = mock(WorkLogMapper.class);
        SupervisorNoticeMapper noticeMapper = mock(SupervisorNoticeMapper.class);
        NodeApprovalMapper nodeApprovalMapper = mock(NodeApprovalMapper.class);
        when(workLogMapper.selectCount(any())).thenReturn(4L);
        CurrentUser.set(principal(30L, WorkLogRoles.ROLE_CONSTRUCTION, 100L));

        PendingCountVo result = service(workLogMapper, noticeMapper, nodeApprovalMapper)
            .query(null, PendingCountServiceImpl.MENU_CONSTRUCTION_LOG);

        assertEquals(Map.of(PendingCountServiceImpl.MENU_CONSTRUCTION_LOG, 4L),
            result.counts());
        ArgumentCaptor<QueryWrapper> captor = ArgumentCaptor.forClass(QueryWrapper.class);
        verify(workLogMapper).selectCount(captor.capture());
        String sql = captor.getValue().getCustomSqlSegment();
        assertTrue(sql.contains("reporter_id"), sql);
        assertTrue(sql.contains("tender_id"), sql);
    }

    @Test
    void constructionCannotQueryAnotherTender() {
        CurrentUser.set(principal(30L, WorkLogRoles.ROLE_CONSTRUCTION, 100L));

        assertThrows(BizException.class,
            () -> service(mock(WorkLogMapper.class), mock(SupervisorNoticeMapper.class),
                mock(NodeApprovalMapper.class)).query(101L, null));
    }

    private PendingCountServiceImpl service(WorkLogMapper workLogMapper,
                                            SupervisorNoticeMapper noticeMapper,
                                            NodeApprovalMapper nodeApprovalMapper) {
        return new PendingCountServiceImpl(workLogMapper, noticeMapper, nodeApprovalMapper);
    }

    private Principal principal(long userId, long roleId, Long tenderId) {
        return new Principal(userId, "tester", roleId, null, tenderId);
    }
}
