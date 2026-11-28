package com.ruoyi.wms.service;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.wms.domain.WmsCheckTask;
import com.ruoyi.wms.domain.WmsOutOrder;
import com.ruoyi.wms.domain.WmsPickTask;
import com.ruoyi.wms.domain.WmsWave;
import com.ruoyi.wms.domain.dto.WmsPickResult;
import com.ruoyi.wms.mapper.WmsCheckTaskMapper;
import com.ruoyi.wms.mapper.WmsOutOrderMapper;
import com.ruoyi.wms.mapper.WmsPickTaskMapper;
import com.ruoyi.wms.mapper.WmsWaveMapper;
import com.ruoyi.wms.service.impl.WmsPickTaskServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WmsPickTaskServiceTest {

    @Mock
    private WmsPickTaskMapper pickTaskMapper;

    @Mock
    private WmsOutOrderMapper outOrderMapper;

    @Mock
    private WmsWaveMapper waveMapper;

    @Mock
    private WmsCheckTaskMapper checkTaskMapper;

    @InjectMocks
    private WmsPickTaskServiceImpl pickTaskService;

    @Test
    void startRejectsMissingTask() {
        when(pickTaskMapper.selectByNoForUpdate("JH001")).thenReturn(null);

        ServiceException error = assertThrows(ServiceException.class,
                () -> pickTaskService.start("JH001", "picker"));

        assertEquals("拣货任务不存在", error.getMessage());
        verifyNoInteractions(outOrderMapper, waveMapper);
    }

    @Test
    void startRejectsTaskWithoutWave() {
        WmsPickTask task = task(1);
        task.setWaveNo(null);
        when(pickTaskMapper.selectByNoForUpdate("JH001")).thenReturn(task);

        ServiceException error = assertThrows(ServiceException.class,
                () -> pickTaskService.start("JH001", "picker"));

        assertEquals("拣货任务未加入波次", error.getMessage());
        verifyNoInteractions(outOrderMapper);
    }

    @Test
    void startMovesOrderAndWaveToPicking() {
        when(pickTaskMapper.selectByNoForUpdate("JH001")).thenReturn(task(1));
        when(outOrderMapper.selectByNoForUpdate("CK001")).thenReturn(order(2));
        when(pickTaskMapper.startTask("JH001", "picker")).thenReturn(1);
        when(outOrderMapper.updateStatus("CK001", 3)).thenReturn(1);
        when(waveMapper.selectByNoForUpdate("BC001")).thenReturn(wave(1));
        when(waveMapper.updateStatus("BC001", 2)).thenReturn(1);

        WmsPickResult result = pickTaskService.start("JH001", "picker");

        assertEquals("JH001", result.getTaskNo());
        assertEquals(3, result.getOrderStatus());
        verify(pickTaskMapper).startTask("JH001", "picker");
        verify(outOrderMapper).updateStatus("CK001", 3);
        verify(waveMapper).updateStatus("BC001", 2);
    }

    @Test
    void startKeepsOrderPickingWhenAlreadyPicking() {
        when(pickTaskMapper.selectByNoForUpdate("JH001")).thenReturn(task(1));
        when(outOrderMapper.selectByNoForUpdate("CK001")).thenReturn(order(3));
        when(pickTaskMapper.startTask("JH001", "picker")).thenReturn(1);
        when(waveMapper.selectByNoForUpdate("BC001")).thenReturn(wave(2));

        pickTaskService.start("JH001", "picker");

        verify(outOrderMapper, never()).updateStatus(any(), any());
        verify(waveMapper, never()).updateStatus(any(), any());
    }

    @Test
    void completeRejectsPickedQtyMismatch() {
        when(pickTaskMapper.selectByNoForUpdate("JH001")).thenReturn(task(2));

        ServiceException error = assertThrows(ServiceException.class,
                () -> pickTaskService.complete("JH001", 5, "picker"));

        assertEquals("实拣数量必须等于应拣数量", error.getMessage());
        verify(pickTaskMapper, never()).completeTask(any(), any(), any());
    }

    @Test
    void completeRejectsOtherOperator() {
        WmsPickTask task = task(2);
        task.setPickUser("other");
        when(pickTaskMapper.selectByNoForUpdate("JH001")).thenReturn(task);

        ServiceException error = assertThrows(ServiceException.class,
                () -> pickTaskService.complete("JH001", 6, "picker"));

        assertEquals("只能由拣货人完成任务", error.getMessage());
    }

    @Test
    void completeLastTaskCreatesCheckTask() {
        when(pickTaskMapper.selectByNoForUpdate("JH001")).thenReturn(task(2));
        when(pickTaskMapper.completeTask(any(), any(), any())).thenReturn(1);
        when(outOrderMapper.selectByNoForUpdate("CK001")).thenReturn(order(3));
        when(pickTaskMapper.countUnfinishedByOrder("CK001")).thenReturn(0);
        when(pickTaskMapper.sumCompletedQtyByOrder("CK001")).thenReturn(6);
        when(outOrderMapper.updateStatus("CK001", 4)).thenReturn(1);
        when(waveMapper.selectByNoForUpdate("BC001")).thenReturn(wave(2));
        when(pickTaskMapper.countUnfinishedByWave("BC001")).thenReturn(1);

        WmsPickResult result = pickTaskService.complete("JH001", 6, "picker");

        ArgumentCaptor<WmsCheckTask> captor = ArgumentCaptor.forClass(WmsCheckTask.class);
        verify(checkTaskMapper).insertCheckTask(captor.capture());
        WmsCheckTask checkTask = captor.getValue();
        assertTrue(checkTask.getCheckNo().startsWith("FH"));
        assertEquals("CK001", checkTask.getOrderNo());
        assertEquals(6, checkTask.getCheckQty());
        assertEquals(1, checkTask.getStatus());
        assertEquals(4, result.getOrderStatus());
        assertEquals(checkTask.getCheckNo(), result.getCheckNo());
    }

    @Test
    void completeTaskKeepsOrderStatusWhenTasksRemain() {
        when(pickTaskMapper.selectByNoForUpdate("JH001")).thenReturn(task(2));
        when(pickTaskMapper.completeTask(any(), any(), any())).thenReturn(1);
        when(outOrderMapper.selectByNoForUpdate("CK001")).thenReturn(order(3));
        when(pickTaskMapper.countUnfinishedByOrder("CK001")).thenReturn(1);
        when(waveMapper.selectByNoForUpdate("BC001")).thenReturn(wave(2));
        when(pickTaskMapper.countUnfinishedByWave("BC001")).thenReturn(1);

        WmsPickResult result = pickTaskService.complete("JH001", 6, "picker");

        assertEquals(3, result.getOrderStatus());
        verify(checkTaskMapper, never()).insertCheckTask(any());
        verify(outOrderMapper, never()).updateStatus(any(), any());
    }

    @Test
    void completeLastWaveTaskFinishesWave() {
        when(pickTaskMapper.selectByNoForUpdate("JH001")).thenReturn(task(2));
        when(pickTaskMapper.completeTask(any(), any(), any())).thenReturn(1);
        when(outOrderMapper.selectByNoForUpdate("CK001")).thenReturn(order(3));
        when(pickTaskMapper.countUnfinishedByOrder("CK001")).thenReturn(1);
        when(waveMapper.selectByNoForUpdate("BC001")).thenReturn(wave(2));
        when(pickTaskMapper.countUnfinishedByWave("BC001")).thenReturn(0);
        when(waveMapper.updateStatus("BC001", 3)).thenReturn(1);

        pickTaskService.complete("JH001", 6, "picker");

        verify(waveMapper).updateStatus("BC001", 3);
    }

    private WmsPickTask task(int status) {
        WmsPickTask task = new WmsPickTask();
        task.setTaskNo("JH001");
        task.setOrderNo("CK001");
        task.setWaveNo("BC001");
        task.setPickQty(6);
        task.setStatus(status);
        task.setPickUser("picker");
        return task;
    }

    private WmsOutOrder order(int status) {
        WmsOutOrder order = new WmsOutOrder();
        order.setOrderNo("CK001");
        order.setStatus(status);
        return order;
    }

    private WmsWave wave(int status) {
        WmsWave wave = new WmsWave();
        wave.setWaveNo("BC001");
        wave.setStatus(status);
        return wave;
    }
}
