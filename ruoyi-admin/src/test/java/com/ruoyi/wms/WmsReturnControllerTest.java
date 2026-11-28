package com.ruoyi.wms;

import com.ruoyi.wms.controller.WmsReturnController;
import com.ruoyi.wms.domain.WmsReturnIn;
import com.ruoyi.wms.domain.dto.WmsReturnInspectResult;
import com.ruoyi.wms.service.IWmsReturnService;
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

@WebMvcTest(controllers = WmsReturnController.class)
@Import(WmsMethodSecurityTestConfig.class)
class WmsReturnControllerTest extends AbstractWmsControllerTest {

    @MockitoBean
    private IWmsReturnService returnService;

    @BeforeEach
    void setUpService() {
        when(returnService.getReturn(any())).thenReturn(new WmsReturnIn());
        when(returnService.listReturns(any())).thenReturn(List.of(new WmsReturnIn()));
        when(returnService.createReturns(any(), any())).thenReturn(List.of("TH001"));
        WmsReturnInspectResult inspectResult = new WmsReturnInspectResult();
        inspectResult.setReturnNo("TH001");
        inspectResult.setTaskNo("SJ001");
        inspectResult.setStatus(2);
        when(returnService.inspect(any(), any())).thenReturn(inspectResult);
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
    void createReturnsGeneratedReturnNumbers() throws Exception {
        when(permissionService.hasPermi("wms:return:add")).thenReturn(true);

        mockMvc.perform(createRequest())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.returnNos[0]").value("TH001"));
    }

    @Test
    void inspectReturnsPutawayTaskNumber() throws Exception {
        when(permissionService.hasPermi("wms:return:edit")).thenReturn(true);

        mockMvc.perform(inspectRequest())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.data.taskNo").value("SJ001"));
    }

    Stream<EndpointCase> endpointCases() {
        return Stream.of(
                new EndpointCase("退货签收", createRequest(),
                        "wms:return:add", returnService, "createReturns"),
                new EndpointCase("退货单列表", get("/wms/return-in/list")
                        .param("trackingNo", "TRACK001").param("status", "1")
                        .param("pageNum", "1").param("pageSize", "10")
                        .with(loginUser()), "wms:return:list", returnService, "listReturns"),
                new EndpointCase("退货单详情", get("/wms/return-in/1").with(loginUser()),
                        "wms:return:query", returnService, "getReturn"),
                new EndpointCase("退货验货", inspectRequest(),
                        "wms:return:edit", returnService, "inspect")
        );
    }

    private static org.springframework.test.web.servlet.RequestBuilder createRequest() {
        return post("/wms/return-in").with(loginUser()).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("""
                        {"trackingNo":"TRACK001","warehouseId":1,"sourceOrder":"CK001",
                         "items":[{"itemId":2,"qty":4,"batchNo":"B1","returnReason":"尺码不符"}]}
                        """);
    }

    private static org.springframework.test.web.servlet.RequestBuilder inspectRequest() {
        return put("/wms/return-in/TH001/inspect").with(loginUser()).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"grade\":1,\"remark\":\"可再售\"}");
    }
}
