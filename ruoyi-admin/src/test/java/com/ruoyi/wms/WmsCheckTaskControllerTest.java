package com.ruoyi.wms;

import com.ruoyi.wms.controller.WmsCheckTaskController;
import com.ruoyi.wms.domain.WmsCheckTask;
import com.ruoyi.wms.domain.dto.WmsCheckResult;
import com.ruoyi.wms.service.IWmsCheckTaskService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;
import java.util.stream.Stream;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = WmsCheckTaskController.class)
@Import(WmsMethodSecurityTestConfig.class)
class WmsCheckTaskControllerTest extends AbstractWmsControllerTest {

    @MockitoBean
    private IWmsCheckTaskService checkTaskService;

    @BeforeEach
    void setUpService() {
        when(checkTaskService.getTask(any())).thenReturn(new WmsCheckTask());
        when(checkTaskService.listTasks(any())).thenReturn(List.of(new WmsCheckTask()));
        WmsCheckResult result = new WmsCheckResult();
        result.setCheckNo("FH001");
        result.setStatus(2);
        result.setOrderStatus(5);
        when(checkTaskService.submit(any(), any(), any(), any())).thenReturn(result);
    }

    @ParameterizedTest(name = "{0}：有权限可正常访问")
    @MethodSource("endpointCases")
    void endpointWithPermissionInvokesService(EndpointCase testCase) throws Exception {
        assertAllowed(testCase);
    }

    @ParameterizedTest(name = "{0}：无权限返回业务403且不调用Service")
    @MethodSource("endpointCases")
    void endpointWithoutPermissionIsBlocked(EndpointCase testCase) throws Exception {
        assertDenied(testCase);
    }

    @Test
    void submitReturnsCheckResult() throws Exception {
        when(permissionService.hasPermi("wms:check:edit")).thenReturn(true);

        mockMvc.perform(submitRequest())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.checkNo").value("FH001"))
                .andExpect(jsonPath("$.data.status").value(2))
                .andExpect(jsonPath("$.data.orderStatus").value(5));
    }

    Stream<EndpointCase> endpointCases() {
        return Stream.of(
                new EndpointCase("复核任务列表", get("/wms/check-task/list")
                        .param("orderNo", "CK001").param("status", "1")
                        .param("pageNum", "1").param("pageSize", "10")
                        .with(loginUser()), "wms:check:list", checkTaskService, "listTasks"),
                new EndpointCase("复核任务详情", get("/wms/check-task/1").with(loginUser()),
                        "wms:check:query", checkTaskService, "getTask"),
                new EndpointCase("提交复核", submitRequest(),
                        "wms:check:edit", checkTaskService, "submit")
        );
    }

    private static org.springframework.test.web.servlet.RequestBuilder submitRequest() {
        return put("/wms/check-task/FH001/submit").with(loginUser()).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"actualQty\":6}");
    }
}
