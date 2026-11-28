package com.ruoyi.wms.service;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.wms.domain.WmsItem;
import com.ruoyi.wms.domain.WmsOutOrder;
import com.ruoyi.wms.domain.WmsOutOrderDetail;
import com.ruoyi.wms.domain.WmsPickTask;
import com.ruoyi.wms.domain.WmsWarehouse;
import com.ruoyi.wms.domain.dto.WmsOutAllocateResult;
import com.ruoyi.wms.domain.dto.WmsOutOrderCreateRequest;
import com.ruoyi.wms.domain.dto.WmsOutOrderDetailRequest;
import com.ruoyi.wms.domain.dto.WmsStockAllocateCommand;
import com.ruoyi.wms.domain.dto.WmsStockAllocation;
import com.ruoyi.wms.domain.dto.WmsStockAllocationResult;
import com.ruoyi.wms.domain.dto.WmsStockShortage;
import com.ruoyi.wms.mapper.WmsItemMapper;
import com.ruoyi.wms.mapper.WmsOutOrderDetailMapper;
import com.ruoyi.wms.mapper.WmsOutOrderMapper;
import com.ruoyi.wms.mapper.WmsPickTaskMapper;
import com.ruoyi.wms.mapper.WmsWarehouseMapper;
import com.ruoyi.wms.service.impl.WmsOutOrderServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WmsOutOrderServiceTest {

    @Mock
    private WmsOutOrderMapper outOrderMapper;

    @Mock
    private WmsOutOrderDetailMapper outOrderDetailMapper;

    @Mock
    private WmsPickTaskMapper pickTaskMapper;

    @Mock
    private WmsWarehouseMapper warehouseMapper;

    @Mock
    private WmsItemMapper itemMapper;

    @Mock
    private IWmsStockService stockService;

    @InjectMocks
    private WmsOutOrderServiceImpl outOrderService;

    @Test
    void createOrderRejectsMissingWarehouse() {
        when(warehouseMapper.selectWarehouseById(1L)).thenReturn(null);

        ServiceException error = assertThrows(ServiceException.class,
                () -> outOrderService.createOrder(createRequest(1L, 2L), "creator"));

        assertEquals("仓库不存在或已停用", error.getMessage());
        verifyNoInteractions(outOrderMapper, itemMapper);
    }

    @Test
    void createOrderRejectsMissingItem() {
        when(warehouseMapper.selectWarehouseById(1L)).thenReturn(warehouse());
        when(itemMapper.selectItemById(2L)).thenReturn(null);

        ServiceException error = assertThrows(ServiceException.class,
                () -> outOrderService.createOrder(createRequest(1L, 2L), "creator"));

        assertEquals("SKU不存在或已停用", error.getMessage());
        verify(outOrderMapper, never()).insertOrder(any());
    }

    @Test
    void createOrderInsertsOrderAndDetails() {
        when(warehouseMapper.selectWarehouseById(1L)).thenReturn(warehouse());
        when(itemMapper.selectItemById(2L)).thenReturn(item());

        String orderNo = outOrderService.createOrder(createRequest(1L, 2L), "creator");

        ArgumentCaptor<WmsOutOrder> orderCaptor = ArgumentCaptor.forClass(WmsOutOrder.class);
        verify(outOrderMapper).insertOrder(orderCaptor.capture());
        WmsOutOrder saved = orderCaptor.getValue();
        assertTrue(saved.getOrderNo().startsWith("CK"));
        assertEquals(orderNo, saved.getOrderNo());
        assertEquals(1, saved.getStatus());
        assertEquals(0, saved.getShortageFlag());
        assertEquals("creator", saved.getCreateBy());

        ArgumentCaptor<WmsOutOrderDetail> detailCaptor = ArgumentCaptor.forClass(WmsOutOrderDetail.class);
        verify(outOrderDetailMapper).insertDetail(detailCaptor.capture());
        assertEquals(orderNo, detailCaptor.getValue().getOrderNo());
        assertEquals(6, detailCaptor.getValue().getOrderQty());
    }

    @Test
    void allocateRejectsOrderNotWaiting() {
        when(outOrderMapper.selectByNoForUpdate("CK001")).thenReturn(order(2));

        ServiceException error = assertThrows(ServiceException.class,
                () -> outOrderService.allocate("CK001"));

        assertEquals("出库单状态不允许分配", error.getMessage());
        verifyNoInteractions(stockService);
    }

    @Test
    void allocateMarksShortageWithoutCreatingTasks() {
        when(outOrderMapper.selectByNoForUpdate("CK001")).thenReturn(order(1));
        when(outOrderDetailMapper.selectByOrderNo("CK001")).thenReturn(List.of(detail(10L, 6)));
        WmsStockAllocationResult stockResult = new WmsStockAllocationResult();
        stockResult.getShortages().add(new WmsStockShortage());
        when(stockService.allocate(any())).thenReturn(stockResult);
        when(outOrderMapper.updateShortageFlag("CK001", 1)).thenReturn(1);

        WmsOutAllocateResult result = outOrderService.allocate("CK001");

        assertFalse(result.isSuccess());
        assertEquals(1, result.getShortageFlag());
        assertEquals(1, result.getStatus());
        verify(pickTaskMapper, never()).insertTask(any());
        verify(outOrderMapper, never()).updateStatus(any(), any());
    }

    @Test
    void allocateCreatesPickTasksAndMarksAllocated() {
        when(outOrderMapper.selectByNoForUpdate("CK001")).thenReturn(order(1));
        when(outOrderDetailMapper.selectByOrderNo("CK001")).thenReturn(List.of(detail(10L, 6)));
        WmsStockAllocationResult stockResult = new WmsStockAllocationResult();
        stockResult.getAllocations().add(allocation(10L, 6));
        when(stockService.allocate(any())).thenReturn(stockResult);
        when(outOrderMapper.updateShortageFlag("CK001", 0)).thenReturn(1);
        when(outOrderMapper.updateStatus("CK001", 2)).thenReturn(1);

        WmsOutAllocateResult result = outOrderService.allocate("CK001");

        assertTrue(result.isSuccess());
        assertEquals(2, result.getStatus());
        assertEquals(0, result.getShortageFlag());
        assertEquals(1, result.getTasks().size());
        ArgumentCaptor<WmsPickTask> captor = ArgumentCaptor.forClass(WmsPickTask.class);
        verify(pickTaskMapper).insertTask(captor.capture());
        WmsPickTask task = captor.getValue();
        assertTrue(task.getTaskNo().startsWith("JH"));
        assertEquals("CK001", task.getOrderNo());
        assertEquals(10L, task.getDetailId());
        assertEquals(2L, task.getItemId());
        assertEquals("A-01-01", task.getLocationCode());
        assertEquals(6, task.getPickQty());
        assertEquals(0, task.getPickedQty());
        assertEquals(1, task.getStatus());
    }

    @Test
    void cancelRejectsShippedOrder() {
        when(outOrderMapper.selectByNoForUpdate("CK001")).thenReturn(order(6));

        ServiceException error = assertThrows(ServiceException.class,
                () -> outOrderService.cancel("CK001"));

        assertEquals("已发货订单不能取消", error.getMessage());
        verifyNoInteractions(stockService);
    }

    @Test
    void cancelReleasesAllUnshippedAllocations() {
        when(outOrderMapper.selectByNoForUpdate("CK001")).thenReturn(order(3));
        WmsPickTask waiting = task(1, 6);
        WmsPickTask picking = task(2, 3);
        WmsPickTask finished = task(3, 4);
        when(pickTaskMapper.selectByOrderNo("CK001")).thenReturn(List.of(waiting, picking, finished));
        when(outOrderMapper.updateStatus("CK001", 7)).thenReturn(1);

        outOrderService.cancel("CK001");

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<WmsStockAllocation>> captor = ArgumentCaptor.forClass(List.class);
        verify(stockService).release(eq(1L), captor.capture());
        assertEquals(3, captor.getValue().size());
        assertEquals(13, captor.getValue().stream().mapToInt(WmsStockAllocation::getQty).sum());
        verify(pickTaskMapper).cancelPendingByOrder("CK001");
        verify(outOrderMapper).updateStatus("CK001", 7);
    }

    @Test
    void cancelWithoutTasksDoesNotReleaseStock() {
        when(outOrderMapper.selectByNoForUpdate("CK001")).thenReturn(order(1));
        when(pickTaskMapper.selectByOrderNo("CK001")).thenReturn(Collections.emptyList());
        when(outOrderMapper.updateStatus("CK001", 7)).thenReturn(1);

        outOrderService.cancel("CK001");

        verifyNoInteractions(stockService);
        verify(pickTaskMapper).cancelPendingByOrder("CK001");
    }

    @Test
    void getOrderFillsDetailsAndPickTasks() {
        WmsOutOrder order = order(2);
        when(outOrderMapper.selectOrderById(1L)).thenReturn(order);
        List<WmsOutOrderDetail> details = List.of(detail(10L, 6));
        List<WmsPickTask> tasks = List.of(task(1, 6));
        when(outOrderDetailMapper.selectByOrderNo("CK001")).thenReturn(details);
        when(pickTaskMapper.selectByOrderNo("CK001")).thenReturn(tasks);

        WmsOutOrder result = outOrderService.getOrder(1L);

        assertEquals(details, result.getDetails());
        assertEquals(tasks, result.getPickTasks());
    }

    @Test
    void createOrderUsesZeroPriorityWhenBlank() {
        when(warehouseMapper.selectWarehouseById(1L)).thenReturn(warehouse());
        when(itemMapper.selectItemById(2L)).thenReturn(item());

        outOrderService.createOrder(createRequest(1L, 2L), "creator");

        ArgumentCaptor<WmsOutOrder> captor = ArgumentCaptor.forClass(WmsOutOrder.class);
        verify(outOrderMapper).insertOrder(captor.capture());
        assertEquals(0, captor.getValue().getPriority());
    }

    private WmsOutOrderCreateRequest createRequest(Long warehouseId, Long itemId) {
        WmsOutOrderCreateRequest request = new WmsOutOrderCreateRequest();
        request.setWarehouseId(warehouseId);
        request.setReceiverName("张三");
        request.setReceiverPhone("13800000000");
        request.setReceiverAddress("上海市");
        WmsOutOrderDetailRequest detail = new WmsOutOrderDetailRequest();
        detail.setItemId(itemId);
        detail.setOrderQty(6);
        detail.setBatchNo("B1");
        request.setDetails(List.of(detail));
        return request;
    }

    private WmsOutOrder order(int status) {
        WmsOutOrder order = new WmsOutOrder();
        order.setId(1L);
        order.setOrderNo("CK001");
        order.setWarehouseId(1L);
        order.setStatus(status);
        return order;
    }

    private WmsOutOrderDetail detail(Long id, int qty) {
        WmsOutOrderDetail detail = new WmsOutOrderDetail();
        detail.setId(id);
        detail.setOrderNo("CK001");
        detail.setItemId(2L);
        detail.setBatchNo("B1");
        detail.setOrderQty(qty);
        return detail;
    }

    private WmsStockAllocation allocation(Long detailId, int qty) {
        WmsStockAllocation allocation = new WmsStockAllocation();
        allocation.setDetailId(detailId);
        allocation.setItemId(2L);
        allocation.setBatchNo("B1");
        allocation.setLocationCode("A-01-01");
        allocation.setQty(qty);
        return allocation;
    }

    private WmsPickTask task(int status, int qty) {
        WmsPickTask task = new WmsPickTask();
        task.setTaskNo("JH001");
        task.setOrderNo("CK001");
        task.setDetailId(10L);
        task.setItemId(2L);
        task.setBatchNo("B1");
        task.setLocationCode("A-01-01");
        task.setPickQty(qty);
        task.setStatus(status);
        return task;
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
