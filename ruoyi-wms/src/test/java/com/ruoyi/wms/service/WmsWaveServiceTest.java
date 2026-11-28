package com.ruoyi.wms.service;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.wms.domain.WmsOutOrder;
import com.ruoyi.wms.domain.WmsPickTask;
import com.ruoyi.wms.domain.WmsWarehouse;
import com.ruoyi.wms.domain.WmsWave;
import com.ruoyi.wms.domain.dto.WmsWaveCreateRequest;
import com.ruoyi.wms.mapper.WmsOutOrderMapper;
import com.ruoyi.wms.mapper.WmsPickTaskMapper;
import com.ruoyi.wms.mapper.WmsWarehouseMapper;
import com.ruoyi.wms.mapper.WmsWaveMapper;
import com.ruoyi.wms.service.impl.WmsWaveServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.Arrays;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WmsWaveServiceTest {

    @Mock
    private WmsWaveMapper waveMapper;

    @Mock
    private WmsOutOrderMapper outOrderMapper;

    @Mock
    private WmsPickTaskMapper pickTaskMapper;

    @Mock
    private WmsWarehouseMapper warehouseMapper;

    @InjectMocks
    private WmsWaveServiceImpl waveService;

    @Test
    void createWaveRejectsMissingWarehouse() {
        when(warehouseMapper.selectWarehouseById(1L)).thenReturn(null);

        ServiceException error = assertThrows(ServiceException.class,
                () -> waveService.createWave(request(1L, "CK001"), "creator"));

        assertEquals("仓库不存在或已停用", error.getMessage());
        verifyNoInteractions(waveMapper, outOrderMapper);
    }

    @Test
    void createWaveRejectsMissingOrder() {
        when(warehouseMapper.selectWarehouseById(1L)).thenReturn(warehouse());
        when(outOrderMapper.selectOrderByNo("CK001")).thenReturn(null);

        ServiceException error = assertThrows(ServiceException.class,
                () -> waveService.createWave(request(1L, "CK001"), "creator"));

        assertEquals("出库单不存在", error.getMessage());
        verify(waveMapper, never()).insertWave(any());
    }

    @Test
    void createWaveRejectsOrderFromOtherWarehouse() {
        when(warehouseMapper.selectWarehouseById(1L)).thenReturn(warehouse());
        WmsOutOrder order = order(2, 9L);
        when(outOrderMapper.selectOrderByNo("CK001")).thenReturn(order);

        ServiceException error = assertThrows(ServiceException.class,
                () -> waveService.createWave(request(1L, "CK001"), "creator"));

        assertEquals("订单不属于所选仓库", error.getMessage());
    }

    @Test
    void createWaveRejectsOrderNotAllocated() {
        when(warehouseMapper.selectWarehouseById(1L)).thenReturn(warehouse());
        when(outOrderMapper.selectOrderByNo("CK001")).thenReturn(order(1, 1L));

        ServiceException error = assertThrows(ServiceException.class,
                () -> waveService.createWave(request(1L, "CK001"), "creator"));

        assertEquals("订单状态不允许生成波次", error.getMessage());
    }

    @Test
    void createWaveRejectsOrderWithoutUnwavedTasks() {
        when(warehouseMapper.selectWarehouseById(1L)).thenReturn(warehouse());
        when(outOrderMapper.selectOrderByNo("CK001")).thenReturn(order(2, 1L));
        when(pickTaskMapper.countUnwavedByOrder("CK001")).thenReturn(0);

        ServiceException error = assertThrows(ServiceException.class,
                () -> waveService.createWave(request(1L, "CK001"), "creator"));

        assertEquals("订单没有可加入波次的拣货任务", error.getMessage());
    }

    @Test
    void createWaveAssignsTasksForEachDistinctOrder() {
        when(warehouseMapper.selectWarehouseById(1L)).thenReturn(warehouse());
        when(outOrderMapper.selectOrderByNo("CK001")).thenReturn(order(2, 1L));
        when(pickTaskMapper.countUnwavedByOrder("CK001")).thenReturn(2);
        when(pickTaskMapper.assignWaveByOrder(any(), any())).thenReturn(2);

        String waveNo = waveService.createWave(request(1L, "CK001", "CK001"), "creator");

        ArgumentCaptor<WmsWave> captor = ArgumentCaptor.forClass(WmsWave.class);
        verify(waveMapper).insertWave(captor.capture());
        WmsWave wave = captor.getValue();
        assertEquals(waveNo, wave.getWaveNo());
        assertTrue(waveNo.startsWith("BC"));
        assertEquals(1, wave.getStatus());
        assertEquals(1L, wave.getWarehouseId());
        assertEquals("creator", wave.getCreateBy());
        verify(pickTaskMapper, times(1)).assignWaveByOrder("CK001", waveNo);
    }

    @Test
    void getWaveFillsPickTasks() {
        WmsWave wave = new WmsWave();
        wave.setId(1L);
        wave.setWaveNo("BC001");
        when(waveMapper.selectWaveById(1L)).thenReturn(wave);
        List<WmsPickTask> tasks = List.of(new WmsPickTask());
        when(pickTaskMapper.selectByWaveNo("BC001")).thenReturn(tasks);

        WmsWave result = waveService.getWave(1L);

        assertEquals(tasks, result.getPickTasks());
    }

    private WmsWaveCreateRequest request(Long warehouseId, String... orderNos) {
        WmsWaveCreateRequest request = new WmsWaveCreateRequest();
        request.setWarehouseId(warehouseId);
        request.setOrderNos(Arrays.asList(orderNos));
        return request;
    }

    private WmsOutOrder order(int status, Long warehouseId) {
        WmsOutOrder order = new WmsOutOrder();
        order.setOrderNo("CK001");
        order.setWarehouseId(warehouseId);
        order.setStatus(status);
        return order;
    }

    private WmsWarehouse warehouse() {
        WmsWarehouse warehouse = new WmsWarehouse();
        warehouse.setId(1L);
        warehouse.setStatus(1);
        return warehouse;
    }
}
