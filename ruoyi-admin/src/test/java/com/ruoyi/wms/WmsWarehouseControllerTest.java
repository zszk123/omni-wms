package com.ruoyi.wms;

import com.ruoyi.wms.controller.WmsWarehouseController;
import com.ruoyi.wms.domain.WmsWarehouse;
import com.ruoyi.wms.service.IWmsWarehouseService;
import org.junit.jupiter.api.BeforeEach;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;

@WebMvcTest(controllers = WmsWarehouseController.class)
@Import(WmsMethodSecurityTestConfig.class)
class WmsWarehouseControllerTest extends AbstractWmsControllerTest {
    @MockitoBean private IWmsWarehouseService warehouseService;

    @BeforeEach
    void setUpService() {
        when(warehouseService.selectWarehouseList(any())).thenReturn(List.of(new WmsWarehouse()));
        when(warehouseService.selectWarehouseTree()).thenReturn(List.of());
        when(warehouseService.selectWarehouseById(any())).thenReturn(new WmsWarehouse());
        when(warehouseService.insertWarehouse(any())).thenReturn(1);
        when(warehouseService.updateWarehouse(any())).thenReturn(1);
        when(warehouseService.deleteWarehouseByIds(any())).thenReturn(1);
    }

    @ParameterizedTest(name = "{0}：有权限可正常访问")
    @MethodSource("endpointCases")
    void endpointWithPermissionInvokesService(EndpointCase testCase) throws Exception { assertAllowed(testCase); }

    @ParameterizedTest(name = "{0}：无权限返回业务403且不调用Service")
    @MethodSource("endpointCases")
    void endpointWithoutPermissionIsBlocked(EndpointCase testCase) throws Exception { assertDenied(testCase); }

    Stream<EndpointCase> endpointCases() {
        String json = "{\"id\":1,\"warehouseCode\":\"WH01\",\"warehouseName\":\"一号仓库\",\"status\":1}";
        return Stream.of(
                new EndpointCase("仓库列表", get("/wms/warehouse/list").with(loginUser()), "wms:warehouse:list", warehouseService, "selectWarehouseList"),
                new EndpointCase("仓库三级树", get("/wms/warehouse/tree").with(loginUser()), "wms:warehouse:list", warehouseService, "selectWarehouseTree"),
                new EndpointCase("仓库详情", get("/wms/warehouse/1").with(loginUser()), "wms:warehouse:query", warehouseService, "selectWarehouseById"),
                new EndpointCase("仓库新增", post("/wms/warehouse").with(loginUser()).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json), "wms:warehouse:add", warehouseService, "insertWarehouse"),
                new EndpointCase("仓库修改", put("/wms/warehouse").with(loginUser()).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json), "wms:warehouse:edit", warehouseService, "updateWarehouse"),
                new EndpointCase("仓库删除", delete("/wms/warehouse/1,2").with(loginUser()).with(csrf()), "wms:warehouse:remove", warehouseService, "deleteWarehouseByIds")
        );
    }
}
