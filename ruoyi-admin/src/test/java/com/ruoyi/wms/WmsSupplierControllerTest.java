package com.ruoyi.wms;

import com.ruoyi.wms.controller.WmsSupplierController;
import com.ruoyi.wms.domain.WmsSupplier;
import com.ruoyi.wms.service.IWmsSupplierService;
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

@WebMvcTest(controllers = WmsSupplierController.class)
@Import(WmsMethodSecurityTestConfig.class)
class WmsSupplierControllerTest extends AbstractWmsControllerTest {
    @MockitoBean private IWmsSupplierService supplierService;

    @BeforeEach
    void setUpService() {
        when(supplierService.selectSupplierList(any())).thenReturn(List.of(new WmsSupplier()));
        when(supplierService.selectSupplierById(any())).thenReturn(new WmsSupplier());
        when(supplierService.insertSupplier(any())).thenReturn(1);
        when(supplierService.updateSupplier(any())).thenReturn(1);
        when(supplierService.deleteSupplierByIds(any())).thenReturn(1);
    }

    @ParameterizedTest(name = "{0}：有权限可正常访问")
    @MethodSource("endpointCases")
    void endpointWithPermissionInvokesService(EndpointCase testCase) throws Exception { assertAllowed(testCase); }

    @ParameterizedTest(name = "{0}：无权限返回业务403且不调用Service")
    @MethodSource("endpointCases")
    void endpointWithoutPermissionIsBlocked(EndpointCase testCase) throws Exception { assertDenied(testCase); }

    Stream<EndpointCase> endpointCases() {
        String json = "{\"id\":1,\"supplierCode\":\"SP001\",\"supplierName\":\"示例服装厂\",\"status\":1}";
        return Stream.of(
                new EndpointCase("供应商列表", get("/wms/supplier/list").with(loginUser()), "wms:supplier:list", supplierService, "selectSupplierList"),
                new EndpointCase("供应商详情", get("/wms/supplier/1").with(loginUser()), "wms:supplier:query", supplierService, "selectSupplierById"),
                new EndpointCase("供应商新增", post("/wms/supplier").with(loginUser()).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json), "wms:supplier:add", supplierService, "insertSupplier"),
                new EndpointCase("供应商修改", put("/wms/supplier").with(loginUser()).with(csrf()).contentType(MediaType.APPLICATION_JSON).content(json), "wms:supplier:edit", supplierService, "updateSupplier"),
                new EndpointCase("供应商删除", delete("/wms/supplier/1,2").with(loginUser()).with(csrf()), "wms:supplier:remove", supplierService, "deleteSupplierByIds")
        );
    }
}
