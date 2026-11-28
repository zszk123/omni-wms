package com.ruoyi.wms;

import com.ruoyi.wms.controller.WmsStockController;
import com.ruoyi.wms.domain.WmsStock;
import com.ruoyi.wms.domain.WmsStockLog;
import com.ruoyi.wms.service.IWmsStockService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.List;
import java.util.stream.Stream;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;

@WebMvcTest(controllers = WmsStockController.class)
@Import(WmsMethodSecurityTestConfig.class)
class WmsStockControllerTest extends AbstractWmsControllerTest {

    @MockitoBean
    private IWmsStockService stockService;

    @BeforeEach
    void setUpService() {
        when(stockService.selectStockList(any())).thenReturn(List.of(new WmsStock()));
        when(stockService.selectStockById(any())).thenReturn(new WmsStock());
        when(stockService.selectStockLogList(any())).thenReturn(List.of(new WmsStockLog()));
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

    Stream<EndpointCase> endpointCases() {
        return Stream.of(
                new EndpointCase("库存列表", get("/wms/stock/list").with(loginUser()),
                        "wms:stock:list", stockService, "selectStockList"),
                new EndpointCase("库存详情", get("/wms/stock/1").with(loginUser()),
                        "wms:stock:query", stockService, "selectStockById"),
                new EndpointCase("库存流水列表", get("/wms/stock/log/list").with(loginUser()),
                        "wms:stock:log", stockService, "selectStockLogList")
        );
    }
}
