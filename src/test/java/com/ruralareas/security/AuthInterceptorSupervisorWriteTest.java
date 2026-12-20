package com.ruralareas.security;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.lang.reflect.Method;
import org.junit.jupiter.api.Test;
import org.springframework.mock.web.MockHttpServletRequest;

class AuthInterceptorSupervisorWriteTest {

    private static final Method IS_SUPERVISOR_ALLOWED_REQUEST;

    static {
        try {
            IS_SUPERVISOR_ALLOWED_REQUEST = AuthInterceptor.class.getDeclaredMethod(
                "isSupervisorAllowedRequest", jakarta.servlet.http.HttpServletRequest.class);
            IS_SUPERVISOR_ALLOWED_REQUEST.setAccessible(true);
        } catch (NoSuchMethodException error) {
            throw new ExceptionInInitializerError(error);
        }
    }

    @Test
    void supervisorCanSubmitOrResubmitWorkLog() throws Exception {
        assertTrue(allowed(request("POST", "/api/worklog/submit")));
        assertTrue(allowed(request("POST", "/api/worklog/resubmit")));
    }

    @Test
    void supervisorCanIssueSupervisorNotice() throws Exception {
        assertTrue(allowed(request("POST", "/api/supervisorNotice/issue")));
    }

    @Test
    void supervisorCanReviewSupervisorNotice() throws Exception {
        assertTrue(allowed(request("POST", "/api/supervisorNotice/review")));
    }

    @Test
    void supervisorCanReviewWorkLog() throws Exception {
        assertTrue(allowed(request("POST", "/api/worklog/review")));
    }

    @Test
    void supervisorCanReviewNodeApprovalOnly() throws Exception {
        assertTrue(allowed(request("POST", "/api/nodeApproval/review")));
        assertFalse(allowed(request("POST", "/api/nodeApproval/submit")));
        assertFalse(allowed(request("POST", "/api/nodeApproval/resubmit")));
    }

    @Test
    void supervisorCannotWriteOtherEndpoints() throws Exception {
        assertFalse(allowed(request("POST", "/api/supervisorNotice/reply")));
        assertFalse(allowed(request("POST", "/api/supervisorNotice/resubmit")));
    }

    @Test
    void supervisorCannotWriteContractorOnlyEndpoints() throws Exception {
        assertFalse(allowed(request("POST", "/api/nodeApproval/submit")));
        assertFalse(allowed(request("POST", "/api/nodeApproval/resubmit")));
        assertFalse(allowed(request("POST", "/api/project/add")));
        assertFalse(allowed(request("POST", "/api/projectType/update")));
        assertFalse(allowed(request("POST", "/api/projectType/uploadImages")));
    }

    private static MockHttpServletRequest request(String method, String uri) {
        MockHttpServletRequest request = new MockHttpServletRequest();
        request.setMethod(method);
        request.setRequestURI(uri);
        return request;
    }

    private static boolean allowed(MockHttpServletRequest request) throws Exception {
        return (boolean) IS_SUPERVISOR_ALLOWED_REQUEST.invoke(
            new AuthInterceptor(null, null, null), request);
    }
}
