package com.ruralareas.controller;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.ruralareas.common.BizException;
import com.ruralareas.config.RuralProperties;
import com.ruralareas.entity.FileAttachment;
import com.ruralareas.mapper.FileAttachmentMapper;
import com.ruralareas.mapper.NoticeMapper;
import com.ruralareas.mapper.ProjectTypeMapper;
import com.ruralareas.mapper.TenderDataMapper;
import com.ruralareas.nodeapproval.entity.NodeApproval;
import com.ruralareas.nodeapproval.mapper.NodeApprovalMapper;
import com.ruralareas.security.CurrentUser;
import com.ruralareas.support.FileStorage;
import com.ruralareas.supervisornotice.entity.SupervisorNotice;
import com.ruralareas.supervisornotice.entity.SupervisorNoticeEntry;
import com.ruralareas.supervisornotice.mapper.SupervisorNoticeEntryMapper;
import com.ruralareas.supervisornotice.mapper.SupervisorNoticeMapper;
import com.ruralareas.worklog.entity.WorkLog;
import com.ruralareas.worklog.entity.WorkLogEntry;
import com.ruralareas.worklog.mapper.WorkLogEntryMapper;
import com.ruralareas.worklog.mapper.WorkLogMapper;
import java.lang.reflect.InvocationTargetException;
import java.lang.reflect.Method;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * 附件下载的标段归属校验：日志、通知单、节点报验三个新模块的附件类型必须能解析到标段，
 * 否则施工单位/监理访问本人标段的附件会被误判为「文件不存在或无权访问」。
 */
class FileControllerAttachmentScopeTest {

    private static final long TENDER = 5L;
    private static final long OTHER_TENDER = 9L;
    private static final Method CHECK_ATTACHMENT_SCOPE = method();

    private FileAttachmentMapper attachmentMapper;
    private WorkLogEntryMapper workLogEntryMapper;
    private WorkLogMapper workLogMapper;
    private SupervisorNoticeEntryMapper noticeEntryMapper;
    private SupervisorNoticeMapper supervisorNoticeMapper;
    private NodeApprovalMapper nodeApprovalMapper;
    private FileController controller;

    private static Method method() {
        try {
            Method method = FileController.class.getDeclaredMethod(
                "checkAttachmentScope", String.class);
            method.setAccessible(true);
            return method;
        } catch (NoSuchMethodException error) {
            throw new ExceptionInInitializerError(error);
        }
    }

    @BeforeEach
    void setUp() {
        attachmentMapper = mock(FileAttachmentMapper.class);
        workLogEntryMapper = mock(WorkLogEntryMapper.class);
        workLogMapper = mock(WorkLogMapper.class);
        noticeEntryMapper = mock(SupervisorNoticeEntryMapper.class);
        supervisorNoticeMapper = mock(SupervisorNoticeMapper.class);
        nodeApprovalMapper = mock(NodeApprovalMapper.class);
        controller = new FileController(
            new FileStorage(new RuralProperties(), attachmentMapper),
            mock(NoticeMapper.class), mock(TenderDataMapper.class), mock(ProjectTypeMapper.class),
            workLogEntryMapper, workLogMapper, noticeEntryMapper, supervisorNoticeMapper,
            nodeApprovalMapper);
        // 施工单位，绑定标段 5
        CurrentUser.set(new CurrentUser.Principal(9003L, "施工单位-xx-01", 3L, null, TENDER));
    }

    @AfterEach
    void tearDown() {
        CurrentUser.clear();
    }

    @Test
    void nodeApprovalEntryAttachmentAllowedForOwnTender() {
        givenAttachment("node_approval_entry", 4L);
        NodeApproval approval = new NodeApproval();
        approval.setId(4L);
        approval.setTenderId(TENDER);
        when(nodeApprovalMapper.selectById(4L)).thenReturn(approval);

        assertDoesNotThrow(() -> invoke("a.jpg"));
    }

    @Test
    void nodeApprovalEntryAttachmentDeniedForOtherTender() {
        givenAttachment("node_approval_entry", 4L);
        NodeApproval approval = new NodeApproval();
        approval.setId(4L);
        approval.setTenderId(OTHER_TENDER);
        when(nodeApprovalMapper.selectById(4L)).thenReturn(approval);

        assertForbidden("a.jpg");
    }

    @Test
    void workLogEntryAttachmentResolvesTenderThroughMainLog() {
        givenAttachment("work_log_entry", 10L);
        WorkLogEntry entry = new WorkLogEntry();
        entry.setLogId(20L);
        WorkLog log = new WorkLog();
        log.setTenderId(TENDER);
        when(workLogEntryMapper.selectById(10L)).thenReturn(entry);
        when(workLogMapper.selectById(20L)).thenReturn(log);

        assertDoesNotThrow(() -> invoke("b.jpg"));
    }

    @Test
    void supervisorNoticeEntryAttachmentResolvesTenderThroughMainNotice() {
        givenAttachment("supervisor_notice_entry", 30L);
        SupervisorNoticeEntry entry = new SupervisorNoticeEntry();
        entry.setNoticeId(40L);
        SupervisorNotice notice = new SupervisorNotice();
        notice.setTenderId(TENDER);
        when(noticeEntryMapper.selectById(30L)).thenReturn(entry);
        when(supervisorNoticeMapper.selectById(40L)).thenReturn(notice);

        assertDoesNotThrow(() -> invoke("c.jpg"));
    }

    private void givenAttachment(String businessType, Long businessId) {
        FileAttachment attachment = new FileAttachment();
        attachment.setFileName("x.jpg");
        attachment.setBusinessType(businessType);
        attachment.setBusinessId(businessId);
        when(attachmentMapper.selectOne(any())).thenReturn(attachment);
    }

    private void invoke(String fileName) throws Throwable {
        try {
            CHECK_ATTACHMENT_SCOPE.invoke(controller, fileName);
        } catch (InvocationTargetException error) {
            throw error.getCause();
        }
    }

    private void assertForbidden(String fileName) {
        BizException error = assertThrows(BizException.class, () -> invoke(fileName));
        assertTrue(error.getMessage().contains("无权访问"));
    }
}
