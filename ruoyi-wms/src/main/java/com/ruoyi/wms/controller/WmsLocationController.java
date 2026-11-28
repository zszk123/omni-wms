package com.ruoyi.wms.controller;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.wms.domain.WmsLocation;
import com.ruoyi.wms.service.IWmsLocationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import java.util.List;

@RestController
@RequestMapping("/wms/location")
public class WmsLocationController extends BaseController {
    @Autowired private IWmsLocationService locationService;

    @PreAuthorize("@ss.hasPermi('wms:location:list')")
    @GetMapping("/list")
    public TableDataInfo list(WmsLocation location) {
        startPage();
        List<WmsLocation> list = locationService.selectLocationList(location);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('wms:location:query')")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable Long id) {
        return success(locationService.selectLocationById(id));
    }

    @PreAuthorize("@ss.hasPermi('wms:location:add')")
    @Log(title = "库位", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@Validated @RequestBody WmsLocation location) {
        return toAjax(locationService.insertLocation(location));
    }

    @PreAuthorize("@ss.hasPermi('wms:location:edit')")
    @Log(title = "库位", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@Validated @RequestBody WmsLocation location) {
        return toAjax(locationService.updateLocation(location));
    }

    @PreAuthorize("@ss.hasPermi('wms:location:edit')")
    @Log(title = "库位状态", businessType = BusinessType.UPDATE)
    @PutMapping("/{id}/status/{status}")
    public AjaxResult changeStatus(@PathVariable Long id, @PathVariable Integer status) {
        return toAjax(locationService.changeLocationStatus(id, status));
    }

    @PreAuthorize("@ss.hasPermi('wms:location:remove')")
    @Log(title = "库位", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids) {
        return toAjax(locationService.deleteLocationByIds(ids));
    }
}
