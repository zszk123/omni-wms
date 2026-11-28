package com.ruoyi.wms;

import com.ruoyi.wms.controller.WmsAsnController;
import com.ruoyi.wms.domain.WmsAsn;
import com.ruoyi.wms.service.IWmsAsnService;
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
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = WmsAsnController.class)
@Import(WmsMethodSecurityTestConfig.class)
class WmsAsnControllerTest extends AbstractWmsControllerTest {

    @MockitoBean
    private IWmsAsnService asnService;

    @BeforeEach
    void setUpService() {
        when(asnService.createAsn(any(), any())).thenReturn("YY001");
        when(asnService.getAsn(any())).thenReturn(new WmsAsn());
        when(asnService.listAsn(any())).thenReturn(List.of(new WmsAsn()));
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
    void createReturnsGeneratedAsnNo() throws Exception {
        when(permissionService.hasPermi("wms:asn:add")).thenReturn(true);

        mockMvc.perform(createRequest())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.asnNo").value("YY001"));
    }

    Stream<EndpointCase> endpointCases() {
        return Stream.of(
                new EndpointCase("预约创建", createRequest(),
                        "wms:asn:add", asnService, "createAsn"),
                new EndpointCase("预约列表", get("/wms/asn/list").with(loginUser()),
                        "wms:asn:list", asnService, "listAsn"),
                new EndpointCase("预约详情", get("/wms/asn/1").with(loginUser()),
                        "wms:asn:query", asnService, "getAsn")
        );
    }

    private static org.springframework.test.web.servlet.RequestBuilder createRequest() {
        return post("/wms/asn").with(loginUser()).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(validAsnJson());
    }

    private static String validAsnJson() {
        return """
                {"warehouseId":1,"details":[{"itemId":10,"expectQty":5,"batchNo":"B01"}]}
                """;
    }
}
