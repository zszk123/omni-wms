package com.ruoyi.wms.controller;

import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.wms.domain.WmsStock;
import com.ruoyi.wms.domain.WmsStockLog;
import com.ruoyi.wms.service.IWmsStockService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 库存查询接口
 */
@RestController
@RequestMapping("/wms/stock")
public class WmsStockController extends BaseController {
    @Autowired
    private IWmsStockService stockService;

    /**
     * 分页查询库存列表
     *
     * @param stock 库存查询条件
     * @return 统一分页结果
     */
    @PreAuthorize("@ss.hasPermi('wms:stock:list')")
    @GetMapping("/list")
    public TableDataInfo list(WmsStock stock) {
        startPage();
        List<WmsStock> list = stockService.selectStockList(stock);
        return getDataTable(list);
    }

    /**
     * 查询库存详情
     *
     * @param id 库存ID
     * @return 统一响应体，data为库存对象
     */
    @PreAuthorize("@ss.hasPermi('wms:stock:query')")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable Long id) {
        return success(stockService.selectStockById(id));
    }

    /**
     * 分页查询库存流水列表
     *
     * @param stockLog 流水查询条件
     * @return 统一分页结果
     */
    @PreAuthorize("@ss.hasPermi('wms:stock:log')")
    @GetMapping("/log/list")
    public TableDataInfo logList(WmsStockLog stockLog) {
        startPage();
        List<WmsStockLog> list = stockService.selectStockLogList(stockLog);
        return getDataTable(list);
    }
}
