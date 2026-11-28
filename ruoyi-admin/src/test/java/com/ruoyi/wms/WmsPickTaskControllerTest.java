package com.ruoyi.wms;

import com.ruoyi.wms.controller.WmsPickTaskController;
import com.ruoyi.wms.domain.WmsPickTask;
import com.ruoyi.wms.domain.dto.WmsPickResult;
import com.ruoyi.wms.service.IWmsPickTaskService;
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

@WebMvcTest(controllers = WmsPickTaskController.class)
@Import(WmsMethodSecurityTestConfig.class)
class WmsPickTaskControllerTest extends AbstractWmsControllerTest {

    @MockitoBean
    private IWmsPickTaskService pickTaskService;

    @BeforeEach
    void setUpService() {
        when(pickTaskService.getTask(any())).thenReturn(new WmsPickTask());
        when(pickTaskService.listTasks(any())).thenReturn(List.of(new WmsPickTask()));
        WmsPickResult result = new WmsPickResult();
        result.setTaskNo("JH001");
        result.setOrderStatus(3);
        when(pickTaskService.start(any(), any())).thenReturn(result);
        when(pickTaskService.complete(any(), any(), any())).thenReturn(result);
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
    void startReturnsOrderStatus() throws Exception {
        when(permissionService.hasPermi("wms:pick:edit")).thenReturn(true);

        mockMvc.perform(put("/wms/pick-task/JH001/start").with(loginUser()).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.taskNo").value("JH001"))
                .andExpect(jsonPath("$.data.orderStatus").value(3));
    }

    Stream<EndpointCase> endpointCases() {
        return Stream.of(
                new EndpointCase("拣货任务列表", get("/wms/pick-task/list")
                        .param("orderNo", "CK001").param("status", "1")
                        .param("pageNum", "1").param("pageSize", "10")
                        .with(loginUser()), "wms:pick:list", pickTaskService, "listTasks"),
                new EndpointCase("拣货任务详情", get("/wms/pick-task/1").with(loginUser()),
                        "wms:pick:query", pickTaskService, "getTask"),
                new EndpointCase("开始拣货", put("/wms/pick-task/JH001/start")
                        .with(loginUser()).with(csrf()), "wms:pick:edit", pickTaskService, "start"),
                new EndpointCase("完成拣货", completeRequest(),
                        "wms:pick:edit", pickTaskService, "complete")
        );
    }

    private static org.springframework.test.web.servlet.RequestBuilder completeRequest() {
        return put("/wms/pick-task/JH001/complete").with(loginUser()).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"pickedQty\":6}");
    }
}
