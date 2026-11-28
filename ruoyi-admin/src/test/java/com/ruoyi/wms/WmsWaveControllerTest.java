package com.ruoyi.wms;

import com.ruoyi.wms.controller.WmsWaveController;
import com.ruoyi.wms.domain.WmsWave;
import com.ruoyi.wms.service.IWmsWaveService;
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

@WebMvcTest(controllers = WmsWaveController.class)
@Import(WmsMethodSecurityTestConfig.class)
class WmsWaveControllerTest extends AbstractWmsControllerTest {

    @MockitoBean
    private IWmsWaveService waveService;

    @BeforeEach
    void setUpService() {
        when(waveService.getWave(any())).thenReturn(new WmsWave());
        when(waveService.listWaves(any())).thenReturn(List.of(new WmsWave()));
        when(waveService.createWave(any(), any())).thenReturn("BC001");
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
    void createReturnsWaveNumber() throws Exception {
        when(permissionService.hasPermi("wms:wave:add")).thenReturn(true);

        mockMvc.perform(createRequest())
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.waveNo").value("BC001"));
    }

    Stream<EndpointCase> endpointCases() {
        return Stream.of(
                new EndpointCase("创建波次", createRequest(),
                        "wms:wave:add", waveService, "createWave"),
                new EndpointCase("波次列表", get("/wms/wave/list")
                        .param("waveNo", "BC001").param("status", "1")
                        .param("pageNum", "1").param("pageSize", "10")
                        .with(loginUser()), "wms:wave:list", waveService, "listWaves"),
                new EndpointCase("波次详情", get("/wms/wave/1").with(loginUser()),
                        "wms:wave:query", waveService, "getWave")
        );
    }

    private static org.springframework.test.web.servlet.RequestBuilder createRequest() {
        return post("/wms/wave").with(loginUser()).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"warehouseId\":1,\"orderNos\":[\"CK001\"]}");
    }
}
