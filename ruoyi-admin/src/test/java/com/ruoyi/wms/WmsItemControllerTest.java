package com.ruoyi.wms;

import com.ruoyi.wms.controller.WmsItemController;
import com.ruoyi.wms.domain.WmsItem;
import com.ruoyi.wms.service.IWmsItemService;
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

@WebMvcTest(controllers = WmsItemController.class)
@Import(WmsMethodSecurityTestConfig.class)
class WmsItemControllerTest extends AbstractWmsControllerTest {

    @MockitoBean
    private IWmsItemService itemService;

    @BeforeEach
    void setUpService() {
        when(itemService.selectItemList(any())).thenReturn(List.of(new WmsItem()));
        when(itemService.selectItemById(any())).thenReturn(new WmsItem());
        when(itemService.insertItem(any())).thenReturn(1);
        when(itemService.updateItem(any())).thenReturn(1);
        when(itemService.deleteItemByIds(any())).thenReturn(1);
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

    Stream<EndpointCase> endpointCases() {
        return Stream.of(
                new EndpointCase("物料列表", get("/wms/item/list").with(loginUser()),
                        "wms:item:list", itemService, "selectItemList"),
                new EndpointCase("物料详情", get("/wms/item/1").with(loginUser()),
                        "wms:item:query", itemService, "selectItemById"),
                new EndpointCase("物料新增", post("/wms/item").with(loginUser()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(validItemJson()),
                        "wms:item:add", itemService, "insertItem"),
                new EndpointCase("物料修改", put("/wms/item").with(loginUser()).with(csrf())
                        .contentType(MediaType.APPLICATION_JSON).content(validItemJson()),
                        "wms:item:edit", itemService, "updateItem"),
                new EndpointCase("物料删除", delete("/wms/item/1,2").with(loginUser()).with(csrf()),
                        "wms:item:remove", itemService, "deleteItemByIds")
        );
    }

    static String validItemJson() {
        return """
                {"id":1,"itemCode":"A001-BLK-M","itemName":"基础款T恤 黑 M","styleCode":"A001",
                 "color":"BLK","size":"M","status":1}
                """;
    }
}
