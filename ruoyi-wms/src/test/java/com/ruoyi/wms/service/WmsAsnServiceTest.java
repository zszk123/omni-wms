package com.ruoyi.wms.service;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.wms.domain.WmsAsn;
import com.ruoyi.wms.domain.WmsAsnDetail;
import com.ruoyi.wms.domain.WmsItem;
import com.ruoyi.wms.domain.WmsSupplier;
import com.ruoyi.wms.domain.WmsWarehouse;
import com.ruoyi.wms.domain.dto.WmsAsnCreateRequest;
import com.ruoyi.wms.domain.dto.WmsAsnDetailRequest;
import com.ruoyi.wms.mapper.WmsAsnDetailMapper;
import com.ruoyi.wms.mapper.WmsAsnMapper;
import com.ruoyi.wms.mapper.WmsItemMapper;
import com.ruoyi.wms.mapper.WmsSupplierMapper;
import com.ruoyi.wms.mapper.WmsWarehouseMapper;
import com.ruoyi.wms.service.impl.WmsAsnServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Date;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WmsAsnServiceTest {

    @Mock
    private WmsAsnMapper asnMapper;

    @Mock
    private WmsAsnDetailMapper asnDetailMapper;

    @Mock
    private WmsWarehouseMapper warehouseMapper;

    @Mock
    private WmsSupplierMapper supplierMapper;

    @Mock
    private WmsItemMapper itemMapper;

    @InjectMocks
    private WmsAsnServiceImpl asnService;

    @Test
    void createAsnWritesMasterAndDetailsWithCopiedFields() {
        Date expectArrive = new Date(1700000000000L);
        WmsAsnCreateRequest request = createRequest();
        request.setExpectArrive(expectArrive);
        when(warehouseMapper.selectWarehouseById(1L)).thenReturn(new WmsWarehouse());
        when(supplierMapper.selectSupplierById(2L)).thenReturn(new WmsSupplier());
        when(itemMapper.selectItemById(10L)).thenReturn(new WmsItem());

        String asnNo = asnService.createAsn(request, "planner");

        assertTrue(asnNo.matches("YY\\d{14}[0-9A-F]{10}"));
        assertTrue(asnNo.length() <= 32);
        ArgumentCaptor<WmsAsn> asnCaptor = ArgumentCaptor.forClass(WmsAsn.class);
        verify(asnMapper).insertAsn(asnCaptor.capture());
        WmsAsn savedAsn = asnCaptor.getValue();
        assertEquals(asnNo, savedAsn.getAsnNo());
        assertEquals(1L, savedAsn.getWarehouseId());
        assertEquals(2L, savedAsn.getSupplierId());
        assertEquals(expectArrive, savedAsn.getExpectArrive());
        assertEquals(1, savedAsn.getStatus());
        assertEquals("planner", savedAsn.getCreateBy());
        verify(asnDetailMapper).insertBatch(argThat(details -> details.size() == 1
                && asnNo.equals(details.get(0).getAsnNo())
                && details.get(0).getItemId().equals(10L)
                && details.get(0).getExpectQty().equals(5)
                && "B01".equals(details.get(0).getBatchNo())));
    }

    @Test
    void createAsnRejectsMissingWarehouse() {
        when(warehouseMapper.selectWarehouseById(1L)).thenReturn(null);

        ServiceException error = assertThrows(ServiceException.class,
                () -> asnService.createAsn(createRequest(), "planner"));

        assertEquals("仓库不存在", error.getMessage());
        verify(asnMapper, never()).insertAsn(any());
    }

    @Test
    void createAsnRejectsMissingSupplier() {
        when(warehouseMapper.selectWarehouseById(1L)).thenReturn(new WmsWarehouse());
        when(supplierMapper.selectSupplierById(2L)).thenReturn(null);

        ServiceException error = assertThrows(ServiceException.class,
                () -> asnService.createAsn(createRequest(), "planner"));

        assertEquals("供应商不存在", error.getMessage());
        verify(asnMapper, never()).insertAsn(any());
    }

    @Test
    void createAsnRejectsMissingItem() {
        WmsAsnCreateRequest request = createRequest();
        request.setSupplierId(null);
        when(warehouseMapper.selectWarehouseById(1L)).thenReturn(new WmsWarehouse());
        when(itemMapper.selectItemById(10L)).thenReturn(null);

        ServiceException error = assertThrows(ServiceException.class,
                () -> asnService.createAsn(request, "planner"));

        assertEquals("SKU不存在", error.getMessage());
        verify(asnMapper, never()).insertAsn(any());
    }

    @Test
    void getAsnLoadsDetails() {
        WmsAsn asn = new WmsAsn();
        asn.setAsnNo("YY001");
        List<WmsAsnDetail> details = List.of(new WmsAsnDetail());
        when(asnMapper.selectAsnById(1L)).thenReturn(asn);
        when(asnDetailMapper.selectByAsnNo("YY001")).thenReturn(details);

        WmsAsn result = asnService.getAsn(1L);

        assertSame(asn, result);
        assertSame(details, result.getDetails());
    }

    @Test
    void getAsnReturnsNullWithoutLoadingDetailsWhenMasterMissing() {
        when(asnMapper.selectAsnById(1L)).thenReturn(null);

        assertNull(asnService.getAsn(1L));

        verify(asnDetailMapper, never()).selectByAsnNo(any());
    }

    @Test
    void listAsnUsesQueryConditions() {
        WmsAsn query = new WmsAsn();
        List<WmsAsn> expected = List.of(new WmsAsn());
        when(asnMapper.selectAsnList(query)).thenReturn(expected);

        assertSame(expected, asnService.listAsn(query));
    }

    private WmsAsnCreateRequest createRequest() {
        WmsAsnDetailRequest detail = new WmsAsnDetailRequest();
        detail.setItemId(10L);
        detail.setExpectQty(5);
        detail.setBatchNo("B01");
        WmsAsnCreateRequest request = new WmsAsnCreateRequest();
        request.setWarehouseId(1L);
        request.setSupplierId(2L);
        request.setDetails(List.of(detail));
        return request;
    }
}
