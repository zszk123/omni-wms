package com.ruoyi.wms;

import com.ruoyi.wms.controller.WmsShipController;
import com.ruoyi.wms.domain.WmsShip;
import com.ruoyi.wms.domain.dto.WmsShipResult;
import com.ruoyi.wms.service.IWmsShipService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.context.annotation.Import;
import org.springframework.http.MediaType;
import org.springframework.test.context.bean.override.mockito.MockitoBean;

import java.util.Date;
import java.util.List;
import java.util.stream.Stream;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.when;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = WmsShipController.class)
@Import(WmsMethodSecurityTestConfig.class)
class WmsShipControllerTest extends AbstractWmsControllerTest {

    @MockitoBean
    private IWmsShipService shipService;

    @BeforeEach
    void setUpService() {
        when(shipService.getShip(any())).thenReturn(new WmsShip());
        when(shipService.listShips(any())).thenReturn(List.of(new WmsShip()));
        WmsShipResult result = new WmsShipResult();
        result.setShipNos(List.of("FY001"));
        result.setShipTime(new Date());
        when(shipService.createShip(any(), any())).thenReturn(result);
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
    void createReturnsShipNumbers() throws Exception {
        when(permissionService.hasPermi("wms:ship:add")).thenReturn(true);

        mockMvc.perform(createRequest())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.shipNos[0]").value("FY001"))
                .andExpect(jsonPath("$.data.shipTime").exists());
    }

    Stream<EndpointCase> endpointCases() {
        return Stream.of(
                new EndpointCase("提交发运", createRequest(),
                        "wms:ship:add", shipService, "createShip"),
                new EndpointCase("发运单列表", get("/wms/ship/list")
                        .param("orderNo", "CK001").param("trackingNo", "SF001")
                        .param("pageNum", "1").param("pageSize", "10")
                        .with(loginUser()), "wms:ship:list", shipService, "listShips"),
                new EndpointCase("发运单详情", get("/wms/ship/1").with(loginUser()),
                        "wms:ship:query", shipService, "getShip")
        );
    }

    private static org.springframework.test.web.servlet.RequestBuilder createRequest() {
        return post("/wms/ship").with(loginUser()).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"orderNo":"CK001","packages":[{"carrier":"顺丰","trackingNo":"SF001","weight":1.5}]}
                        """);
    }
}
