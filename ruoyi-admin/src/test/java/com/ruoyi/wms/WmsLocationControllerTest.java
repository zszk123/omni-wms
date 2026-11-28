package com.ruoyi.wms;

import com.ruoyi.wms.controller.WmsLocationController;
import com.ruoyi.wms.domain.WmsLocation;
import com.ruoyi.wms.service.IWmsLocationService;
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

@WebMvcTest(controllers = WmsLocationController.class)
@Import(WmsMethodSecurityTestConfig.class)
class WmsLocationControllerTest extends AbstractWmsControllerTest {
    @MockitoBean private IWmsLocationService locationService;

    @BeforeEach
    void setUpService() {
        when(locationService.selectLocationList(any())).thenReturn(List.of(new WmsLocation()));
        when(locationService.selectLocationById(any())).thenReturn(new WmsLocation());
        when(locationService.insertLocation(any())).thenReturn(1);
        when(locationService.updateLocation(any())).thenReturn(1);
        when(locationService.deleteLocationByIds(any())).thenReturn(1);
        when(locationService.changeLocationStatus(any(), any())).thenReturn(1);
    }

    @ParameterizedTest(name = "{0}：有权限可正常访问")
    @MethodSource("endpointCases")
    void endpointWithPermissionInvokesService(EndpointCase testCase) throws Exception { assertAllowed(testCase); }

    @ParameterizedTest(name = "{0}：无权限返回业务403且不调用Service")
    @MethodSource("endpointCases")
    void endpointWithoutPermissionIsBlocked(EndpointCase testCase) throws Exception { assertDenied(testCase); }

    Stream<EndpointCase> endpointCases() {
        String json = "{\"id\":3,\"locationCode\":\"WH01-A-001\",\"warehouseId\":1,\"zoneId\":2,\"status\":1}";
        return Stream.of(
                new EndpointCase("库位列表", get("/wms/location/list").with(loginUser()), "wms:location:list", locationService, "selectLocationList"),
                new EndpointCase("库位详情", get("/wms/location/3").with(loginUser()), "wms:location:query", locationService, "selectLocationById"),
                new EndpointCase("库位新增", post("/wms/location").with(loginUser()).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json), "wms:location:add", locationService, "insertLocation"),
                new EndpointCase("库位修改", put("/wms/location").with(loginUser()).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json), "wms:location:edit", locationService, "updateLocation"),
                new EndpointCase("库位状态修改", put("/wms/location/3/status/0").with(loginUser()).with(csrf()), "wms:location:edit", locationService, "changeLocationStatus"),
                new EndpointCase("库位删除", delete("/wms/location/3,4").with(loginUser()).with(csrf()), "wms:location:remove", locationService, "deleteLocationByIds")
        );
    }
}
