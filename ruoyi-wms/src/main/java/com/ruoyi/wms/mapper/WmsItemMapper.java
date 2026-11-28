package com.ruoyi.wms.mapper;

import com.ruoyi.wms.domain.WmsItem;
import org.apache.ibatis.annotations.Param;
import java.util.List;

/**
 * 商品SKU数据层
 */
public interface WmsItemMapper {
    WmsItem selectItemById(Long id);
    List<WmsItem> selectItemList(WmsItem item);
    int insertItem(WmsItem item);
    int updateItem(WmsItem item);
    int deleteItemById(Long id);
    int deleteItemByIds(Long[] ids);
    int countItemCode(@Param("itemCode") String itemCode, @Param("excludeId") Long excludeId);
}
