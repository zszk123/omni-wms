package com.ruoyi.wms;

import com.ruoyi.wms.controller.WmsStockMoveController;
import com.ruoyi.wms.domain.WmsStockMove;
import com.ruoyi.wms.service.IWmsStockMoveService;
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
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = WmsStockMoveController.class)
@Import(WmsMethodSecurityTestConfig.class)
class WmsStockMoveControllerTest extends AbstractWmsControllerTest {

    @MockitoBean
    private IWmsStockMoveService stockMoveService;

    @BeforeEach
    void setUpService() {
        when(stockMoveService.getMove(any())).thenReturn(new WmsStockMove());
        when(stockMoveService.listMoves(any())).thenReturn(List.of(new WmsStockMove()));
        when(stockMoveService.createMove(any(), any())).thenReturn("YK001");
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
    void createReturnsMoveNumberWithOperator() throws Exception {
        when(permissionService.hasPermi("wms:move:add")).thenReturn(true);

        mockMvc.perform(createRequest())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.moveNo").value("YK001"));

        verify(stockMoveService).createMove(any(), eq("wms-test"));
    }

    @Test
    void createRejectsZeroQtyBeforeCallingService() throws Exception {
        when(permissionService.hasPermi("wms:move:add")).thenReturn(true);

        mockMvc.perform(post("/wms/stock-move").with(loginUser()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"warehouseId\":1,\"itemId\":2,\"fromLocation\":\"A\",\"toLocation\":\"B\",\"qty\":0}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(500));
    }

    Stream<EndpointCase> endpointCases() {
        return Stream.of(
                new EndpointCase("创建移库", createRequest(),
                        "wms:move:add", stockMoveService, "createMove"),
                new EndpointCase("移库列表", get("/wms/stock-move/list")
                        .param("moveNo", "YK001").param("warehouseId", "1")
                        .param("pageNum", "1").param("pageSize", "10")
                        .with(loginUser()), "wms:move:list", stockMoveService, "listMoves"),
                new EndpointCase("移库详情", get("/wms/stock-move/1").with(loginUser()),
                        "wms:move:query", stockMoveService, "getMove")
        );
    }

    private static RequestBuilder createRequest() {
        return post("/wms/stock-move").with(loginUser()).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"warehouseId\":1,\"itemId\":2,\"fromLocation\":\"WH01-A-001\","
                        + "\"toLocation\":\"WH01-A-002\",\"qty\":2}");
    }
}
