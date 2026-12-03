package com.ruoyi.wms.controller;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.wms.domain.WmsStockSnapshot;
import com.ruoyi.wms.service.IWmsStockSnapshotService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.format.annotation.DateTimeFormat;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

import java.time.LocalDate;
import java.util.List;

/**
 * 库存快照接口
 */
@RestController
@RequestMapping("/wms/stock-snapshot")
public class WmsStockSnapshotController extends BaseController {
    @Autowired
    private IWmsStockSnapshotService stockSnapshotService;

    /**
     * 分页查询库存快照列表
     *
     * @param query 快照日期、仓库、物料、批次和库位查询条件
     * @return 统一分页结果
     */
    @PreAuthorize("@ss.hasPermi('wms:snapshot:list')")
    @GetMapping("/list")
    public TableDataInfo list(WmsStockSnapshot query) {
        startPage();
        List<WmsStockSnapshot> list = stockSnapshotService.selectStockSnapshotList(query);
        return getDataTable(list);
    }

    /**
     * 查询库存快照详情
     *
     * @param id 库存快照ID
     * @return 统一响应体，data为库存快照对象，不存在时为空
     */
    @PreAuthorize("@ss.hasPermi('wms:snapshot:query')")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable Long id) {
        return success(stockSnapshotService.selectStockSnapshotById(id));
    }

    /**
     * 根据当前库存生成当天快照，同日重复生成时覆盖库存数量
     *
     * @param snapshotDate 快照日期，格式yyyy-MM-dd，为空时默认当天，仅允许传入当天
     * @return 统一响应体，data为当天库存快照记录总数
     */
    @PreAuthorize("@ss.hasPermi('wms:snapshot:add')")
    @Log(title = "库存快照", businessType = BusinessType.INSERT)
    @PostMapping("/generate")
    public AjaxResult generate(
            @RequestParam(required = false) @DateTimeFormat(iso = DateTimeFormat.ISO.DATE) LocalDate snapshotDate) {
        return success(stockSnapshotService.generateSnapshot(snapshotDate));
    }
}
