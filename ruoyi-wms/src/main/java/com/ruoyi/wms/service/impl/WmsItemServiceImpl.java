package com.ruoyi.wms.service.impl;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.wms.domain.WmsItem;
import com.ruoyi.wms.mapper.WmsItemMapper;
import com.ruoyi.wms.service.IWmsItemService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;

/**
 * 商品SKU服务实现
 */
@Service
public class WmsItemServiceImpl implements IWmsItemService {
    @Autowired
    private WmsItemMapper itemMapper;

    @Override
    public WmsItem selectItemById(Long id) {
        return itemMapper.selectItemById(id);
    }

    @Override
    public List<WmsItem> selectItemList(WmsItem item) {
        return itemMapper.selectItemList(item);
    }

    @Override
    public int insertItem(WmsItem item) {
        checkItemCodeUnique(item.getItemCode(), null);
        return itemMapper.insertItem(item);
    }

    @Override
    public int updateItem(WmsItem item) {
        checkItemCodeUnique(item.getItemCode(), item.getId());
        return itemMapper.updateItem(item);
    }

    @Override
    public int deleteItemById(Long id) {
        return itemMapper.deleteItemById(id);
    }

    @Override
    public int deleteItemByIds(Long[] ids) {
        return itemMapper.deleteItemByIds(ids);
    }

    private void checkItemCodeUnique(String itemCode, Long excludeId) {
        if (itemMapper.countItemCode(itemCode, excludeId) > 0) {
            throw new ServiceException("SKU编码已存在，请重新输入");
        }
    }
}
