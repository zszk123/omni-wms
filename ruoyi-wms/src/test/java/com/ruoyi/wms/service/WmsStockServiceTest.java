package com.ruoyi.wms.service;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.wms.domain.WmsStock;
import com.ruoyi.wms.domain.WmsStockLog;
import com.ruoyi.wms.domain.dto.WmsStockAllocateCommand;
import com.ruoyi.wms.domain.dto.WmsStockAllocateItem;
import com.ruoyi.wms.domain.dto.WmsStockAllocation;
import com.ruoyi.wms.domain.dto.WmsStockAllocationResult;
import com.ruoyi.wms.domain.dto.WmsStockChangeCommand;
import com.ruoyi.wms.domain.dto.WmsStockShortage;
import com.ruoyi.wms.mapper.WmsStockLogMapper;
import com.ruoyi.wms.mapper.WmsStockMapper;
import com.ruoyi.wms.service.impl.WmsStockServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.lenient;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WmsStockServiceTest {

    @Mock
    private WmsStockMapper stockMapper;

    @Mock
    private WmsStockLogMapper stockLogMapper;

    @InjectMocks
    private WmsStockServiceImpl stockService;

    @Test
    void increaseAddsQtyAndWritesStockLog() {
        WmsStockChangeCommand command = changeCommand(5);
        WmsStock stock = stock(10L, 2L, "", "WH01-A-001", 3, 1);
        when(stockMapper.selectForUpdate(1L, "WH01-A-001", 2L, "")).thenReturn(stock);
        when(stockMapper.increaseQty(10L, 5)).thenReturn(1);

        WmsStock result = stockService.increase(command);

        assertSame(stock, result);
        assertEquals(8, result.getQty());
        verify(stockLogMapper).insertStockLog(argThat(log ->
                log.getChangeType() == 1 && log.getChangeQty() == 5
                        && log.getBeforeQty() == 3 && log.getAfterQty() == 8
                        && "SJ001".equals(log.getBizNo()) && "worker".equals(log.getCreateBy())));
    }

    @Test
    void increaseCreatesStockWhenNotExists() {
        WmsStockChangeCommand command = changeCommand(4);
        command.setBatchNo(null);
        when(stockMapper.selectForUpdate(1L, "WH01-A-001", 2L, "")).thenReturn(null);
        when(stockMapper.insertStock(any(WmsStock.class))).thenAnswer(invocation -> {
            WmsStock stock = invocation.getArgument(0);
            stock.setId(11L);
            return 1;
        });

        WmsStock result = stockService.increase(command);

        assertEquals(11L, result.getId());
        assertEquals(4, result.getQty());
        assertEquals(0, result.getLockedQty());
        assertEquals("", result.getBatchNo());
        verify(stockLogMapper).insertStockLog(argThat(log ->
                log.getChangeType() == 1 && log.getBeforeQty() == 0 && log.getAfterQty() == 4));
    }

    @ParameterizedTest
    @ValueSource(ints = {0, -1})
    void increaseRejectsNonPositiveQty(int qty) {
        WmsStockChangeCommand command = changeCommand(qty);

        assertThrows(ServiceException.class, () -> stockService.increase(command));

        verifyNoInteractions(stockMapper, stockLogMapper);
    }

    @Test
    void increaseRejectsFailedStockUpdateWithoutWritingLog() {
        WmsStock stock = stock(10L, 2L, "", "WH01-A-001", 3, 1);
        when(stockMapper.selectForUpdate(1L, "WH01-A-001", 2L, "")).thenReturn(stock);
        when(stockMapper.increaseQty(10L, 5)).thenReturn(0);

        assertThrows(ServiceException.class, () -> stockService.increase(changeCommand(5)));

        verify(stockLogMapper, never()).insertStockLog(any());
    }

    @Test
    void allocateReturnsShortagesWithoutUpdatingAnyStock() {
        WmsStockAllocateCommand command = allocateCommand(
                allocateItem(101L, 2L, "", 3),
                allocateItem(102L, 3L, "B01", 5));
        when(stockMapper.selectAvailableForUpdate(1L, 2L, ""))
                .thenReturn(List.of(stock(10L, 2L, "", "A", 5, 1)));
        when(stockMapper.selectAvailableForUpdate(1L, 3L, ""))
                .thenReturn(List.of(stock(11L, 3L, "B01", "B", 3, 1)));

        WmsStockAllocationResult result = stockService.allocate(command);

        assertTrue(result.getAllocations().isEmpty());
        assertFalse(result.isSuccess());
        assertEquals(1, result.getShortages().size());
        WmsStockShortage shortage = result.getShortages().get(0);
        assertEquals(102L, shortage.getDetailId());
        assertEquals(5, shortage.getRequiredQty());
        assertEquals(2, shortage.getAvailableQty());
        assertEquals(3, shortage.getShortageQty());
        verify(stockMapper, never()).increaseLockedQty(any(), any());
    }

    @Test
    void allocateAggregatesDuplicateDemandBeforeUpdatingStock() {
        WmsStockAllocateCommand command = allocateCommand(
                allocateItem(101L, 2L, "B01", 4),
                allocateItem(102L, 2L, "B01", 4));
        when(stockMapper.selectAvailableForUpdate(1L, 2L, ""))
                .thenReturn(List.of(stock(10L, 2L, "B01", "A", 8, 2)));

        WmsStockAllocationResult result = stockService.allocate(command);

        assertFalse(result.isSuccess());
        assertTrue(result.getAllocations().isEmpty());
        assertEquals(1, result.getShortages().size());
        assertEquals(2, result.getShortages().get(0).getAvailableQty());
        assertEquals(2, result.getShortages().get(0).getShortageQty());
        verify(stockMapper).selectAvailableForUpdate(1L, 2L, "");
        verify(stockMapper, never()).increaseLockedQty(any(), any());
    }

    @Test
    void allocateSharesStockBetweenSpecificAndUnrestrictedBatchDemands() {
        WmsStockAllocateCommand command = allocateCommand(
                allocateItem(101L, 2L, "B01", 5),
                allocateItem(102L, 2L, "", 5));
        WmsStock b01 = stock(10L, 2L, "B01", "A", 5, 0);
        WmsStock b02 = stock(11L, 2L, "B02", "B", 5, 0);
        when(stockMapper.selectAvailableForUpdate(1L, 2L, "")).thenReturn(List.of(b01, b02));
        // 兼容旧实现的指定批次查询，使回归测试直接暴露重复占用B01的问题
        lenient().when(stockMapper.selectAvailableForUpdate(1L, 2L, "B01")).thenReturn(List.of(b01));
        when(stockMapper.increaseLockedQty(10L, 5)).thenReturn(1);
        when(stockMapper.increaseLockedQty(11L, 5)).thenReturn(1);

        WmsStockAllocationResult result = stockService.allocate(command);

        assertTrue(result.isSuccess());
        assertEquals(2, result.getAllocations().size());
        assertEquals("B01", result.getAllocations().get(0).getBatchNo());
        assertEquals(5, result.getAllocations().get(0).getQty());
        assertEquals("B02", result.getAllocations().get(1).getBatchNo());
        assertEquals(5, result.getAllocations().get(1).getQty());
        verify(stockMapper).selectAvailableForUpdate(1L, 2L, "");
        verify(stockMapper, never()).selectAvailableForUpdate(1L, 2L, "B01");
        verify(stockMapper).increaseLockedQty(10L, 5);
        verify(stockMapper).increaseLockedQty(11L, 5);
    }

    @Test
    void allocateSplitsDetailAcrossLocationsAfterFullAvailabilityCheck() {
        WmsStockAllocateCommand command = allocateCommand(allocateItem(101L, 2L, null, 4));
        when(stockMapper.selectAvailableForUpdate(1L, 2L, ""))
                .thenReturn(List.of(
                        stock(10L, 2L, "", "A", 2, 0),
                        stock(11L, 2L, "", "B", 5, 2)));
        when(stockMapper.increaseLockedQty(10L, 2)).thenReturn(1);
        when(stockMapper.increaseLockedQty(11L, 2)).thenReturn(1);

        WmsStockAllocationResult result = stockService.allocate(command);

        assertTrue(result.isSuccess());
        assertTrue(result.getShortages().isEmpty());
        assertEquals(2, result.getAllocations().size());
        assertEquals("A", result.getAllocations().get(0).getLocationCode());
        assertEquals(2, result.getAllocations().get(0).getQty());
        assertEquals("B", result.getAllocations().get(1).getLocationCode());
        assertEquals(2, result.getAllocations().get(1).getQty());
        verify(stockMapper).increaseLockedQty(10L, 2);
        verify(stockMapper).increaseLockedQty(11L, 2);
        verifyNoInteractions(stockLogMapper);
    }

    @Test
    void allocateRejectsFailedLockUpdate() {
        WmsStockAllocateCommand command = allocateCommand(allocateItem(101L, 2L, "", 2));
        when(stockMapper.selectAvailableForUpdate(1L, 2L, ""))
                .thenReturn(List.of(stock(10L, 2L, "", "A", 5, 0)));
        when(stockMapper.increaseLockedQty(10L, 2)).thenReturn(0);

        assertThrows(ServiceException.class, () -> stockService.allocate(command));

        verifyNoInteractions(stockLogMapper);
    }

    @Test
    void releaseDecreasesLockedQtyWithoutWritingStockLog() {
        WmsStock stock = stock(10L, 2L, "", "A", 5, 3);
        when(stockMapper.selectForUpdate(1L, "A", 2L, "")).thenReturn(stock);
        when(stockMapper.decreaseLockedQty(10L, 2)).thenReturn(1);

        stockService.release(1L, List.of(allocation(101L, 2L, null, "A", 2)));

        assertEquals(1, stock.getLockedQty());
        verify(stockMapper).decreaseLockedQty(10L, 2);
        verifyNoInteractions(stockLogMapper);
    }

    @Test
    void releaseRejectsFailedUnlockUpdate() {
        WmsStock stock = stock(10L, 2L, "", "A", 5, 3);
        when(stockMapper.selectForUpdate(1L, "A", 2L, "")).thenReturn(stock);
        when(stockMapper.decreaseLockedQty(10L, 2)).thenReturn(0);

        assertThrows(ServiceException.class,
                () -> stockService.release(1L, List.of(allocation(101L, 2L, "", "A", 2))));

        verifyNoInteractions(stockLogMapper);
    }

    @Test
    void shipRejectsInsufficientLockedQty() {
        WmsStock stock = stock(10L, 2L, "", "A", 5, 1);
        when(stockMapper.selectForUpdate(1L, "A", 2L, "")).thenReturn(stock);

        ServiceException exception = assertThrows(ServiceException.class,
                () -> stockService.ship(1L, "CK001", List.of(allocation(101L, 2L, "", "A", 2)), "worker"));

        assertEquals("库存锁定数量不足", exception.getMessage());
        verify(stockMapper, never()).decreaseShippedQty(any(), any());
        verify(stockLogMapper, never()).insertStockLog(any());
    }

    @Test
    void shipDecreasesQtyAndLockedQtyAndWritesNegativeLog() {
        WmsStock stock = stock(10L, 2L, "", "A", 5, 3);
        when(stockMapper.selectForUpdate(1L, "A", 2L, "")).thenReturn(stock);
        when(stockMapper.decreaseShippedQty(10L, 2)).thenReturn(1);

        stockService.ship(1L, "CK001", List.of(allocation(101L, 2L, "", "A", 2)), "worker");

        assertEquals(3, stock.getQty());
        assertEquals(1, stock.getLockedQty());
        verify(stockLogMapper).insertStockLog(argThat(log ->
                log.getChangeType() == 2 && log.getChangeQty() == -2
                        && log.getBeforeQty() == 5 && log.getAfterQty() == 3
                        && "CK001".equals(log.getBizNo()) && "worker".equals(log.getCreateBy())));
    }

    @Test
    void shipRejectsFailedStockUpdateWithoutWritingLog() {
        WmsStock stock = stock(10L, 2L, "", "A", 5, 3);
        when(stockMapper.selectForUpdate(1L, "A", 2L, "")).thenReturn(stock);
        when(stockMapper.decreaseShippedQty(10L, 2)).thenReturn(0);

        assertThrows(ServiceException.class,
                () -> stockService.ship(1L, "CK001", List.of(allocation(101L, 2L, "", "A", 2)), "worker"));

        verify(stockLogMapper, never()).insertStockLog(any());
    }

    private static WmsStockChangeCommand changeCommand(int qty) {
        WmsStockChangeCommand command = new WmsStockChangeCommand();
        command.setWarehouseId(1L);
        command.setLocationCode("WH01-A-001");
        command.setItemId(2L);
        command.setBatchNo("");
        command.setQty(qty);
        command.setBizNo("SJ001");
        command.setOperator("worker");
        return command;
    }

    private static WmsStockAllocateCommand allocateCommand(WmsStockAllocateItem... items) {
        WmsStockAllocateCommand command = new WmsStockAllocateCommand();
        command.setWarehouseId(1L);
        command.setOrderNo("CK001");
        command.setItems(List.of(items));
        return command;
    }

    private static WmsStockAllocateItem allocateItem(Long detailId, Long itemId, String batchNo, int qty) {
        WmsStockAllocateItem item = new WmsStockAllocateItem();
        item.setDetailId(detailId);
        item.setItemId(itemId);
        item.setBatchNo(batchNo);
        item.setQty(qty);
        return item;
    }

    private static WmsStockAllocation allocation(Long detailId, Long itemId, String batchNo,
                                                  String locationCode, int qty) {
        WmsStockAllocation allocation = new WmsStockAllocation();
        allocation.setDetailId(detailId);
        allocation.setItemId(itemId);
        allocation.setBatchNo(batchNo);
        allocation.setLocationCode(locationCode);
        allocation.setQty(qty);
        return allocation;
    }

    private static WmsStock stock(Long id, Long itemId, String batchNo, String locationCode,
                                  int qty, int lockedQty) {
        WmsStock stock = new WmsStock();
        stock.setId(id);
        stock.setWarehouseId(1L);
        stock.setLocationCode(locationCode);
        stock.setItemId(itemId);
        stock.setBatchNo(batchNo);
        stock.setQty(qty);
        stock.setLockedQty(lockedQty);
        stock.setAvailableQty(qty - lockedQty);
        stock.setStockStatus(1);
        return stock;
    }
}
