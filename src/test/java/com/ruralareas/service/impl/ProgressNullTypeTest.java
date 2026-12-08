package com.ruralareas.service.impl;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.ruralareas.entity.Project;
import com.ruralareas.entity.ProjectType;
import com.ruralareas.entity.Tender;
import com.ruralareas.mapper.ProjectMapper;
import com.ruralareas.mapper.ProjectProcessMapper;
import com.ruralareas.mapper.ProjectTypeMapper;
import com.ruralareas.mapper.TenderMapper;
import com.ruralareas.security.CurrentUser;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

/**
 * 进度列表的 type 过滤回归测试。
 *
 * <p>MyBatis-Plus 的 {@code eq(condition, column, value)} 中 value 会先于方法调用求值，
 * 旧写法 {@code type.trim()} 在 condition=false 时依然抛 NPE。这里覆盖不传 type 与传 type 两条路径。
 *
 * @author AI-Generated
 */
@ExtendWith(MockitoExtension.class)
class ProgressNullTypeTest {

    @Mock
    private ProjectTypeMapper projectTypeMapper;
    @Mock
    private ProjectProcessMapper processMapper;
    @Mock
    private ProjectMapper projectMapper;
    @Mock
    private TenderMapper tenderMapper;
    @InjectMocks
    private ProgressServiceImpl service;

    @BeforeEach
    void setUp() {
        CurrentUser.set(new CurrentUser.Principal(1L, "tester", 1L, null, null));
        Project project = new Project();
        project.setId(2L);
        project.setProjectName("测试项目区");
        Tender tender = new Tender();
        tender.setId(5L);
        tender.setProjectId(2L);
        tender.setTenderName("测试标段");
        when(projectMapper.selectById(2L)).thenReturn(project);
        when(tenderMapper.selectById(5L)).thenReturn(tender);
        when(projectTypeMapper.selectList(any())).thenReturn(List.of());
    }

    @AfterEach
    void tearDown() {
        CurrentUser.clear();
    }

    /** 对应 /api/progress/getTenderProgressList?projectId=2&tenderId=5（不带 type） */
    @Test
    void nullTypeShouldNotThrowAndShouldNotFilter() {
        assertDoesNotThrow(() -> assertTrue(service.tenderProgress(2L, 5L, null).isEmpty()));

        String sql = rendered(captureWrapper());
        assertTrue(sql.contains("tender_id"));
        assertFalse(sql.contains("type ="), sql);
    }

    /** 传 type 时仍要归一化大写并参与 SQL 过滤 */
    @Test
    void knownTypeShouldBeNormalizedAndFiltered() {
        assertDoesNotThrow(() -> assertTrue(service.tenderProgress(2L, 5L, " road ").isEmpty()));

        String sql = rendered(captureWrapper());
        assertTrue(sql.contains("type = ROAD"), sql);
    }

    private QueryWrapper<ProjectType> captureWrapper() {
        @SuppressWarnings("unchecked")
        ArgumentCaptor<QueryWrapper<ProjectType>> captor = ArgumentCaptor.forClass(QueryWrapper.class);
        verify(projectTypeMapper).selectList(captor.capture());
        return captor.getValue();
    }

    /** 把 MyBatis-Plus 占位符替换成实际值，便于断言生成的 SQL 条件。 */
    private static String rendered(QueryWrapper<ProjectType> wrapper) {
        String sql = wrapper.getCustomSqlSegment();
        for (Map.Entry<String, Object> entry : wrapper.getParamNameValuePairs().entrySet()) {
            sql = sql.replace("#{ew.paramNameValuePairs." + entry.getKey() + "}", String.valueOf(entry.getValue()));
        }
        return sql;
    }
}
