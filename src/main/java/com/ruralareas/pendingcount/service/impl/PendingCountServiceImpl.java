package com.ruralareas.pendingcount.service.impl;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.ruralareas.common.ApiResult;
import com.ruralareas.common.BizException;
import com.ruralareas.nodeapproval.entity.NodeApproval;
import com.ruralareas.nodeapproval.mapper.NodeApprovalMapper;
import com.ruralareas.nodeapproval.support.NodeApprovalRoles;
import com.ruralareas.pendingcount.service.PendingCountService;
import com.ruralareas.pendingcount.vo.PendingCountVo;
import com.ruralareas.security.CurrentUser;
import com.ruralareas.supervisornotice.entity.SupervisorNotice;
import com.ruralareas.supervisornotice.mapper.SupervisorNoticeMapper;
import com.ruralareas.supervisornotice.support.NoticeRoles;
import com.ruralareas.worklog.entity.WorkLog;
import com.ruralareas.worklog.mapper.WorkLogMapper;
import com.ruralareas.worklog.support.WorkLogRoles;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Set;
import org.springframework.stereotype.Service;

/**
 * 根据登录用户角色统计四个菜单的待处理数量。
 */
@Service
public class PendingCountServiceImpl implements PendingCountService {

    public static final String MENU_CONSTRUCTION_LOG = "constructionLog";
    public static final String MENU_SUPERVISION_LOG = "supervisionLog";
    public static final String MENU_SUPERVISOR_NOTICE = "supervisorNotice";
    public static final String MENU_NODE_APPROVAL = "nodeApproval";

    private static final Set<String> MENU_TYPES = Set.of(
        MENU_CONSTRUCTION_LOG, MENU_SUPERVISION_LOG,
        MENU_SUPERVISOR_NOTICE, MENU_NODE_APPROVAL);

    private final WorkLogMapper workLogMapper;
    private final SupervisorNoticeMapper noticeMapper;
    private final NodeApprovalMapper nodeApprovalMapper;

    public PendingCountServiceImpl(WorkLogMapper workLogMapper,
                                   SupervisorNoticeMapper noticeMapper,
                                   NodeApprovalMapper nodeApprovalMapper) {
        this.workLogMapper = workLogMapper;
        this.noticeMapper = noticeMapper;
        this.nodeApprovalMapper = nodeApprovalMapper;
    }

    @Override
    public PendingCountVo query(Long tenderId, String menuType) {
        CurrentUser.Principal user = requireUser();
        validateMenuType(menuType);
        Long scopedTenderId = scopedTenderId(user, tenderId);
        Map<String, Long> counts = new LinkedHashMap<>();
        if (menuType == null || menuType.isBlank()) {
            counts.put(MENU_CONSTRUCTION_LOG, 0L);
            counts.put(MENU_SUPERVISION_LOG, 0L);
            counts.put(MENU_SUPERVISOR_NOTICE, 0L);
            counts.put(MENU_NODE_APPROVAL, 0L);
            countAll(user, scopedTenderId, counts);
        } else {
            counts.put(menuType, countOne(user, scopedTenderId, menuType));
        }
        return new PendingCountVo(counts);
    }

    private void countAll(CurrentUser.Principal user, Long tenderId,
                          Map<String, Long> counts) {
        long roleId = user.roleId();
        if (roleId == WorkLogRoles.ROLE_OWNER) {
            counts.put(MENU_SUPERVISION_LOG, countWorkLog(
                WorkLogRoles.KIND_SUPERVISION, WorkLogRoles.STATUS_PENDING, null, tenderId));
        } else if (roleId == WorkLogRoles.ROLE_SUPERVISION) {
            counts.put(MENU_CONSTRUCTION_LOG, countWorkLog(
                WorkLogRoles.KIND_CONSTRUCTION, WorkLogRoles.STATUS_PENDING, null, tenderId));
            counts.put(MENU_SUPERVISION_LOG, countWorkLog(
                WorkLogRoles.KIND_SUPERVISION, WorkLogRoles.STATUS_REJECTED, user.userId(), tenderId));
            counts.put(MENU_SUPERVISOR_NOTICE, countNotice(
                NoticeRoles.STATUS_REPLIED, tenderId));
            counts.put(MENU_NODE_APPROVAL, countNodeApproval(
                NodeApprovalRoles.STATUS_PENDING, null, tenderId));
        } else if (roleId == WorkLogRoles.ROLE_CONSTRUCTION) {
            counts.put(MENU_CONSTRUCTION_LOG, countWorkLog(
                WorkLogRoles.KIND_CONSTRUCTION, WorkLogRoles.STATUS_REJECTED,
                user.userId(), tenderId));
            counts.put(MENU_SUPERVISOR_NOTICE, countNotice(
                NoticeRoles.STATUS_PENDING, tenderId));
            counts.put(MENU_NODE_APPROVAL, countNodeApproval(
                NodeApprovalRoles.STATUS_REJECTED, user.userId(), tenderId));
        } else if (roleId != WorkLogRoles.ROLE_ADMIN) {
            throw new BizException("无权查询待处理数量");
        }
    }

    private long countOne(CurrentUser.Principal user, Long tenderId, String menuType) {
        long roleId = user.roleId();
        if (roleId == WorkLogRoles.ROLE_OWNER) {
            if (MENU_SUPERVISION_LOG.equals(menuType)) {
                return countWorkLog(WorkLogRoles.KIND_SUPERVISION,
                    WorkLogRoles.STATUS_PENDING, null, tenderId);
            }
            return 0L;
        }
        if (roleId == WorkLogRoles.ROLE_SUPERVISION) {
            if (MENU_CONSTRUCTION_LOG.equals(menuType)) {
                return countWorkLog(WorkLogRoles.KIND_CONSTRUCTION,
                    WorkLogRoles.STATUS_PENDING, null, tenderId);
            }
            if (MENU_SUPERVISION_LOG.equals(menuType)) {
                return countWorkLog(WorkLogRoles.KIND_SUPERVISION,
                    WorkLogRoles.STATUS_REJECTED, user.userId(), tenderId);
            }
            if (MENU_SUPERVISOR_NOTICE.equals(menuType)) {
                return countNotice(NoticeRoles.STATUS_REPLIED, tenderId);
            }
            if (MENU_NODE_APPROVAL.equals(menuType)) {
                return countNodeApproval(NodeApprovalRoles.STATUS_PENDING, null, tenderId);
            }
        } else if (roleId == WorkLogRoles.ROLE_CONSTRUCTION) {
            if (MENU_CONSTRUCTION_LOG.equals(menuType)) {
                return countWorkLog(WorkLogRoles.KIND_CONSTRUCTION,
                    WorkLogRoles.STATUS_REJECTED, user.userId(), tenderId);
            }
            if (MENU_SUPERVISOR_NOTICE.equals(menuType)) {
                return countNotice(NoticeRoles.STATUS_PENDING, tenderId);
            }
            if (MENU_NODE_APPROVAL.equals(menuType)) {
                return countNodeApproval(NodeApprovalRoles.STATUS_REJECTED,
                    user.userId(), tenderId);
            }
        } else if (roleId != WorkLogRoles.ROLE_ADMIN) {
            throw new BizException("无权查询待处理数量");
        }
        return 0L;
    }

    private long countWorkLog(String kind, String status, Long reporterId, Long tenderId) {
        QueryWrapper<WorkLog> wrapper = new QueryWrapper<>();
        wrapper.eq("kind", kind).eq("status", status);
        if (reporterId != null) {
            wrapper.eq("reporter_id", reporterId);
        }
        if (tenderId != null) {
            wrapper.eq("tender_id", tenderId);
        }
        return workLogMapper.selectCount(wrapper);
    }

    private long countNotice(String status, Long tenderId) {
        QueryWrapper<SupervisorNotice> wrapper = new QueryWrapper<>();
        wrapper.eq("status", status);
        if (tenderId != null) {
            wrapper.eq("tender_id", tenderId);
        }
        return noticeMapper.selectCount(wrapper);
    }

    private long countNodeApproval(String status, Long reporterId, Long tenderId) {
        QueryWrapper<NodeApproval> wrapper = new QueryWrapper<>();
        wrapper.apply("id IN (SELECT MAX(id) FROM node_approval "
            + "WHERE is_deleted = 0 GROUP BY pro_type_id, node_key)");
        wrapper.eq("status", status);
        if (reporterId != null) {
            wrapper.eq("reporter_id", reporterId);
        }
        if (tenderId != null) {
            wrapper.eq("tender_id", tenderId);
        }
        return nodeApprovalMapper.selectCount(wrapper);
    }

    private Long scopedTenderId(CurrentUser.Principal user, Long tenderId) {
        long roleId = user.roleId();
        // 施工单位与监理均只能查看本人绑定标段，不能因未传 tenderId 退化成全量统计
        if (roleId == WorkLogRoles.ROLE_CONSTRUCTION
            || roleId == WorkLogRoles.ROLE_SUPERVISION) {
            if (user.tenderId() == null) {
                throw new BizException("当前账号未绑定标段");
            }
            if (tenderId != null && !user.tenderId().equals(tenderId)) {
                throw new BizException("无权访问该标段");
            }
            return user.tenderId();
        }
        if (roleId == WorkLogRoles.ROLE_ADMIN
            || roleId == WorkLogRoles.ROLE_OWNER) {
            return tenderId;
        }
        throw new BizException("无权查询待处理数量");
    }

    private CurrentUser.Principal requireUser() {
        CurrentUser.Principal user = CurrentUser.get();
        if (user == null) {
            throw new BizException(ApiResult.UNAUTHORIZED, "登录状态已失效，请重新登录");
        }
        if (user.roleId() == null
            || (user.roleId() != WorkLogRoles.ROLE_ADMIN
            && user.roleId() != WorkLogRoles.ROLE_OWNER
            && user.roleId() != WorkLogRoles.ROLE_CONSTRUCTION
            && user.roleId() != WorkLogRoles.ROLE_SUPERVISION)) {
            throw new BizException("无权查询待处理数量");
        }
        return user;
    }

    private void validateMenuType(String menuType) {
        if (menuType != null && !menuType.isBlank() && !MENU_TYPES.contains(menuType)) {
            throw new BizException("菜单类型不合法");
        }
    }
}
