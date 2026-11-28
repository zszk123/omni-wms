package com.ruoyi.wms.controller;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.wms.domain.WmsReturnIn;
import com.ruoyi.wms.domain.dto.WmsReturnCreateRequest;
import com.ruoyi.wms.domain.dto.WmsReturnInspectRequest;
import com.ruoyi.wms.service.IWmsReturnService;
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
 * 退货入库接口
 */
@RestController
@RequestMapping("/wms/return-in")
public class WmsReturnController extends BaseController {
    @Autowired
    private IWmsReturnService returnService;

    /**
     * 签收退货包裹并按 SKU 生成退货单
     *
     * @param request 退货创建请求
     * @return 统一响应体，data.returnNos为生成的退货单号列表
     */
    @PreAuthorize("@ss.hasPermi('wms:return:add')")
    @Log(title = "退货入库", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@Validated @RequestBody WmsReturnCreateRequest request) {
        List<String> returnNos = returnService.createReturns(request, getUsername());
        return success(Collections.singletonMap("returnNos", returnNos));
    }

    /**
     * 分页查询退货单
     *
     * @param query 退货单号、运单号、仓库和状态查询条件
     * @return 统一分页结果
     */
    @PreAuthorize("@ss.hasPermi('wms:return:list')")
    @GetMapping("/list")
    public TableDataInfo list(WmsReturnIn query) {
        startPage();
        List<WmsReturnIn> list = returnService.listReturns(query);
        return getDataTable(list);
    }

    /**
     * 查询退货单
     *
     * @param id 退货单ID
     * @return 统一响应体，data为退货单，不存在时为空
     */
    @PreAuthorize("@ss.hasPermi('wms:return:query')")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable Long id) {
        return success(returnService.getReturn(id));
    }

    /**
     * 退货验货
     *
     * @param returnNo 退货单号
     * @param request 验货等级和备注
     * @return 统一响应体，data为退货单状态及可再售时的上架任务号
     */
    @PreAuthorize("@ss.hasPermi('wms:return:edit')")
    @Log(title = "退货入库", businessType = BusinessType.UPDATE)
    @PutMapping("/{returnNo}/inspect")
    public AjaxResult inspect(@PathVariable String returnNo,
            @Validated @RequestBody WmsReturnInspectRequest request) {
        return success(returnService.inspect(returnNo, request));
    }
}
