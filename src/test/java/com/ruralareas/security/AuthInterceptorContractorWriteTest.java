package com.ruralareas.security;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.ruralareas.config.RuralProperties;
import com.ruralareas.entity.SysUser;
import com.ruralareas.service.SysUserService;
import java.lang.reflect.Method;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;
import org.springframework.mock.web.MockHttpServletResponse;

/**
 * 施工单位业务写操作白名单：防止合并/收紧写权限时把「施工单位可上报」的能力再次覆盖掉。
 * 业务层规则见 WorkLogRoles.submitKinds、NoticeRoles.canReply、NodeApprovalRoles.canSubmit。
 */
class AuthInterceptorContractorWriteTest {

    private static final RuralProperties PROPS = properties();
    private static final String TOKEN = new JwtService(PROPS).issue(30L, "contractor", 3L);
    private static final Method IS_CONTRACTOR_ALLOWED_REQUEST = contractorMethod();

    private static RuralProperties properties() {
        RuralProperties props = new RuralProperties();
        props.getJwt().setSecret("test-secret-for-auth-interceptor-0123456789");
        return props;
    }

    private static Method contractorMethod() {
        try {
            Method method = AuthInterceptor.class.getDeclaredMethod(
                "isContractorAllowedRequest", jakarta.servlet.http.HttpServletRequest.class);
            method.setAccessible(true);
            return method;
        } catch (NoSuchMethodException error) {
            throw new ExceptionInInitializerError(error);
        }
    }

    @AfterEach
    void clearCurrentUser() {
        CurrentUser.clear();
    }

    @Test
    void contractorCanSubmitWorkLogReplyNoticeAndSubmitNodeApproval() throws Exception {
        assertTrue(allowed(request("POST", "/api/worklog/submit")));
        assertTrue(allowed(request("POST", "/api/worklog/resubmit")));
        assertTrue(allowed(request("POST", "/api/supervisorNotice/reply")));
        assertTrue(allowed(request("POST", "/api/supervisorNotice/resubmit")));
        assertTrue(allowed(request("POST", "/api/nodeApproval/submit")));
        assertTrue(allowed(request("POST", "/api/nodeApproval/resubmit")));
    }

    @Test
    void contractorCanEditProjectTypeAndUploadImages() throws Exception {
        assertTrue(allowed(request("POST", "/api/projectType/update")));
        assertTrue(allowed(request("POST", "/api/projectType/uploadImages")));
    }

    @Test
    void contractorCannotWriteSupervisorOnlyOrAdminEndpoints() throws Exception {
        assertFalse(allowed(request("POST", "/api/worklog/review")));
        assertFalse(allowed(request("POST", "/api/supervisorNotice/issue")));
        assertFalse(allowed(request("POST", "/api/supervisorNotice/review")));
        assertFalse(allowed(request("POST", "/api/nodeApproval/review")));
        assertFalse(allowed(request("POST", "/api/user/delete")));
        assertFalse(allowed(request("POST", "/api/project/add")));
        // 工程量只放开「编辑 + 上传附件」，新增/删除/删图/定位图标仍属管理类写操作。
        assertFalse(allowed(request("POST", "/api/projectType/add")));
        assertFalse(allowed(request("POST", "/api/projectType/delete")));
        assertFalse(allowed(request("POST", "/api/projectType/deleteImage")));
        assertFalse(allowed(request("POST", "/api/projectType/uploadPositionIcon")));
    }

    @Test
    void contractorReadOnlyRequestsAreAllowed() throws Exception {
        assertTrue(allowed(request("GET", "/api/nodeApproval/list")));
        assertTrue(allowed(request("POST", "/api/user/getPages")));
        assertTrue(allowed(request("POST", "/api/user/logout")));
    }

    @Test
    void preHandleAllowsNodeApprovalResubmitButForbidsReview() throws Exception {
        AuthInterceptor interceptor = interceptor();

        assertTrue(interceptor.preHandle(request("POST", "/api/nodeApproval/resubmit"),
            new MockHttpServletResponse(), new Object()));

        MockHttpServletResponse forbidden = new MockHttpServletResponse();
        assertFalse(interceptor.preHandle(request("POST", "/api/nodeApproval/review"),
            forbidden, new Object()));
        assertTrue(forbidden.getContentAsString().contains("403"));
    }

    @Test
    void preHandleForbidsContractorFromAdminEndpoints() throws Exception {
        AuthInterceptor interceptor = interceptor();
        MockHttpServletResponse forbidden = new MockHttpServletResponse();

        assertFalse(interceptor.preHandle(request("POST", "/api/project/add"),
            forbidden, new Object()));
        assertTrue(forbidden.getContentAsString().contains("403"));
    }

    @Test
    void preHandleAllowsProjectTypeEditAndImageUploadButForbidsAdd() throws Exception {
        AuthInterceptor interceptor = interceptor();

        assertTrue(interceptor.preHandle(request("POST", "/api/projectType/update"),
            new MockHttpServletResponse(), new Object()));
        assertTrue(interceptor.preHandle(request("POST", "/api/projectType/uploadImages"),
            new MockHttpServletResponse(), new Object()));

        MockHttpServletResponse forbidden = new MockHttpServletResponse();
        assertFalse(interceptor.preHandle(request("POST", "/api/projectType/add"),
            forbidden, new Object()));
        assertTrue(forbidden.getContentAsString().contains("403"));
    }

    private static AuthInterceptor interceptor() {
        SysUserService userService = mock(SysUserService.class);
        SysUser user = new SysUser();
        user.setId(30L);
        user.setUsername("contractor");
        user.setRoleId(3L);
        user.setStatus(1);
        when(userService.getById(30L)).thenReturn(user);
        return new AuthInterceptor(new JwtService(PROPS), userService, new ObjectMapper());
    }

    private static MockHttpServletRequest request(String method, String uri) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setMethod(method);
        request.setRequestURI(uri);
        request.addHeader(AuthInterceptor.TOKEN_HEADER, TOKEN);
        return request;
    }

    private static boolean allowed(MockHttpServletRequest request) throws Exception {
        return (boolean) IS_CONTRACTOR_ALLOWED_REQUEST.invoke(
            new AuthInterceptor(null, null, null), request);
    }
}
