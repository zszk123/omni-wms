package com.ruoyi.wms.controller;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.wms.domain.WmsCheckTask;
import com.ruoyi.wms.domain.dto.WmsCheckSubmitRequest;
import com.ruoyi.wms.service.IWmsCheckTaskService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

import java.util.List;

/**
 * 复核任务接口
 */
@RestController
@RequestMapping("/wms/check-task")
public class WmsCheckTaskController extends BaseController {
    @Autowired
    private IWmsCheckTaskService checkTaskService;

    /**
     * 分页查询复核任务
     *
     * @param query 复核单号、订单号、复核人和状态查询条件
     * @return 统一分页结果
     */
    @PreAuthorize("@ss.hasPermi('wms:check:list')")
    @GetMapping("/list")
    public TableDataInfo list(WmsCheckTask query) {
        startPage();
        List<WmsCheckTask> list = checkTaskService.listTasks(query);
        return getDataTable(list);
    }

    /**
     * 查询复核任务
     *
     * @param id 复核任务ID
     * @return 统一响应体，data为复核任务，不存在时为空
     */
    @PreAuthorize("@ss.hasPermi('wms:check:query')")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable Long id) {
        return success(checkTaskService.getTask(id));
    }

    /**
     * 提交复核结果
     *
     * @param checkNo 复核单号
     * @param request 实复核数量及异常说明
     * @return 统一响应体，data为复核单号、复核状态及出库单状态
     */
    @PreAuthorize("@ss.hasPermi('wms:check:edit')")
    @Log(title = "复核任务", businessType = BusinessType.UPDATE)
    @PutMapping("/{checkNo}/submit")
    public AjaxResult submit(@PathVariable String checkNo,
            @Validated @RequestBody WmsCheckSubmitRequest request) {
        return success(checkTaskService.submit(checkNo, request.getActualQty(),
                request.getRemark(), getUsername()));
    }
}
