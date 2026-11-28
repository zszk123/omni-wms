package com.ruoyi.wms.controller;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.wms.domain.WmsReceive;
import com.ruoyi.wms.domain.dto.WmsReceiveCreateRequest;
import com.ruoyi.wms.service.IWmsReceiveService;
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
 * 收货接口
 */
@RestController
@RequestMapping("/wms/receive")
public class WmsReceiveController extends BaseController {
    @Autowired
    private IWmsReceiveService receiveService;

    /**
     * 提交收货
     *
     * @param request 收货提交请求
     * @return 统一响应体，data.receiveNo为收货单号
     */
    @PreAuthorize("@ss.hasPermi('wms:receive:add')")
    @Log(title = "收货管理", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@Validated @RequestBody WmsReceiveCreateRequest request) {
        String receiveNo = receiveService.submitReceive(request, getUsername());
        return success(Collections.singletonMap("receiveNo", receiveNo));
    }

    /**
     * 分页查询收货主单
     *
     * @param query 单号、预约号、仓库和状态查询条件
     * @return 统一分页结果
     */
    @PreAuthorize("@ss.hasPermi('wms:receive:list')")
    @GetMapping("/list")
    public TableDataInfo list(WmsReceive query) {
        startPage();
        List<WmsReceive> list = receiveService.listReceive(query);
        return getDataTable(list);
    }

    /**
     * 查询收货主单及明细
     *
     * @param id 收货主键ID
     * @return 统一响应体，data为收货主单及明细
     */
    @PreAuthorize("@ss.hasPermi('wms:receive:query')")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable Long id) {
        return success(receiveService.getReceive(id));
    }
}
