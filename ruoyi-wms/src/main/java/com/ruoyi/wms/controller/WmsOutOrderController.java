package com.ruoyi.wms.controller;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.wms.domain.WmsOutOrder;
import com.ruoyi.wms.domain.dto.WmsOutOrderCreateRequest;
import com.ruoyi.wms.service.IWmsOutOrderService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.List;

/**
 * 出库单接口
 */
@RestController
@RequestMapping("/wms/out-order")
public class WmsOutOrderController extends BaseController {
    @Autowired
    private IWmsOutOrderService outOrderService;

    /**
     * 创建出库单
     *
     * @param request 出库单创建请求
     * @return 统一响应体，data.orderNo为出库单号
     */
    @PreAuthorize("@ss.hasPermi('wms:out:add')")
    @Log(title = "出库单", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@Validated @RequestBody WmsOutOrderCreateRequest request) {
        String orderNo = outOrderService.createOrder(request, getUsername());
        return success(Collections.singletonMap("orderNo", orderNo));
    }

    /**
     * 分页查询出库单
     *
     * @param query 出库单号、平台订单号、仓库、状态和缺货标记查询条件
     * @return 统一分页结果
     */
    @PreAuthorize("@ss.hasPermi('wms:out:list')")
    @GetMapping("/list")
    public TableDataInfo list(WmsOutOrder query) {
        startPage();
        List<WmsOutOrder> list = outOrderService.listOrders(query);
        return getDataTable(list);
    }

    /**
     * 查询出库单及明细、拣货任务
     *
     * @param id 出库单ID
     * @return 统一响应体，data为出库单，不存在时为空
     */
    @PreAuthorize("@ss.hasPermi('wms:out:query')")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable Long id) {
        return success(outOrderService.getOrder(id));
    }

    /**
     * 整单库存分配
     *
     * @param orderNo 出库单号
     * @return 统一响应体，成功返回拣货任务，缺货返回缺货明细
     */
    @PreAuthorize("@ss.hasPermi('wms:out:edit')")
    @Log(title = "出库单", businessType = BusinessType.UPDATE)
    @PostMapping("/{orderNo}/allocate")
    public AjaxResult allocate(@PathVariable String orderNo) {
        return success(outOrderService.allocate(orderNo));
    }

    /**
     * 发货前取消订单并释放库存
     *
     * @param orderNo 出库单号
     * @return 统一响应体，data.orderNo和状态7
     */
    @PreAuthorize("@ss.hasPermi('wms:out:edit')")
    @Log(title = "出库单", businessType = BusinessType.UPDATE)
    @PutMapping("/{orderNo}/cancel")
    public AjaxResult cancel(@PathVariable String orderNo) {
        outOrderService.cancel(orderNo);
        return success(Collections.singletonMap("orderNo", orderNo));
    }
}
