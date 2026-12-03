package com.ruoyi.wms.controller;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.wms.domain.WmsStockMove;
import com.ruoyi.wms.domain.dto.WmsStockMoveCreateRequest;
import com.ruoyi.wms.service.IWmsStockMoveService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.Collections;
import java.util.List;

/**
 * 库存移库接口
 */
@RestController
@RequestMapping("/wms/stock-move")
public class WmsStockMoveController extends BaseController {
    @Autowired
    private IWmsStockMoveService stockMoveService;

    /**
     * 创建并立即执行移库
     *
     * @param request 仓库、SKU、批次、原库位、目标库位和数量
     * @return 统一响应体，data.moveNo为移库单号
     */
    @PreAuthorize("@ss.hasPermi('wms:move:add')")
    @Log(title = "库存移库", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@Validated @RequestBody WmsStockMoveCreateRequest request) {
        String moveNo = stockMoveService.createMove(request, getUsername());
        return success(Collections.singletonMap("moveNo", moveNo));
    }

    /**
     * 分页查询移库记录
     *
     * @param query 移库单号、仓库、物料、批次和库位查询条件
     * @return 统一分页结果
     */
    @PreAuthorize("@ss.hasPermi('wms:move:list')")
    @GetMapping("/list")
    public TableDataInfo list(WmsStockMove query) {
        startPage();
        List<WmsStockMove> list = stockMoveService.listMoves(query);
        return getDataTable(list);
    }

    /**
     * 查询移库记录详情
     *
     * @param id 主键ID
     * @return 统一响应体，data为移库记录，不存在时为空
     */
    @PreAuthorize("@ss.hasPermi('wms:move:query')")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable Long id) {
        return success(stockMoveService.getMove(id));
    }
}
