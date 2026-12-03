package com.ruoyi.wms.controller;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.wms.domain.WmsInventoryPlan;
import com.ruoyi.wms.domain.dto.WmsInventoryPlanCreateRequest;
import com.ruoyi.wms.domain.dto.WmsInventorySubmitRequest;
import com.ruoyi.wms.service.IWmsInventoryPlanService;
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
 * 盘点计划接口
 */
@RestController
@RequestMapping("/wms/inventory-plan")
public class WmsInventoryPlanController extends BaseController {
    @Autowired
    private IWmsInventoryPlanService inventoryPlanService;

    /**
     * 创建盘点计划
     *
     * @param request 仓库、盘点类型、盲盘标记和库位前缀
     * @return 统一响应体，data.planNo为盘点单号
     */
    @PreAuthorize("@ss.hasPermi('wms:inventory:add')")
    @Log(title = "盘点计划", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@Validated @RequestBody WmsInventoryPlanCreateRequest request) {
        String planNo = inventoryPlanService.createPlan(request, getUsername());
        return success(Collections.singletonMap("planNo", planNo));
    }

    /**
     * 分页查询盘点计划
     *
     * @param query 盘点单号、仓库、类型和状态查询条件
     * @return 统一分页结果
     */
    @PreAuthorize("@ss.hasPermi('wms:inventory:list')")
    @GetMapping("/list")
    public TableDataInfo list(WmsInventoryPlan query) {
        startPage();
        List<WmsInventoryPlan> list = inventoryPlanService.listPlans(query);
        return getDataTable(list);
    }

    /**
     * 查询盘点计划详情，含明细列表；盲盘计划完成前账面数量与差异数量为空
     *
     * @param id 主键ID
     * @return 统一响应体，data为盘点计划，不存在时为空
     */
    @PreAuthorize("@ss.hasPermi('wms:inventory:query')")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable Long id) {
        return success(inventoryPlanService.getPlan(id));
    }

    /**
     * 开始盘点，锁定范围内库存生成账面快照明细
     *
     * @param planNo 盘点单号
     * @return 统一响应体
     */
    @PreAuthorize("@ss.hasPermi('wms:inventory:edit')")
    @Log(title = "盘点计划", businessType = BusinessType.UPDATE)
    @PutMapping("/{planNo}/start")
    public AjaxResult start(@PathVariable String planNo) {
        inventoryPlanService.startPlan(planNo);
        return success();
    }

    /**
     * 取消盘点计划
     *
     * @param planNo 盘点单号
     * @return 统一响应体
     */
    @PreAuthorize("@ss.hasPermi('wms:inventory:edit')")
    @Log(title = "盘点计划", businessType = BusinessType.UPDATE)
    @PutMapping("/{planNo}/cancel")
    public AjaxResult cancel(@PathVariable String planNo) {
        inventoryPlanService.cancelPlan(planNo);
        return success();
    }

    /**
     * 提交盘点明细实盘结果
     *
     * @param planNo 盘点单号
     * @param detailId 明细ID
     * @param request 实盘数量与差异原因
     * @return 统一响应体
     */
    @PreAuthorize("@ss.hasPermi('wms:inventory:execute')")
    @Log(title = "盘点明细", businessType = BusinessType.UPDATE)
    @PutMapping("/{planNo}/details/{detailId}/submit")
    public AjaxResult submit(@PathVariable String planNo, @PathVariable Long detailId,
            @Validated @RequestBody WmsInventorySubmitRequest request) {
        inventoryPlanService.submitDetail(planNo, detailId, request, getUsername());
        return success();
    }

    /**
     * 按盘点明细差异调整库存
     *
     * @param planNo 盘点单号
     * @param detailId 明细ID
     * @return 统一响应体
     */
    @PreAuthorize("@ss.hasPermi('wms:inventory:adjust')")
    @Log(title = "盘点明细", businessType = BusinessType.UPDATE)
    @PutMapping("/{planNo}/details/{detailId}/adjust")
    public AjaxResult adjust(@PathVariable String planNo, @PathVariable Long detailId) {
        inventoryPlanService.adjustDetail(planNo, detailId, getUsername());
        return success();
    }

    /**
     * 完成盘点，要求全部明细已盘且差异均已处理
     *
     * @param planNo 盘点单号
     * @return 统一响应体
     */
    @PreAuthorize("@ss.hasPermi('wms:inventory:edit')")
    @Log(title = "盘点计划", businessType = BusinessType.UPDATE)
    @PutMapping("/{planNo}/finish")
    public AjaxResult finish(@PathVariable String planNo) {
        inventoryPlanService.finishPlan(planNo);
        return success();
    }
}
