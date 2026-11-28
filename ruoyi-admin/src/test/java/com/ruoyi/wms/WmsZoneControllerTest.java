package com.ruoyi.wms;

import com.ruoyi.wms.controller.WmsZoneController;
import com.ruoyi.wms.domain.WmsZone;
import com.ruoyi.wms.service.IWmsZoneService;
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

@WebMvcTest(controllers = WmsZoneController.class)
@Import(WmsMethodSecurityTestConfig.class)
class WmsZoneControllerTest extends AbstractWmsControllerTest {
    @MockitoBean private IWmsZoneService zoneService;

    @BeforeEach
    void setUpService() {
        when(zoneService.selectZoneList(any())).thenReturn(List.of(new WmsZone()));
        when(zoneService.selectZoneById(any())).thenReturn(new WmsZone());
        when(zoneService.insertZone(any())).thenReturn(1);
        when(zoneService.updateZone(any())).thenReturn(1);
        when(zoneService.deleteZoneByIds(any())).thenReturn(1);
    }

    @ParameterizedTest(name = "{0}：有权限可正常访问")
    @MethodSource("endpointCases")
    void endpointWithPermissionInvokesService(EndpointCase testCase) throws Exception { assertAllowed(testCase); }

    @ParameterizedTest(name = "{0}：无权限返回业务403且不调用Service")
    @MethodSource("endpointCases")
    void endpointWithoutPermissionIsBlocked(EndpointCase testCase) throws Exception { assertDenied(testCase); }

    Stream<EndpointCase> endpointCases() {
        String json = "{\"id\":2,\"zoneCode\":\"WH01-A\",\"zoneName\":\"存储区\",\"warehouseId\":1,\"zoneType\":1,\"status\":1}";
        return Stream.of(
                new EndpointCase("库区列表", get("/wms/zone/list").with(loginUser()), "wms:zone:list", zoneService, "selectZoneList"),
                new EndpointCase("库区详情", get("/wms/zone/2").with(loginUser()), "wms:zone:query", zoneService, "selectZoneById"),
                new EndpointCase("库区新增", post("/wms/zone").with(loginUser()).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json), "wms:zone:add", zoneService, "insertZone"),
                new EndpointCase("库区修改", put("/wms/zone").with(loginUser()).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json), "wms:zone:edit", zoneService, "updateZone"),
                new EndpointCase("库区删除", delete("/wms/zone/2,3").with(loginUser()).with(csrf()), "wms:zone:remove", zoneService, "deleteZoneByIds")
        );
    }
}
