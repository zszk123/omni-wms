package com.ruoyi.wms.service;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.wms.domain.WmsItem;
import com.ruoyi.wms.domain.WmsPutawayTask;
import com.ruoyi.wms.domain.WmsReturnIn;
import com.ruoyi.wms.domain.WmsWarehouse;
import com.ruoyi.wms.domain.dto.WmsReturnCreateRequest;
import com.ruoyi.wms.domain.dto.WmsReturnInspectRequest;
import com.ruoyi.wms.domain.dto.WmsReturnInspectResult;
import com.ruoyi.wms.domain.dto.WmsReturnItemRequest;
import com.ruoyi.wms.mapper.WmsItemMapper;
import com.ruoyi.wms.mapper.WmsPutawayTaskMapper;
import com.ruoyi.wms.mapper.WmsReturnInMapper;
import com.ruoyi.wms.mapper.WmsWarehouseMapper;
import com.ruoyi.wms.service.impl.WmsReturnServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WmsReturnServiceTest {

    @Mock
    private WmsReturnInMapper returnInMapper;

    @Mock
    private WmsPutawayTaskMapper putawayTaskMapper;

    @Mock
    private WmsWarehouseMapper warehouseMapper;

    @Mock
    private WmsItemMapper itemMapper;

    @InjectMocks
    private WmsReturnServiceImpl returnService;

    @Test
    void createReturnsRejectsMissingWarehouse() {
        when(warehouseMapper.selectWarehouseById(1L)).thenReturn(null);

        ServiceException error = assertThrows(ServiceException.class,
                () -> returnService.createReturns(createRequest(1L, 2L), "receiver"));

        assertEquals("仓库不存在或已停用", error.getMessage());
        verifyNoInteractions(returnInMapper, itemMapper);
    }

    @Test
    void createReturnsRejectsMissingItem() {
        when(warehouseMapper.selectWarehouseById(1L)).thenReturn(warehouse());
        when(itemMapper.selectItemById(2L)).thenReturn(null);

        ServiceException error = assertThrows(ServiceException.class,
                () -> returnService.createReturns(createRequest(1L, 2L), "receiver"));

        assertEquals("SKU不存在或已停用", error.getMessage());
        verify(returnInMapper, never()).insertReturnIn(any());
    }

    @Test
    void createReturnsCreatesOneOrderPerItem() {
        when(warehouseMapper.selectWarehouseById(1L)).thenReturn(warehouse());
        when(itemMapper.selectItemById(2L)).thenReturn(item());
        when(itemMapper.selectItemById(3L)).thenReturn(item());

        WmsReturnCreateRequest request = createRequest(1L, 2L, 3L);
        List<String> returnNos = returnService.createReturns(request, "receiver");

        assertEquals(2, returnNos.size());
        ArgumentCaptor<WmsReturnIn> captor = ArgumentCaptor.forClass(WmsReturnIn.class);
        verify(returnInMapper, org.mockito.Mockito.times(2)).insertReturnIn(captor.capture());
        WmsReturnIn saved = captor.getAllValues().get(0);
        assertTrue(saved.getReturnNo().startsWith("TH"));
        assertEquals("TRACK001", saved.getTrackingNo());
        assertEquals(1L, saved.getWarehouseId());
        assertEquals(1, saved.getStatus());
        assertEquals("receiver", saved.getCreateBy());
        assertEquals(returnNos.get(0), saved.getReturnNo());
    }

    @Test
    void inspectRejectsMissingReturn() {
        when(returnInMapper.selectByNoForUpdate("TH001")).thenReturn(null);

        ServiceException error = assertThrows(ServiceException.class,
                () -> returnService.inspect("TH001", inspectRequest(1)));

        assertEquals("退货单不存在", error.getMessage());
    }

    @Test
    void inspectRejectsReturnNotWaiting() {
        when(returnInMapper.selectByNoForUpdate("TH001")).thenReturn(returnIn(2));

        ServiceException error = assertThrows(ServiceException.class,
                () -> returnService.inspect("TH001", inspectRequest(1)));

        assertEquals("退货单状态不允许验货", error.getMessage());
        verifyNoInteractions(putawayTaskMapper);
    }

    @Test
    void inspectRejectsInvalidGrade() {
        when(returnInMapper.selectByNoForUpdate("TH001")).thenReturn(returnIn(1));

        ServiceException error = assertThrows(ServiceException.class,
                () -> returnService.inspect("TH001", inspectRequest(3)));

        assertEquals("验货等级只能为可再售或报损", error.getMessage());
        verifyNoInteractions(putawayTaskMapper);
    }

    @Test
    void inspectResellableCreatesPutawayTask() {
        when(returnInMapper.selectByNoForUpdate("TH001")).thenReturn(returnIn(1));
        when(returnInMapper.updateInspectResult("TH001", 1, "可再售", 2)).thenReturn(1);

        WmsReturnInspectResult result = returnService.inspect("TH001", inspectRequest(1));

        ArgumentCaptor<WmsPutawayTask> captor = ArgumentCaptor.forClass(WmsPutawayTask.class);
        verify(putawayTaskMapper).insertTask(captor.capture());
        WmsPutawayTask saved = captor.getValue();
        assertTrue(saved.getTaskNo().startsWith("SJ"));
        assertEquals(2, saved.getSourceType());
        assertEquals("TH001", saved.getSourceNo());
        assertEquals(2L, saved.getItemId());
        assertEquals("B1", saved.getBatchNo());
        assertEquals(4, saved.getQty());
        assertEquals(1, saved.getStatus());
        assertEquals(saved.getTaskNo(), result.getTaskNo());
        assertEquals(2, result.getStatus());
    }

    @Test
    void inspectDamagedCompletesReturnWithoutTask() {
        when(returnInMapper.selectByNoForUpdate("TH001")).thenReturn(returnIn(1));
        when(returnInMapper.updateInspectResult("TH001", 2, "可再售", 3)).thenReturn(1);

        WmsReturnInspectResult result = returnService.inspect("TH001", inspectRequest(2));

        assertNull(result.getTaskNo());
        assertEquals(3, result.getStatus());
        verify(putawayTaskMapper, never()).insertTask(any());
    }

    private WmsReturnCreateRequest createRequest(Long warehouseId, Long... itemIds) {
        WmsReturnCreateRequest request = new WmsReturnCreateRequest();
        request.setTrackingNo("TRACK001");
        request.setWarehouseId(warehouseId);
        request.setSourceOrder("CK001");
        List<WmsReturnItemRequest> items = new java.util.ArrayList<>();
        for (Long itemId : itemIds) {
            WmsReturnItemRequest item = new WmsReturnItemRequest();
            item.setItemId(itemId);
            item.setQty(4);
            item.setBatchNo("B1");
            item.setReturnReason("尺码不符");
            items.add(item);
        }
        request.setItems(items);
        return request;
    }

    private WmsReturnInspectRequest inspectRequest(int grade) {
        WmsReturnInspectRequest request = new WmsReturnInspectRequest();
        request.setGrade(grade);
        request.setRemark("可再售");
        return request;
    }

    private WmsReturnIn returnIn(int status) {
        WmsReturnIn returnIn = new WmsReturnIn();
        returnIn.setReturnNo("TH001");
        returnIn.setItemId(2L);
        returnIn.setBatchNo("B1");
        returnIn.setQty(4);
        returnIn.setStatus(status);
        returnIn.setWarehouseId(1L);
        return returnIn;
    }

    private WmsWarehouse warehouse() {
        WmsWarehouse warehouse = new WmsWarehouse();
        warehouse.setId(1L);
        warehouse.setStatus(1);
        return warehouse;
    }

    private WmsItem item() {
        WmsItem item = new WmsItem();
        item.setId(2L);
        item.setStatus(1);
        return item;
    }
}
