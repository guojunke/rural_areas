package com.ruralareas.nodeapproval.support;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.ruralareas.common.BizException;
import org.junit.jupiter.api.Test;

class NodeApprovalRolesTest {

    @Test
    void onlyContractorCanSubmitAndOnlySupervisorCanReview() {
        assertTrue(NodeApprovalRoles.canSubmit(NodeApprovalRoles.ROLE_CONSTRUCTION));
        assertFalse(NodeApprovalRoles.canSubmit(NodeApprovalRoles.ROLE_SUPERVISION));
        assertFalse(NodeApprovalRoles.canSubmit(NodeApprovalRoles.ROLE_OWNER));

        assertTrue(NodeApprovalRoles.canReview(NodeApprovalRoles.ROLE_SUPERVISION));
        assertFalse(NodeApprovalRoles.canReview(NodeApprovalRoles.ROLE_CONSTRUCTION));
        assertFalse(NodeApprovalRoles.canReview(NodeApprovalRoles.ROLE_ADMIN));

        assertThrows(BizException.class,
            () -> NodeApprovalRoles.requireSubmitter(NodeApprovalRoles.ROLE_SUPERVISION));
        assertThrows(BizException.class,
            () -> NodeApprovalRoles.requireReviewer(NodeApprovalRoles.ROLE_CONSTRUCTION));
    }
}
