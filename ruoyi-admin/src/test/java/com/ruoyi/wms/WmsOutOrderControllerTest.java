package com.ruoyi.wms;

import com.ruoyi.wms.controller.WmsOutOrderController;
import com.ruoyi.wms.domain.WmsOutOrder;
import com.ruoyi.wms.domain.dto.WmsOutAllocateResult;
import com.ruoyi.wms.service.IWmsOutOrderService;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = WmsOutOrderController.class)
@Import(WmsMethodSecurityTestConfig.class)
class WmsOutOrderControllerTest extends AbstractWmsControllerTest {

    @MockitoBean
    private IWmsOutOrderService outOrderService;

    @BeforeEach
    void setUpService() {
        when(outOrderService.getOrder(any())).thenReturn(new WmsOutOrder());
        when(outOrderService.listOrders(any())).thenReturn(List.of(new WmsOutOrder()));
        when(outOrderService.createOrder(any(), any())).thenReturn("CK001");
        WmsOutAllocateResult allocateResult = new WmsOutAllocateResult();
        allocateResult.setSuccess(true);
        allocateResult.setOrderNo("CK001");
        allocateResult.setStatus(2);
        when(outOrderService.allocate(any())).thenReturn(allocateResult);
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
    void createReturnsOrderNumber() throws Exception {
        when(permissionService.hasPermi("wms:out:add")).thenReturn(true);

        mockMvc.perform(createRequest())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.orderNo").value("CK001"));
    }

    @Test
    void allocateReturnsAllocationResult() throws Exception {
        when(permissionService.hasPermi("wms:out:edit")).thenReturn(true);

        mockMvc.perform(post("/wms/out-order/CK001/allocate").with(loginUser()).with(csrf()))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.success").value(true))
                .andExpect(jsonPath("$.data.status").value(2));
    }

    Stream<EndpointCase> endpointCases() {
        return Stream.of(
                new EndpointCase("创建出库单", createRequest(),
                        "wms:out:add", outOrderService, "createOrder"),
                new EndpointCase("出库单列表", get("/wms/out-order/list")
                        .param("orderNo", "CK001").param("status", "1")
                        .param("pageNum", "1").param("pageSize", "10")
                        .with(loginUser()), "wms:out:list", outOrderService, "listOrders"),
                new EndpointCase("出库单详情", get("/wms/out-order/1").with(loginUser()),
                        "wms:out:query", outOrderService, "getOrder"),
                new EndpointCase("库存分配", post("/wms/out-order/CK001/allocate")
                        .with(loginUser()).with(csrf()), "wms:out:edit", outOrderService, "allocate"),
                new EndpointCase("取消出库单", put("/wms/out-order/CK001/cancel")
                        .with(loginUser()).with(csrf()), "wms:out:edit", outOrderService, "cancel")
        );
    }

    private static org.springframework.test.web.servlet.RequestBuilder createRequest() {
        return post("/wms/out-order").with(loginUser()).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"warehouseId":1,"receiverName":"张三","receiverPhone":"13800000000",
                         "receiverAddress":"上海市","details":[{"itemId":2,"orderQty":6,"batchNo":"B1"}]}
                        """);
    }
}
