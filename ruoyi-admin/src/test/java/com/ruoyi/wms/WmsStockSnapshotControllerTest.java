package com.ruoyi.wms;

import com.ruoyi.wms.controller.WmsStockSnapshotController;
import com.ruoyi.wms.domain.WmsStockSnapshot;
import com.ruoyi.wms.service.IWmsStockSnapshotService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.RequestBuilder;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import java.time.LocalDate;
import java.util.List;
import java.util.stream.Stream;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = WmsStockSnapshotController.class)
@Import(WmsMethodSecurityTestConfig.class)
class WmsStockSnapshotControllerTest extends AbstractWmsControllerTest {

    @MockitoBean
    private IWmsStockSnapshotService stockSnapshotService;

    @BeforeEach
    void setUpService() {
        when(stockSnapshotService.selectStockSnapshotById(any())).thenReturn(new WmsStockSnapshot());
        when(stockSnapshotService.selectStockSnapshotList(any())).thenReturn(List.of(new WmsStockSnapshot()));
        when(stockSnapshotService.generateSnapshot(any())).thenReturn(5);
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
    void generateWithoutDateUsesToday() throws Exception {
        when(permissionService.hasPermi("wms:snapshot:add")).thenReturn(true);

        mockMvc.perform(generateRequest(null))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").value(5));

        verify(stockSnapshotService).generateSnapshot(null);
    }

    @Test
    void generateWithDateBindsLocalDate() throws Exception {
        when(permissionService.hasPermi("wms:snapshot:add")).thenReturn(true);

        mockMvc.perform(generateRequest("2026-12-02"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data").value(5));

        verify(stockSnapshotService).generateSnapshot(LocalDate.of(2026, 12, 2));
    }

    Stream<EndpointCase> endpointCases() {
        return Stream.of(
                new EndpointCase("生成当天快照", generateRequest(null),
                        "wms:snapshot:add", stockSnapshotService, "generateSnapshot"),
                new EndpointCase("快照列表", get("/wms/stock-snapshot/list")
                        .param("snapshotDate", "2026-12-02").param("warehouseId", "1")
                        .param("pageNum", "1").param("pageSize", "10")
                        .with(loginUser()), "wms:snapshot:list", stockSnapshotService,
                        "selectStockSnapshotList"),
                new EndpointCase("快照详情", get("/wms/stock-snapshot/1").with(loginUser()),
                        "wms:snapshot:query", stockSnapshotService, "selectStockSnapshotById")
        );
    }

    private static RequestBuilder generateRequest(String snapshotDate) {
        MockHttpServletRequestBuilder builder = post("/wms/stock-snapshot/generate")
                .with(loginUser()).with(csrf());
        if (snapshotDate != null) {
            builder.param("snapshotDate", snapshotDate);
        }
        return builder;
    }
}
