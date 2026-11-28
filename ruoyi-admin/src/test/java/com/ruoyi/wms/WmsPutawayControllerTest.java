package com.ruoyi.wms;

import com.ruoyi.wms.controller.WmsPutawayController;
import com.ruoyi.wms.domain.WmsPutawayTask;
import com.ruoyi.wms.domain.dto.WmsPutawayResult;
import com.ruoyi.wms.service.IWmsPutawayService;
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
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@WebMvcTest(controllers = WmsPutawayController.class)
@Import(WmsMethodSecurityTestConfig.class)
class WmsPutawayControllerTest extends AbstractWmsControllerTest {

    @MockitoBean
    private IWmsPutawayService putawayService;

    @BeforeEach
    void setUpService() {
        WmsPutawayResult result = new WmsPutawayResult();
        result.setTaskNo("SJ001");
        result.setStatus(2);
        when(putawayService.getTask(any())).thenReturn(new WmsPutawayTask());
        when(putawayService.listTasks(any())).thenReturn(List.of(new WmsPutawayTask()));
        when(putawayService.claim(any(), any())).thenReturn(result);
        when(putawayService.complete(any(), any(), any())).thenReturn(result);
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
    void completeReturnsTaskNumber() throws Exception {
        when(permissionService.hasPermi("wms:putaway:edit")).thenReturn(true);

        mockMvc.perform(completeRequest())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.taskNo").value("SJ001"));
    }

    Stream<EndpointCase> endpointCases() {
        return Stream.of(
                new EndpointCase("上架任务列表", get("/wms/putaway/list")
                        .param("sourceNo", "SH001").param("status", "1")
                        .param("pageNum", "1").param("pageSize", "10")
                        .with(loginUser()), "wms:putaway:list", putawayService, "listTasks"),
                new EndpointCase("上架任务详情", get("/wms/putaway/1").with(loginUser()),
                        "wms:putaway:query", putawayService, "getTask"),
                new EndpointCase("领取上架任务", put("/wms/putaway/SJ001/claim")
                        .with(loginUser()).with(csrf()),
                        "wms:putaway:edit", putawayService, "claim"),
                new EndpointCase("完成上架任务", completeRequest(),
                        "wms:putaway:edit", putawayService, "complete")
        );
    }

    private static org.springframework.test.web.servlet.RequestBuilder completeRequest() {
        return put("/wms/putaway/SJ001/complete").with(loginUser()).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content("{\"actualLoc\":\"A-01-01\"}");
    }
}
