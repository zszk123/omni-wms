package com.ruoyi.wms.controller;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.wms.domain.WmsAsn;
import com.ruoyi.wms.domain.dto.WmsAsnCreateRequest;
import com.ruoyi.wms.service.IWmsAsnService;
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
 * 到货预约接口
 */
@RestController
@RequestMapping("/wms/asn")
public class WmsAsnController extends BaseController {
    @Autowired
    private IWmsAsnService asnService;

    /**
     * 创建到货预约
     *
     * @param request 预约创建请求
     * @return 统一响应体，data.asnNo为预约单号
     */
    @PreAuthorize("@ss.hasPermi('wms:asn:add')")
    @Log(title = "到货预约", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@Validated @RequestBody WmsAsnCreateRequest request) {
        String asnNo = asnService.createAsn(request, getUsername());
        return success(Collections.singletonMap("asnNo", asnNo));
    }

    /**
     * 分页查询预约主单
     *
     * @param query 单号、供应商、仓库和状态查询条件
     * @return 统一分页结果
     */
    @PreAuthorize("@ss.hasPermi('wms:asn:list')")
    @GetMapping("/list")
    public TableDataInfo list(WmsAsn query) {
        startPage();
        List<WmsAsn> list = asnService.listAsn(query);
        return getDataTable(list);
    }

    /**
     * 查询预约主单及明细
     *
     * @param id 预约主键ID
     * @return 统一响应体，data为预约主单及明细
     */
    @PreAuthorize("@ss.hasPermi('wms:asn:query')")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable Long id) {
        return success(asnService.getAsn(id));
    }
}
