package com.ruoyi.wms.controller;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.wms.domain.WmsShip;
import com.ruoyi.wms.domain.dto.WmsShipCreateRequest;
import com.ruoyi.wms.service.IWmsShipService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 发运接口
 */
@RestController
@RequestMapping("/wms/ship")
public class WmsShipController extends BaseController {
    @Autowired
    private IWmsShipService shipService;

    /**
     * 分页查询发运单
     *
     * @param query 发运单号、订单号、快递公司、运单号查询条件
     * @return 统一分页结果
     */
    @PreAuthorize("@ss.hasPermi('wms:ship:list')")
    @GetMapping("/list")
    public TableDataInfo list(WmsShip query) {
        startPage();
        List<WmsShip> list = shipService.listShips(query);
        return getDataTable(list);
    }

    /**
     * 查询发运单
     *
     * @param id 发运单ID
     * @return 统一响应体，data为发运单，不存在时为空
     */
    @PreAuthorize("@ss.hasPermi('wms:ship:query')")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable Long id) {
        return success(shipService.getShip(id));
    }

    /**
     * 提交发运
     *
     * @param request 出库单号及包裹列表
     * @return 统一响应体，data为发运单号列表及发货时间
     */
    @PreAuthorize("@ss.hasPermi('wms:ship:add')")
    @Log(title = "发运", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult create(@Validated @RequestBody WmsShipCreateRequest request) {
        return success(shipService.createShip(request, getUsername()));
    }
}
