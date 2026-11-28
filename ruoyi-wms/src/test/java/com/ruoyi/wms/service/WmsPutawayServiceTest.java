package com.ruoyi.wms.service;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.wms.domain.WmsLocation;
import com.ruoyi.wms.domain.WmsPutawayTask;
import com.ruoyi.wms.domain.WmsReceive;
import com.ruoyi.wms.domain.WmsReturnIn;
import com.ruoyi.wms.domain.dto.WmsPutawayResult;
import com.ruoyi.wms.domain.dto.WmsStockChangeCommand;
import com.ruoyi.wms.mapper.WmsLocationMapper;
import com.ruoyi.wms.mapper.WmsPutawayTaskMapper;
import com.ruoyi.wms.mapper.WmsReceiveMapper;
import com.ruoyi.wms.mapper.WmsReturnInMapper;
import com.ruoyi.wms.service.impl.WmsPutawayServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WmsPutawayServiceTest {

    @Mock
    private WmsPutawayTaskMapper putawayTaskMapper;

    @Mock
    private WmsLocationMapper locationMapper;

    @Mock
    private WmsReceiveMapper receiveMapper;

    @Mock
    private WmsReturnInMapper returnInMapper;

    @Mock
    private IWmsStockService stockService;

    @InjectMocks
    private WmsPutawayServiceImpl putawayService;

    @Test
    void claimRejectsMissingTask() {
        when(putawayTaskMapper.selectByNoForUpdate("SJ001")).thenReturn(null);

        ServiceException error = assertThrows(ServiceException.class,
                () -> putawayService.claim("SJ001", "picker"));

        assertEquals("上架任务不存在", error.getMessage());
    }

    @Test
    void claimRejectsTaskNotWaiting() {
        when(putawayTaskMapper.selectByNoForUpdate("SJ001")).thenReturn(task(2, 1, "SH001"));

        ServiceException error = assertThrows(ServiceException.class,
                () -> putawayService.claim("SJ001", "picker"));

        assertEquals("上架任务状态不允许领取", error.getMessage());
        verify(putawayTaskMapper, never()).claimTask(any(), any());
    }

    @Test
    void claimMarksTaskProcessing() {
        WmsPutawayTask task = task(1, 1, "SH001");
        when(putawayTaskMapper.selectByNoForUpdate("SJ001")).thenReturn(task);
        when(putawayTaskMapper.claimTask("SJ001", "picker")).thenReturn(1);

        WmsPutawayResult result = putawayService.claim("SJ001", "picker");

        assertEquals("SJ001", result.getTaskNo());
        assertEquals(2, result.getStatus());
        assertEquals(1, result.getSourceType());
        assertEquals("SH001", result.getSourceNo());
        verify(putawayTaskMapper).claimTask("SJ001", "picker");
    }

    @Test
    void completeRejectsTaskNotProcessing() {
        when(putawayTaskMapper.selectByNoForUpdate("SJ001")).thenReturn(task(1, 1, "SH001"));

        ServiceException error = assertThrows(ServiceException.class,
                () -> putawayService.complete("SJ001", "A-01-01", "picker"));

        assertEquals("上架任务状态不允许完成", error.getMessage());
        verifyNoInteractions(locationMapper, receiveMapper, returnInMapper, stockService);
    }

    @Test
    void completeRejectsOtherOperator() {
        WmsPutawayTask task = task(2, 1, "SH001");
        task.setAssignUser("other");
        when(putawayTaskMapper.selectByNoForUpdate("SJ001")).thenReturn(task);

        ServiceException error = assertThrows(ServiceException.class,
                () -> putawayService.complete("SJ001", "A-01-01", "picker"));

        assertEquals("只能由领取人完成上架", error.getMessage());
        verifyNoInteractions(stockService);
    }

    @Test
    void completeRejectsMissingLocation() {
        when(putawayTaskMapper.selectByNoForUpdate("SJ001")).thenReturn(task(2, 1, "SH001"));
        when(locationMapper.selectEnabledByCode("A-01-01")).thenReturn(null);

        ServiceException error = assertThrows(ServiceException.class,
                () -> putawayService.complete("SJ001", "A-01-01", "picker"));

        assertEquals("库位不存在或已停用", error.getMessage());
        verifyNoInteractions(stockService);
    }

    @Test
    void completeRejectsLocationFromOtherWarehouse() {
        when(putawayTaskMapper.selectByNoForUpdate("SJ001")).thenReturn(task(2, 1, "SH001"));
        when(locationMapper.selectEnabledByCode("A-01-01")).thenReturn(location(9L));
        when(receiveMapper.selectByNoForUpdate("SH001")).thenReturn(receive(2, 1L));

        ServiceException error = assertThrows(ServiceException.class,
                () -> putawayService.complete("SJ001", "A-01-01", "picker"));

        assertEquals("库位不属于来源仓库", error.getMessage());
        verifyNoInteractions(stockService);
    }

    @Test
    void completeReceiveIncreasesStockAndFinishesSource() {
        when(putawayTaskMapper.selectByNoForUpdate("SJ001")).thenReturn(task(2, 1, "SH001"));
        when(locationMapper.selectEnabledByCode("A-01-01")).thenReturn(location(1L));
        when(receiveMapper.selectByNoForUpdate("SH001")).thenReturn(receive(2, 1L));
        when(putawayTaskMapper.completeTask(any(), any(), any(), any())).thenReturn(1);
        when(putawayTaskMapper.countUnfinishedBySource(1, "SH001")).thenReturn(0);
        when(receiveMapper.updateReceiveStatus("SH001", 3)).thenReturn(1);

        WmsPutawayResult result = putawayService.complete("SJ001", "A-01-01", "picker");

        ArgumentCaptor<WmsStockChangeCommand> captor = ArgumentCaptor.forClass(WmsStockChangeCommand.class);
        verify(stockService).increase(captor.capture());
        WmsStockChangeCommand command = captor.getValue();
        assertEquals(1L, command.getWarehouseId());
        assertEquals("A-01-01", command.getLocationCode());
        assertEquals(2L, command.getItemId());
        assertEquals("B1", command.getBatchNo());
        assertEquals(5, command.getQty());
        assertEquals("SJ001", command.getBizNo());
        assertEquals("picker", command.getOperator());
        assertEquals(3, result.getSourceStatus());
    }

    @Test
    void completeReceiveKeepsSourcePendingWhenOtherTasksRemain() {
        when(putawayTaskMapper.selectByNoForUpdate("SJ001")).thenReturn(task(2, 1, "SH001"));
        when(locationMapper.selectEnabledByCode("A-01-01")).thenReturn(location(1L));
        when(receiveMapper.selectByNoForUpdate("SH001")).thenReturn(receive(2, 1L));
        when(putawayTaskMapper.completeTask(any(), any(), any(), any())).thenReturn(1);
        when(putawayTaskMapper.countUnfinishedBySource(1, "SH001")).thenReturn(2);

        WmsPutawayResult result = putawayService.complete("SJ001", "A-01-01", "picker");

        assertEquals(2, result.getSourceStatus());
        verify(receiveMapper, never()).updateReceiveStatus(any(), any());
    }

    @Test
    void completeReturnFinishesReturnIn() {
        when(putawayTaskMapper.selectByNoForUpdate("SJ001")).thenReturn(task(2, 2, "TH001"));
        when(locationMapper.selectEnabledByCode("A-01-01")).thenReturn(location(1L));
        when(returnInMapper.selectByNoForUpdate("TH001")).thenReturn(returnIn());
        when(putawayTaskMapper.completeTask(any(), any(), any(), any())).thenReturn(1);
        when(putawayTaskMapper.countUnfinishedBySource(2, "TH001")).thenReturn(0);
        when(returnInMapper.updateStatus("TH001", 3)).thenReturn(1);

        WmsPutawayResult result = putawayService.complete("SJ001", "A-01-01", "picker");

        assertEquals(3, result.getSourceStatus());
        verify(returnInMapper).updateStatus("TH001", 3);
        verifyNoInteractions(receiveMapper);
    }

    @Test
    void getTaskDelegatesToMapper() {
        WmsPutawayTask expected = new WmsPutawayTask();
        when(putawayTaskMapper.selectPutawayTaskById(1L)).thenReturn(expected);

        assertSame(expected, putawayService.getTask(1L));
    }

    private WmsPutawayTask task(int status, int sourceType, String sourceNo) {
        WmsPutawayTask task = new WmsPutawayTask();
        task.setTaskNo("SJ001");
        task.setSourceType(sourceType);
        task.setSourceNo(sourceNo);
        task.setItemId(2L);
        task.setBatchNo("B1");
        task.setQty(5);
        task.setStatus(status);
        task.setAssignUser("picker");
        return task;
    }

    private WmsLocation location(Long warehouseId) {
        WmsLocation location = new WmsLocation();
        location.setLocationCode("A-01-01");
        location.setWarehouseId(warehouseId);
        return location;
    }

    private WmsReceive receive(int status, Long warehouseId) {
        WmsReceive receive = new WmsReceive();
        receive.setReceiveNo("SH001");
        receive.setStatus(status);
        receive.setWarehouseId(warehouseId);
        return receive;
    }

    private WmsReturnIn returnIn() {
        WmsReturnIn returnIn = new WmsReturnIn();
        returnIn.setReturnNo("TH001");
        returnIn.setStatus(2);
        returnIn.setWarehouseId(1L);
        return returnIn;
    }
}
