package com.ruoyi.wms.controller;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.wms.domain.WmsPutawayTask;
import com.ruoyi.wms.domain.dto.WmsPutawayCompleteRequest;
import com.ruoyi.wms.service.IWmsPutawayService;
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
 * 上架任务接口
 */
@RestController
@RequestMapping("/wms/putaway")
public class WmsPutawayController extends BaseController {
    @Autowired
    private IWmsPutawayService putawayService;

    /**
     * 分页查询上架任务
     *
     * @param query 任务号、来源单号、物料和状态查询条件
     * @return 统一分页结果
     */
    @PreAuthorize("@ss.hasPermi('wms:putaway:list')")
    @GetMapping("/list")
    public TableDataInfo list(WmsPutawayTask query) {
        startPage();
        List<WmsPutawayTask> list = putawayService.listTasks(query);
        return getDataTable(list);
    }

    /**
     * 查询上架任务
     *
     * @param id 上架任务ID
     * @return 统一响应体，data为上架任务，不存在时为空
     */
    @PreAuthorize("@ss.hasPermi('wms:putaway:query')")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable Long id) {
        return success(putawayService.getTask(id));
    }

    /**
     * 领取上架任务
     *
     * @param taskNo 上架任务号
     * @return 统一响应体，data为任务号和状态
     */
    @PreAuthorize("@ss.hasPermi('wms:putaway:edit')")
    @Log(title = "上架任务", businessType = BusinessType.UPDATE)
    @PutMapping("/{taskNo}/claim")
    public AjaxResult claim(@PathVariable String taskNo) {
        return success(putawayService.claim(taskNo, getUsername()));
    }

    /**
     * 完成上架并增加库存
     *
     * @param taskNo 上架任务号
     * @param request 实际上架库位
     * @return 统一响应体，data为任务号和来源单状态
     */
    @PreAuthorize("@ss.hasPermi('wms:putaway:edit')")
    @Log(title = "上架任务", businessType = BusinessType.UPDATE)
    @PutMapping("/{taskNo}/complete")
    public AjaxResult complete(@PathVariable String taskNo,
            @Validated @RequestBody WmsPutawayCompleteRequest request) {
        return success(putawayService.complete(taskNo, request.getActualLoc(), getUsername()));
    }
}
