package com.ruoyi.wms.service;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.wms.domain.WmsItem;
import com.ruoyi.wms.mapper.WmsItemMapper;
import com.ruoyi.wms.service.impl.WmsItemServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WmsItemServiceTest {

    @Mock
    private WmsItemMapper itemMapper;

    @InjectMocks
    private WmsItemServiceImpl itemService;

    @Test
    void insertItemRejectsDuplicateCode() {
        WmsItem item = new WmsItem();
        item.setItemCode("A001-BLK-M");
        when(itemMapper.countItemCode("A001-BLK-M", null)).thenReturn(1);

        ServiceException exception = assertThrows(ServiceException.class,
                () -> itemService.insertItem(item));

        assertEquals("SKU编码已存在，请重新输入", exception.getMessage());
        verify(itemMapper, never()).insertItem(item);
    }

    @Test
    void updateItemExcludesCurrentItemWhenCheckingCode() {
        WmsItem item = new WmsItem();
        item.setId(10L);
        item.setItemCode("A001-BLK-M");
        when(itemMapper.countItemCode("A001-BLK-M", 10L)).thenReturn(0);
        when(itemMapper.updateItem(item)).thenReturn(1);

        int rows = itemService.updateItem(item);

        assertEquals(1, rows);
        verify(itemMapper).countItemCode("A001-BLK-M", 10L);
        verify(itemMapper).updateItem(item);
    }

    @Test
    void insertItemWithUniqueCodeSucceeds() {
        WmsItem item = new WmsItem();
        item.setItemCode("A001-BLK-M");
        when(itemMapper.countItemCode("A001-BLK-M", null)).thenReturn(0);
        when(itemMapper.insertItem(item)).thenReturn(1);

        assertEquals(1, itemService.insertItem(item));
        verify(itemMapper).insertItem(item);
    }

    @Test
    void updateItemRejectsCodeUsedByAnotherItem() {
        WmsItem item = new WmsItem();
        item.setId(10L);
        item.setItemCode("A001-WHT-M");
        when(itemMapper.countItemCode("A001-WHT-M", 10L)).thenReturn(1);

        ServiceException exception = assertThrows(ServiceException.class,
                () -> itemService.updateItem(item));

        assertEquals("SKU编码已存在，请重新输入", exception.getMessage());
        verify(itemMapper, never()).updateItem(item);
    }
}
