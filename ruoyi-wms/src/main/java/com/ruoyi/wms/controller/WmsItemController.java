package com.ruoyi.wms.controller;

import com.ruoyi.common.annotation.Log;
import com.ruoyi.common.core.controller.BaseController;
import com.ruoyi.common.core.domain.AjaxResult;
import com.ruoyi.common.core.page.TableDataInfo;
import com.ruoyi.common.enums.BusinessType;
import com.ruoyi.wms.domain.WmsItem;
import com.ruoyi.wms.service.IWmsItemService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.*;
import java.util.List;

/**
 * 商品SKU接口
 */
@RestController
@RequestMapping("/wms/item")
public class WmsItemController extends BaseController {
    @Autowired
    private IWmsItemService itemService;

    @PreAuthorize("@ss.hasPermi('wms:item:list')")
    @GetMapping("/list")
    public TableDataInfo list(WmsItem item) {
        startPage();
        List<WmsItem> list = itemService.selectItemList(item);
        return getDataTable(list);
    }

    @PreAuthorize("@ss.hasPermi('wms:item:query')")
    @GetMapping("/{id}")
    public AjaxResult getInfo(@PathVariable Long id) {
        return success(itemService.selectItemById(id));
    }

    @PreAuthorize("@ss.hasPermi('wms:item:add')")
    @Log(title = "商品SKU", businessType = BusinessType.INSERT)
    @PostMapping
    public AjaxResult add(@Validated @RequestBody WmsItem item) {
        return toAjax(itemService.insertItem(item));
    }

    @PreAuthorize("@ss.hasPermi('wms:item:edit')")
    @Log(title = "商品SKU", businessType = BusinessType.UPDATE)
    @PutMapping
    public AjaxResult edit(@Validated @RequestBody WmsItem item) {
        return toAjax(itemService.updateItem(item));
    }

    @PreAuthorize("@ss.hasPermi('wms:item:remove')")
    @Log(title = "商品SKU", businessType = BusinessType.DELETE)
    @DeleteMapping("/{ids}")
    public AjaxResult remove(@PathVariable Long[] ids) {
        return toAjax(itemService.deleteItemByIds(ids));
    }
}
