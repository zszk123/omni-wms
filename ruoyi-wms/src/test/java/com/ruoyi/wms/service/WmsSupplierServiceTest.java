package com.ruoyi.wms.service;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.wms.domain.WmsSupplier;
import com.ruoyi.wms.mapper.WmsSupplierMapper;
import com.ruoyi.wms.service.impl.WmsSupplierServiceImpl;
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
class WmsSupplierServiceTest {

    @Mock
    private WmsSupplierMapper supplierMapper;

    @InjectMocks
    private WmsSupplierServiceImpl supplierService;

    @Test
    void insertSupplierRejectsDuplicateCode() {
        WmsSupplier supplier = new WmsSupplier();
        supplier.setSupplierCode("SP001");
        when(supplierMapper.countSupplierCode("SP001", null)).thenReturn(1);

        ServiceException exception = assertThrows(ServiceException.class,
                () -> supplierService.insertSupplier(supplier));

        assertEquals("供应商编码已存在，请重新输入", exception.getMessage());
        verify(supplierMapper, never()).insertSupplier(supplier);
    }

    @Test
    void updateSupplierExcludesCurrentSupplierWhenCheckingCode() {
        WmsSupplier supplier = new WmsSupplier();
        supplier.setId(20L);
        supplier.setSupplierCode("SP001");
        when(supplierMapper.countSupplierCode("SP001", 20L)).thenReturn(0);
        when(supplierMapper.updateSupplier(supplier)).thenReturn(1);

        int rows = supplierService.updateSupplier(supplier);

        assertEquals(1, rows);
        verify(supplierMapper).countSupplierCode("SP001", 20L);
        verify(supplierMapper).updateSupplier(supplier);
    }

    @Test
    void insertSupplierWithUniqueCodeSucceeds() {
        WmsSupplier supplier = new WmsSupplier();
        supplier.setSupplierCode("SP001");
        when(supplierMapper.countSupplierCode("SP001", null)).thenReturn(0);
        when(supplierMapper.insertSupplier(supplier)).thenReturn(1);

        assertEquals(1, supplierService.insertSupplier(supplier));
        verify(supplierMapper).insertSupplier(supplier);
    }

    @Test
    void updateSupplierRejectsCodeUsedByAnotherSupplier() {
        WmsSupplier supplier = new WmsSupplier();
        supplier.setId(20L);
        supplier.setSupplierCode("SP002");
        when(supplierMapper.countSupplierCode("SP002", 20L)).thenReturn(1);

        ServiceException exception = assertThrows(ServiceException.class,
                () -> supplierService.updateSupplier(supplier));

        assertEquals("供应商编码已存在，请重新输入", exception.getMessage());
        verify(supplierMapper, never()).updateSupplier(supplier);
    }
}
