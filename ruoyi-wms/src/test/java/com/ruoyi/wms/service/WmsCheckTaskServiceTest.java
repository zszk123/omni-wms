package com.ruoyi.wms.service;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.wms.domain.WmsCheckTask;
import com.ruoyi.wms.domain.WmsOutOrder;
import com.ruoyi.wms.domain.dto.WmsCheckResult;
import com.ruoyi.wms.mapper.WmsCheckTaskMapper;
import com.ruoyi.wms.mapper.WmsOutOrderMapper;
import com.ruoyi.wms.service.impl.WmsCheckTaskServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Date;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WmsCheckTaskServiceTest {

    @Mock
    private WmsCheckTaskMapper checkTaskMapper;

    @Mock
    private WmsOutOrderMapper outOrderMapper;

    @InjectMocks
    private WmsCheckTaskServiceImpl checkTaskService;

    @Test
    void submitRejectsMissingTask() {
        when(checkTaskMapper.selectByNoForUpdate("FH001")).thenReturn(null);

        ServiceException error = assertThrows(ServiceException.class,
                () -> checkTaskService.submit("FH001", 6, null, "checker"));

        assertEquals("复核任务不存在", error.getMessage());
        verifyNoInteractions(outOrderMapper);
    }

    @Test
    void submitRejectsTaskNotWaiting() {
        when(checkTaskMapper.selectByNoForUpdate("FH001")).thenReturn(task(2, 6));

        ServiceException error = assertThrows(ServiceException.class,
                () -> checkTaskService.submit("FH001", 6, null, "checker"));

        assertEquals("复核任务状态不允许复核", error.getMessage());
        verifyNoInteractions(outOrderMapper);
    }

    @Test
    void submitRejectsOrderNotChecking() {
        when(checkTaskMapper.selectByNoForUpdate("FH001")).thenReturn(task(1, 6));
        when(outOrderMapper.selectByNoForUpdate("CK001")).thenReturn(order(3));

        ServiceException error = assertThrows(ServiceException.class,
                () -> checkTaskService.submit("FH001", 6, null, "checker"));

        assertEquals("订单非待复核", error.getMessage());
        verify(checkTaskMapper, never()).submitCheckTask(any(), any(), any(), any(), any(), any());
    }

    @Test
    void submitRejectsMismatchWithoutRemark() {
        when(checkTaskMapper.selectByNoForUpdate("FH001")).thenReturn(task(1, 6));
        when(outOrderMapper.selectByNoForUpdate("CK001")).thenReturn(order(4));

        ServiceException error = assertThrows(ServiceException.class,
                () -> checkTaskService.submit("FH001", 5, "  ", "checker"));

        assertEquals("数量不一致时必须填写异常说明", error.getMessage());
        verify(checkTaskMapper, never()).submitCheckTask(any(), any(), any(), any(), any(), any());
    }

    @Test
    void submitMatchingQtyFinishesOrder() {
        when(checkTaskMapper.selectByNoForUpdate("FH001")).thenReturn(task(1, 6));
        when(outOrderMapper.selectByNoForUpdate("CK001")).thenReturn(order(4));
        when(checkTaskMapper.submitCheckTask(eq("FH001"), eq(6), eq("checker"), eq(2), any(),
                any(Date.class))).thenReturn(1);
        when(outOrderMapper.updateStatus("CK001", 5)).thenReturn(1);

        WmsCheckResult result = checkTaskService.submit("FH001", 6, null, "checker");

        assertEquals("FH001", result.getCheckNo());
        assertEquals(2, result.getStatus());
        assertEquals(5, result.getOrderStatus());
        verify(outOrderMapper).updateStatus("CK001", 5);
    }

    @Test
    void submitMismatchKeepsOrderChecking() {
        when(checkTaskMapper.selectByNoForUpdate("FH001")).thenReturn(task(1, 6));
        when(outOrderMapper.selectByNoForUpdate("CK001")).thenReturn(order(4));
        when(checkTaskMapper.submitCheckTask(eq("FH001"), eq(5), eq("checker"), eq(3), eq("少一件"),
                any(Date.class))).thenReturn(1);

        WmsCheckResult result = checkTaskService.submit("FH001", 5, "少一件", "checker");

        assertEquals(3, result.getStatus());
        assertEquals(4, result.getOrderStatus());
        verify(outOrderMapper, never()).updateStatus(any(), any());
    }

    private WmsCheckTask task(int status, int checkQty) {
        WmsCheckTask task = new WmsCheckTask();
        task.setCheckNo("FH001");
        task.setOrderNo("CK001");
        task.setCheckQty(checkQty);
        task.setStatus(status);
        return task;
    }

    private WmsOutOrder order(int status) {
        WmsOutOrder order = new WmsOutOrder();
        order.setOrderNo("CK001");
        order.setStatus(status);
        return order;
    }
}
