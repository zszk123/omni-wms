package com.ruoyi.wms;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.wms.controller.WmsInventoryPlanController;
import com.ruoyi.wms.domain.WmsInventoryPlan;
import com.ruoyi.wms.service.IWmsInventoryPlanService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.RequestBuilder;

import java.util.List;
import java.util.stream.Stream;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = WmsInventoryPlanController.class)
@Import(WmsMethodSecurityTestConfig.class)
class WmsInventoryPlanControllerTest extends AbstractWmsControllerTest {

    @MockitoBean
    private IWmsInventoryPlanService inventoryPlanService;

    @BeforeEach
    void setUpService() {
        when(inventoryPlanService.getPlan(any())).thenReturn(new WmsInventoryPlan());
        when(inventoryPlanService.listPlans(any())).thenReturn(List.of(new WmsInventoryPlan()));
        when(inventoryPlanService.createPlan(any(), any())).thenReturn("PD001");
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
    void createReturnsPlanNumber() throws Exception {
        when(permissionService.hasPermi("wms:inventory:add")).thenReturn(true);

        mockMvc.perform(createRequest())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.planNo").value("PD001"));

        verify(inventoryPlanService).createPlan(any(), eq("wms-test"));
    }

    @Test
    void submitPassesPlanNoDetailIdAndBodyToService() throws Exception {
        when(permissionService.hasPermi("wms:inventory:execute")).thenReturn(true);

        mockMvc.perform(put("/wms/inventory-plan/PD001/details/10/submit").with(loginUser()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"actualQty\":3,\"reason\":\"破损\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200));

        verify(inventoryPlanService).submitDetail(eq("PD001"), eq(10L), any(), eq("wms-test"));
    }

    @Test
    void serviceExceptionIsReturnedAsBusinessError() throws Exception {
        when(permissionService.hasPermi("wms:inventory:edit")).thenReturn(true);
        doThrow(new ServiceException("盘点范围内无库存")).when(inventoryPlanService).startPlan("PD001");

        mockMvc.perform(put("/wms/inventory-plan/PD001/start").with(loginUser()).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(500))
                .andExpect(jsonPath("$.msg").value("盘点范围内无库存"));
    }

    Stream<EndpointCase> endpointCases() {
        return Stream.of(
                new EndpointCase("创建盘点计划", createRequest(),
                        "wms:inventory:add", inventoryPlanService, "createPlan"),
                new EndpointCase("盘点计划列表", get("/wms/inventory-plan/list")
                        .param("planNo", "PD").param("status", "2")
                        .param("pageNum", "1").param("pageSize", "10")
                        .with(loginUser()), "wms:inventory:list", inventoryPlanService, "listPlans"),
                new EndpointCase("盘点计划详情", get("/wms/inventory-plan/1").with(loginUser()),
                        "wms:inventory:query", inventoryPlanService, "getPlan"),
                new EndpointCase("开始盘点", put("/wms/inventory-plan/PD001/start").with(loginUser()).with(csrf()),
                        "wms:inventory:edit", inventoryPlanService, "startPlan"),
                new EndpointCase("取消盘点", put("/wms/inventory-plan/PD001/cancel").with(loginUser()).with(csrf()),
                        "wms:inventory:edit", inventoryPlanService, "cancelPlan"),
                new EndpointCase("提交实盘", put("/wms/inventory-plan/PD001/details/10/submit")
                        .with(loginUser()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"actualQty\":3,\"reason\":\"破损\"}"),
                        "wms:inventory:execute", inventoryPlanService, "submitDetail"),
                new EndpointCase("差异调整", put("/wms/inventory-plan/PD001/details/10/adjust")
                        .with(loginUser()).with(csrf()),
                        "wms:inventory:adjust", inventoryPlanService, "adjustDetail"),
                new EndpointCase("完成盘点", put("/wms/inventory-plan/PD001/finish").with(loginUser()).with(csrf()),
                        "wms:inventory:edit", inventoryPlanService, "finishPlan")
        );
    }

    private static RequestBuilder createRequest() {
        return post("/wms/inventory-plan").with(loginUser()).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"warehouseId\":1,\"planType\":2,\"blindFlag\":1,\"scopePrefix\":\"WH01-A\"}");
    }
}
