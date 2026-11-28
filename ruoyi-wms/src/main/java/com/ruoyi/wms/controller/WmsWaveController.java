package com.ruoyi.wms.controller;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.wms.domain.WmsWave;
import com.ruoyi.wms.domain.dto.WmsWaveCreateRequest;
import com.ruoyi.wms.service.IWmsWaveService;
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
 * 波次接口
 */
@RestController
@RequestMapping("/wms/wave")
public class WmsWaveController extends BaseController {
    @Autowired
    private IWmsWaveService waveService;

    /**
     * 创建波次
     *
     * @param request 仓库和出库单号列表
     * @return 统一响应体，data.waveNo为波次号
     */
    @PreAuthorize("@ss.hasPermi('wms:wave:add')")
    @Log(title = "波次", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@Validated @RequestBody WmsWaveCreateRequest request) {
        String waveNo = waveService.createWave(request, getUsername());
        return success(Collections.singletonMap("waveNo", waveNo));
    }

    /**
     * 分页查询波次
     *
     * @param query 波次号、仓库和状态查询条件
     * @return 统一分页结果
     */
    @PreAuthorize("@ss.hasPermi('wms:wave:list')")
    @GetMapping("/list")
    public TableDataInfo list(WmsWave query) {
        startPage();
        List<WmsWave> list = waveService.listWaves(query);
        return getDataTable(list);
    }

    /**
     * 查询波次及拣货任务
     *
     * @param id 波次ID
     * @return 统一响应体，data为波次，不存在时为空
     */
    @PreAuthorize("@ss.hasPermi('wms:wave:query')")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable Long id) {
        return success(waveService.getWave(id));
    }
}
