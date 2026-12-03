package com.ruoyi.wms.service;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.wms.domain.WmsInventoryDetail;
import com.ruoyi.wms.domain.WmsInventoryPlan;
import com.ruoyi.wms.domain.WmsStock;
import com.ruoyi.wms.domain.WmsWarehouse;
import com.ruoyi.wms.domain.dto.WmsInventoryPlanCreateRequest;
import com.ruoyi.wms.domain.dto.WmsInventorySubmitRequest;
import com.ruoyi.wms.domain.dto.WmsStockAdjustCommand;
import com.ruoyi.wms.mapper.WmsInventoryDetailMapper;
import com.ruoyi.wms.mapper.WmsInventoryPlanMapper;
import com.ruoyi.wms.mapper.WmsStockMapper;
import com.ruoyi.wms.mapper.WmsWarehouseMapper;
import com.ruoyi.wms.service.impl.WmsInventoryPlanServiceImpl;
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
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyList;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WmsInventoryPlanServiceTest {

    @Mock
    private WmsInventoryPlanMapper planMapper;

    @Mock
    private WmsInventoryDetailMapper detailMapper;

    @Mock
    private WmsWarehouseMapper warehouseMapper;

    @Mock
    private WmsStockMapper stockMapper;

    @Mock
    private IWmsStockService stockService;

    @InjectMocks
    private WmsInventoryPlanServiceImpl inventoryPlanService;

    @Test
    void createPlanGeneratesWaitingFullInventoryPlan() {
        enableWarehouse();
        when(planMapper.insertPlan(any(WmsInventoryPlan.class))).thenReturn(1);

        String planNo = inventoryPlanService.createPlan(createRequest(1, 0, null), "planner");

        assertTrue(planNo.startsWith("PD"));
        ArgumentCaptor<WmsInventoryPlan> planCaptor = ArgumentCaptor.forClass(WmsInventoryPlan.class);
        verify(planMapper).insertPlan(planCaptor.capture());
        WmsInventoryPlan plan = planCaptor.getValue();
        assertEquals(planNo, plan.getPlanNo());
        assertEquals(1L, plan.getWarehouseId());
        assertEquals(1, plan.getPlanType());
        assertEquals(0, plan.getBlindFlag());
        assertNull(plan.getScopePrefix());
        assertEquals(1, plan.getStatus());
        assertEquals("planner", plan.getCreateBy());
    }

    @Test
    void createPlanTrimsScopePrefixForScopePlan() {
        enableWarehouse();
        when(planMapper.insertPlan(any(WmsInventoryPlan.class))).thenReturn(1);

        inventoryPlanService.createPlan(createRequest(2, 1, " WH01-A "), "planner");

        verify(planMapper).insertPlan(argThat(plan ->
                plan.getPlanType() == 2 && plan.getBlindFlag() == 1 && "WH01-A".equals(plan.getScopePrefix())));
    }

    @Test
    void createPlanRejectsScopePlanWithoutPrefix() {
        enableWarehouse();

        ServiceException exception = assertThrows(ServiceException.class,
                () -> inventoryPlanService.createPlan(createRequest(2, 0, " "), "planner"));

        assertEquals("范围盘点必须指定库位编码前缀", exception.getMessage());
        verifyNoInteractions(planMapper);
    }

    @Test
    void createPlanRejectsInvalidPlanType() {
        enableWarehouse();

        assertThrows(ServiceException.class,
                () -> inventoryPlanService.createPlan(createRequest(3, 0, null), "planner"));

        verifyNoInteractions(planMapper);
    }

    @Test
    void startPlanLocksScopeStockAndGeneratesPendingDetails() {
        WmsInventoryPlan plan = plan("PD001", 1, 2, "WH01-A");
        when(planMapper.selectPlanByNoForUpdate("PD001")).thenReturn(plan);
        when(stockMapper.selectByLocationPrefixForUpdate(1L, "WH01-A"))
                .thenReturn(List.of(stock("WH01-A-001", 2L, "", 5), stock("WH01-A-002", 2L, "B01", 3)));
        when(detailMapper.batchInsertDetails(anyList())).thenReturn(2);
        when(planMapper.updatePlanStatus("PD001", 1, 2)).thenReturn(1);

        inventoryPlanService.startPlan("PD001");

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<WmsInventoryDetail>> detailsCaptor = ArgumentCaptor.forClass(List.class);
        verify(detailMapper).batchInsertDetails(detailsCaptor.capture());
        List<WmsInventoryDetail> details = detailsCaptor.getValue();
        assertEquals(2, details.size());
        assertEquals("PD001", details.get(0).getPlanNo());
        assertEquals("WH01-A-001", details.get(0).getLocationCode());
        assertEquals(5, details.get(0).getBookQty());
        assertEquals("B01", details.get(1).getBatchNo());
        assertEquals(3, details.get(1).getBookQty());
        assertEquals(1, details.get(1).getStatus());
        verify(planMapper).updatePlanStatus("PD001", 1, 2);
    }

    @Test
    void startPlanUsesEmptyPrefixForFullInventory() {
        WmsInventoryPlan plan = plan("PD001", 1, 1, null);
        when(planMapper.selectPlanByNoForUpdate("PD001")).thenReturn(plan);
        when(stockMapper.selectByLocationPrefixForUpdate(1L, ""))
                .thenReturn(List.of(stock("WH01-A-001", 2L, "", 5)));
        when(detailMapper.batchInsertDetails(anyList())).thenReturn(1);
        when(planMapper.updatePlanStatus("PD001", 1, 2)).thenReturn(1);

        inventoryPlanService.startPlan("PD001");

        verify(stockMapper).selectByLocationPrefixForUpdate(1L, "");
    }

    @Test
    void startPlanRejectsEmptyScope() {
        WmsInventoryPlan plan = plan("PD001", 1, 2, "WH09");
        when(planMapper.selectPlanByNoForUpdate("PD001")).thenReturn(plan);
        when(stockMapper.selectByLocationPrefixForUpdate(1L, "WH09")).thenReturn(List.of());

        ServiceException exception = assertThrows(ServiceException.class,
                () -> inventoryPlanService.startPlan("PD001"));

        assertEquals("盘点范围内无库存", exception.getMessage());
        verifyNoInteractions(detailMapper);
        verify(planMapper, never()).updatePlanStatus(anyString(), anyInt(), anyInt());
    }

    @Test
    void submitDetailRequiresReasonWhenDiffExists() {
        lockProcessingPlan("PD001");
        when(detailMapper.selectDetailByIdForUpdate(10L)).thenReturn(detail(10L, "PD001", 5, null, 1));

        ServiceException exception = assertThrows(ServiceException.class,
                () -> inventoryPlanService.submitDetail("PD001", 10L, submitRequest(3, " "), "counter"));

        assertEquals("实盘与账面不一致时必须填写差异原因", exception.getMessage());
        verify(detailMapper, never()).submitDetail(any(), any(), any(), any(), any());
    }

    @Test
    void submitDetailRecordsActualQtyAndReason() {
        lockProcessingPlan("PD001");
        when(detailMapper.selectDetailByIdForUpdate(10L)).thenReturn(detail(10L, "PD001", 5, null, 1));
        when(detailMapper.submitDetail(eq(10L), eq(3), eq("破损"), eq("counter"), any())).thenReturn(1);

        inventoryPlanService.submitDetail("PD001", 10L, submitRequest(3, "破损"), "counter");

        verify(detailMapper).submitDetail(eq(10L), eq(3), eq("破损"), eq("counter"), any());
    }

    @Test
    void submitDetailRejectsDetailFromOtherPlan() {
        lockProcessingPlan("PD001");
        when(detailMapper.selectDetailByIdForUpdate(10L)).thenReturn(detail(10L, "PD002", 5, null, 1));

        ServiceException exception = assertThrows(ServiceException.class,
                () -> inventoryPlanService.submitDetail("PD001", 10L, submitRequest(3, "破损"), "counter"));

        assertEquals("盘点明细不属于该盘点计划", exception.getMessage());
        verify(detailMapper, never()).submitDetail(any(), any(), any(), any(), any());
    }

    @Test
    void adjustDetailAppliesStockAdjustForDiff() {
        lockProcessingPlan("PD001");
        when(detailMapper.selectDetailByIdForUpdate(10L)).thenReturn(detail(10L, "PD001", 5, 8, 2));
        when(detailMapper.adjustDetail(eq(10L), eq("keeper"), any())).thenReturn(1);

        inventoryPlanService.adjustDetail("PD001", 10L, "keeper");

        ArgumentCaptor<WmsStockAdjustCommand> commandCaptor = ArgumentCaptor.forClass(WmsStockAdjustCommand.class);
        verify(stockService).adjust(commandCaptor.capture());
        WmsStockAdjustCommand command = commandCaptor.getValue();
        assertEquals(1L, command.getWarehouseId());
        assertEquals("WH01-A-001", command.getLocationCode());
        assertEquals(2L, command.getItemId());
        assertEquals("", command.getBatchNo());
        assertEquals(5, command.getBookQty());
        assertEquals(8, command.getActualQty());
        assertEquals("PD001", command.getBizNo());
        assertEquals("keeper", command.getOperator());
        verify(detailMapper).adjustDetail(eq(10L), eq("keeper"), any());
    }

    @Test
    void adjustDetailSkipsStockAdjustWhenNoDiff() {
        lockProcessingPlan("PD001");
        when(detailMapper.selectDetailByIdForUpdate(10L)).thenReturn(detail(10L, "PD001", 5, 5, 2));
        when(detailMapper.adjustDetail(eq(10L), eq("keeper"), any())).thenReturn(1);

        inventoryPlanService.adjustDetail("PD001", 10L, "keeper");

        verifyNoInteractions(stockService);
        verify(detailMapper).adjustDetail(eq(10L), eq("keeper"), any());
    }

    @Test
    void adjustDetailRejectsUncountedDetail() {
        lockProcessingPlan("PD001");
        when(detailMapper.selectDetailByIdForUpdate(10L)).thenReturn(detail(10L, "PD001", 5, null, 1));

        assertThrows(ServiceException.class, () -> inventoryPlanService.adjustDetail("PD001", 10L, "keeper"));

        verifyNoInteractions(stockService);
        verify(detailMapper, never()).adjustDetail(any(), any(), any());
    }

    @Test
    void finishPlanBlocksWhenPendingDetailExists() {
        lockProcessingPlan("PD001");
        when(detailMapper.countByPlanNoAndStatus("PD001", 1)).thenReturn(1);

        ServiceException exception = assertThrows(ServiceException.class,
                () -> inventoryPlanService.finishPlan("PD001"));

        assertEquals("存在未盘点明细，不能完成盘点", exception.getMessage());
        verify(planMapper, never()).finishPlan(anyString(), any());
    }

    @Test
    void finishPlanBlocksWhenDiffNotAdjusted() {
        lockProcessingPlan("PD001");
        when(detailMapper.countByPlanNoAndStatus("PD001", 1)).thenReturn(0);
        when(detailMapper.countDiffByPlanNo("PD001")).thenReturn(1);

        ServiceException exception = assertThrows(ServiceException.class,
                () -> inventoryPlanService.finishPlan("PD001"));

        assertEquals("存在未调整库存的差异明细，不能完成盘点", exception.getMessage());
        verify(planMapper, never()).finishPlan(anyString(), any());
    }

    @Test
    void finishPlanMarksZeroDiffDetailsAndCompletes() {
        lockProcessingPlan("PD001");
        when(detailMapper.countByPlanNoAndStatus("PD001", 1)).thenReturn(0);
        when(detailMapper.countDiffByPlanNo("PD001")).thenReturn(0);
        when(planMapper.finishPlan(eq("PD001"), any())).thenReturn(1);

        inventoryPlanService.finishPlan("PD001");

        verify(detailMapper).updateStatusByPlanNo("PD001", 2, 3);
        verify(planMapper).finishPlan(eq("PD001"), any());
    }

    @Test
    void cancelPlanBlocksWhenAnyDetailAdjusted() {
        lockProcessingPlan("PD001");
        when(detailMapper.countByPlanNoAndStatus("PD001", 3)).thenReturn(1);

        ServiceException exception = assertThrows(ServiceException.class,
                () -> inventoryPlanService.cancelPlan("PD001"));

        assertEquals("已有明细调整库存，不能取消盘点计划", exception.getMessage());
        verify(planMapper, never()).updatePlanStatus(anyString(), anyInt(), anyInt());
    }

    @Test
    void cancelPlanMarksWaitingPlanCancelled() {
        WmsInventoryPlan plan = plan("PD001", 1, 1, null);
        when(planMapper.selectPlanByNoForUpdate("PD001")).thenReturn(plan);
        when(detailMapper.countByPlanNoAndStatus("PD001", 3)).thenReturn(0);
        when(planMapper.updatePlanStatus("PD001", 1, 4)).thenReturn(1);

        inventoryPlanService.cancelPlan("PD001");

        verify(planMapper).updatePlanStatus("PD001", 1, 4);
    }

    @Test
    void getPlanHidesBookQtyForBlindPlanUntilCompleted() {
        WmsInventoryPlan plan = plan("PD001", 1, 1, null);
        plan.setBlindFlag(1);
        plan.setStatus(2);
        when(planMapper.selectPlanById(1L)).thenReturn(plan);
        WmsInventoryDetail counted = detail(10L, "PD001", 5, 3, 2);
        counted.setDiffQty(-2);
        when(detailMapper.selectDetailsByPlanNo("PD001")).thenReturn(List.of(counted));

        WmsInventoryPlan result = inventoryPlanService.getPlan(1L);

        assertEquals(1, result.getDetails().size());
        assertNull(result.getDetails().get(0).getBookQty());
        assertNull(result.getDetails().get(0).getDiffQty());
        assertEquals(3, result.getDetails().get(0).getActualQty());
    }

    @Test
    void getPlanShowsBookQtyForCompletedBlindPlan() {
        WmsInventoryPlan plan = plan("PD001", 1, 1, null);
        plan.setBlindFlag(1);
        plan.setStatus(3);
        when(planMapper.selectPlanById(1L)).thenReturn(plan);
        when(detailMapper.selectDetailsByPlanNo("PD001")).thenReturn(List.of(detail(10L, "PD001", 5, 3, 2)));

        WmsInventoryPlan result = inventoryPlanService.getPlan(1L);

        assertEquals(5, result.getDetails().get(0).getBookQty());
    }

    private void lockProcessingPlan(String planNo) {
        WmsInventoryPlan plan = plan(planNo, 2, 1, null);
        when(planMapper.selectPlanByNoForUpdate(planNo)).thenReturn(plan);
    }

    private void enableWarehouse() {
        WmsWarehouse warehouse = new WmsWarehouse();
        warehouse.setId(1L);
        warehouse.setStatus(1);
        when(warehouseMapper.selectWarehouseById(1L)).thenReturn(warehouse);
    }

    private static WmsInventoryPlan plan(String planNo, int status, int planType, String scopePrefix) {
        WmsInventoryPlan plan = new WmsInventoryPlan();
        plan.setPlanNo(planNo);
        plan.setWarehouseId(1L);
        plan.setPlanType(planType);
        plan.setBlindFlag(0);
        plan.setScopePrefix(scopePrefix);
        plan.setStatus(status);
        return plan;
    }

    private static WmsInventoryDetail detail(Long id, String planNo, int bookQty, Integer actualQty, int status) {
        WmsInventoryDetail detail = new WmsInventoryDetail();
        detail.setId(id);
        detail.setPlanNo(planNo);
        detail.setLocationCode("WH01-A-001");
        detail.setItemId(2L);
        detail.setBatchNo("");
        detail.setBookQty(bookQty);
        detail.setActualQty(actualQty);
        detail.setStatus(status);
        return detail;
    }

    private static WmsStock stock(String locationCode, Long itemId, String batchNo, int qty) {
        WmsStock stock = new WmsStock();
        stock.setWarehouseId(1L);
        stock.setLocationCode(locationCode);
        stock.setItemId(itemId);
        stock.setBatchNo(batchNo);
        stock.setQty(qty);
        stock.setLockedQty(0);
        return stock;
    }

    private static WmsInventoryPlanCreateRequest createRequest(int planType, int blindFlag, String scopePrefix) {
        WmsInventoryPlanCreateRequest request = new WmsInventoryPlanCreateRequest();
        request.setWarehouseId(1L);
        request.setPlanType(planType);
        request.setBlindFlag(blindFlag);
        request.setScopePrefix(scopePrefix);
        return request;
    }

    private static WmsInventorySubmitRequest submitRequest(int actualQty, String reason) {
        WmsInventorySubmitRequest request = new WmsInventorySubmitRequest();
        request.setActualQty(actualQty);
        request.setReason(reason);
        return request;
    }
}
