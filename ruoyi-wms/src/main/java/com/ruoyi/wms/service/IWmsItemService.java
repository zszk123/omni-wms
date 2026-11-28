package com.ruoyi.wms.service;

import com.ruoyi.wms.domain.WmsItem;
import java.util.List;

/**
 * 商品SKU服务层
 */
public interface IWmsItemService {
    WmsItem selectItemById(Long id);
    List<WmsItem> selectItemList(WmsItem item);
    int insertItem(WmsItem item);
    int updateItem(WmsItem item);
    int deleteItemById(Long id);
    int deleteItemByIds(Long[] ids);
}
