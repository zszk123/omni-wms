package com.ruoyi.wms;

import com.ruoyi.wms.controller.WmsReceiveController;
import com.ruoyi.wms.domain.WmsReceive;
import com.ruoyi.wms.service.IWmsReceiveService;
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

@WebMvcTest(controllers = WmsReceiveController.class)
@Import(WmsMethodSecurityTestConfig.class)
class WmsReceiveControllerTest extends AbstractWmsControllerTest {

    @MockitoBean
    private IWmsReceiveService receiveService;

    @BeforeEach
    void setUpService() {
        when(receiveService.submitReceive(any(), any())).thenReturn("SH001");
        when(receiveService.getReceive(any())).thenReturn(new WmsReceive());
        when(receiveService.listReceive(any())).thenReturn(List.of(new WmsReceive()));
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
    void createReturnsGeneratedReceiveNo() throws Exception {
        when(permissionService.hasPermi("wms:receive:add")).thenReturn(true);

        mockMvc.perform(createRequest())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.receiveNo").value("SH001"));
    }

    Stream<EndpointCase> endpointCases() {
        return Stream.of(
                new EndpointCase("收货提交", createRequest(),
                        "wms:receive:add", receiveService, "submitReceive"),
                new EndpointCase("收货列表", get("/wms/receive/list").with(loginUser()),
                        "wms:receive:list", receiveService, "listReceive"),
                new EndpointCase("收货详情", get("/wms/receive/1").with(loginUser()),
                        "wms:receive:query", receiveService, "getReceive")
        );
    }

    private static org.springframework.test.web.servlet.RequestBuilder createRequest() {
        return post("/wms/receive").with(loginUser()).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(validReceiveJson());
    }

    private static String validReceiveJson() {
        return """
                {"asnNo":"YY001","details":[{"asnDetailId":1,"receivedQty":5}]}
                """;
    }
}
