package com.ruoyi.wms.controller;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.wms.domain.WmsPickTask;
import com.ruoyi.wms.domain.dto.WmsPickCompleteRequest;
import com.ruoyi.wms.service.IWmsPickTaskService;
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
 * 拣货任务接口
 */
@RestController
@RequestMapping("/wms/pick-task")
public class WmsPickTaskController extends BaseController {
    @Autowired
    private IWmsPickTaskService pickTaskService;

    /**
     * 分页查询拣货任务
     *
     * @param query 任务号、波次号、出库单号、物料、拣货人和状态查询条件
     * @return 统一分页结果
     */
    @PreAuthorize("@ss.hasPermi('wms:pick:list')")
    @GetMapping("/list")
    public TableDataInfo list(WmsPickTask query) {
        startPage();
        List<WmsPickTask> list = pickTaskService.listTasks(query);
        return getDataTable(list);
    }

    /**
     * 查询拣货任务
     *
     * @param id 拣货任务ID
     * @return 统一响应体，data为拣货任务，不存在时为空
     */
    @PreAuthorize("@ss.hasPermi('wms:pick:query')")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable Long id) {
        return success(pickTaskService.getTask(id));
    }

    /**
     * 开始拣货
     *
     * @param taskNo 拣货任务号
     * @return 统一响应体，data为任务号和出库单状态
     */
    @PreAuthorize("@ss.hasPermi('wms:pick:edit')")
    @Log(title = "拣货任务", businessType = BusinessType.UPDATE)
    @PutMapping("/{taskNo}/start")
    public AjaxResult start(@PathVariable String taskNo) {
        return success(pickTaskService.start(taskNo, getUsername()));
    }

    /**
     * 完成拣货
     *
     * @param taskNo 拣货任务号
     * @param request 实拣数量
     * @return 统一响应体，data为任务号、出库单状态及复核单号
     */
    @PreAuthorize("@ss.hasPermi('wms:pick:edit')")
    @Log(title = "拣货任务", businessType = BusinessType.UPDATE)
    @PutMapping("/{taskNo}/complete")
    public AjaxResult complete(@PathVariable String taskNo,
            @Validated @RequestBody WmsPickCompleteRequest request) {
        return success(pickTaskService.complete(taskNo, request.getPickedQty(), getUsername()));
    }
}
