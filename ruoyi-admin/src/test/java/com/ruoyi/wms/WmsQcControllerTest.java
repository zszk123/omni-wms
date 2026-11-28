package com.ruoyi.wms;

import com.ruoyi.wms.controller.WmsQcController;
import com.ruoyi.wms.domain.WmsQcRecord;
import com.ruoyi.wms.domain.dto.WmsQcResult;
import com.ruoyi.wms.service.IWmsQcService;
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

@WebMvcTest(controllers = WmsQcController.class)
@Import(WmsMethodSecurityTestConfig.class)
class WmsQcControllerTest extends AbstractWmsControllerTest {

    @MockitoBean
    private IWmsQcService qcService;

    @BeforeEach
    void setUpService() {
        WmsQcResult result = new WmsQcResult();
        result.setQcNos(List.of("QC001"));
        result.setTaskNos(List.of("SJ001"));
        when(qcService.submitQc(any(), any())).thenReturn(result);
        when(qcService.getQc(any())).thenReturn(new WmsQcRecord());
        when(qcService.listQc(any())).thenReturn(List.of(new WmsQcRecord()));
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
    void createReturnsGeneratedQcAndTaskNumbers() throws Exception {
        when(permissionService.hasPermi("wms:qc:add")).thenReturn(true);

        mockMvc.perform(createRequest())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.qcNos[0]").value("QC001"))
                .andExpect(jsonPath("$.data.taskNos[0]").value("SJ001"));
    }

    Stream<EndpointCase> endpointCases() {
        return Stream.of(
                new EndpointCase("质检提交", createRequest(),
                        "wms:qc:add", qcService, "submitQc"),
                new EndpointCase("质检列表", get("/wms/qc/list")
                        .param("qcNo", "QC001")
                        .param("receiveNo", "SH001")
                        .param("itemId", "2")
                        .param("pageNum", "1")
                        .param("pageSize", "10")
                        .with(loginUser()), "wms:qc:list", qcService, "listQc"),
                new EndpointCase("质检详情", get("/wms/qc/1").with(loginUser()),
                        "wms:qc:query", qcService, "getQc")
        );
    }

    private static org.springframework.test.web.servlet.RequestBuilder createRequest() {
        return post("/wms/qc").with(loginUser()).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(validQcJson());
    }

    private static String validQcJson() {
        return """
                {"receiveNo":"SH001","records":[{"receiveDetailId":10,"qualifiedQty":5,"unqualifiedQty":0}]}
                """;
    }
}
