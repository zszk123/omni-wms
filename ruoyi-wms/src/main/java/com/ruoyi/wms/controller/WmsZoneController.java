package com.ruoyi.wms.controller;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.wms.domain.WmsZone;
import com.ruoyi.wms.service.IWmsZoneService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/wms/zone")
public class WmsZoneController extends BaseController {
    @Autowired private IWmsZoneService zoneService;

    @PreAuthorize("@ss.hasPermi('wms:zone:list')")
    @GetMapping("/list")
    public TableDataInfo list(WmsZone zone) {
        startPage();
        List<WmsZone> list = zoneService.selectZoneList(zone);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('wms:zone:query')")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable Long id) {
        return success(zoneService.selectZoneById(id));
    }

    @PreAuthorize("@ss.hasPermi('wms:zone:add')")
    @Log(title = "库区", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@Validated @RequestBody WmsZone zone) {
        return toAjax(zoneService.insertZone(zone));
    }

    @PreAuthorize("@ss.hasPermi('wms:zone:edit')")
    @Log(title = "库区", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@Validated @RequestBody WmsZone zone) {
        return toAjax(zoneService.updateZone(zone));
    }

    @PreAuthorize("@ss.hasPermi('wms:zone:remove')")
    @Log(title = "库区", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids) {
        return toAjax(zoneService.deleteZoneByIds(ids));
    }
}
