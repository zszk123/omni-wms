package com.ruoyi.wms.controller;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.wms.domain.WmsQcRecord;
import com.ruoyi.wms.domain.dto.WmsQcResult;
import com.ruoyi.wms.domain.dto.WmsQcSubmitRequest;
import com.ruoyi.wms.service.IWmsQcService;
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
 * 质检接口
 */
@RestController
@RequestMapping("/wms/qc")
public class WmsQcController extends BaseController {
    @Autowired
    private IWmsQcService qcService;

    /**
     * 提交整张收货单的质检结果
     *
     * @param request 质检提交请求
     * @return 统一响应体，data包含qcNos和taskNos
     */
    @PreAuthorize("@ss.hasPermi('wms:qc:add')")
    @Log(title = "质检管理", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@Validated @RequestBody WmsQcSubmitRequest request) {
        WmsQcResult result = qcService.submitQc(request, getUsername());
        return success(result);
    }

    /**
     * 分页查询质检记录
     *
     * @param query 质检单号、收货单号和物料查询条件
     * @return 统一分页结果
     */
    @PreAuthorize("@ss.hasPermi('wms:qc:list')")
    @GetMapping("/list")
    public TableDataInfo list(WmsQcRecord query) {
        startPage();
        List<WmsQcRecord> list = qcService.listQc(query);
        return getDataTable(list);
    }

    /**
     * 查询质检记录
     *
     * @param id 质检记录ID
     * @return 统一响应体，data为质检记录，不存在时为空
     */
    @PreAuthorize("@ss.hasPermi('wms:qc:query')")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable Long id) {
        return success(qcService.getQc(id));
    }
}
