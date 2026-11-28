package com.ruoyi.wms.service;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.wms.domain.WmsCheckTask;
import com.ruoyi.wms.domain.WmsOutOrder;
import com.ruoyi.wms.domain.WmsPickTask;
import com.ruoyi.wms.domain.WmsShip;
import com.ruoyi.wms.domain.dto.WmsShipCreateRequest;
import com.ruoyi.wms.domain.dto.WmsShipPackageRequest;
import com.ruoyi.wms.domain.dto.WmsShipResult;
import com.ruoyi.wms.domain.dto.WmsStockAllocation;
import com.ruoyi.wms.mapper.WmsCheckTaskMapper;
import com.ruoyi.wms.mapper.WmsOutOrderMapper;
import com.ruoyi.wms.mapper.WmsPickTaskMapper;
import com.ruoyi.wms.mapper.WmsShipMapper;
import com.ruoyi.wms.service.impl.WmsShipServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.math.BigDecimal;
import java.util.Collections;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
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
class WmsShipServiceTest {

    @Mock
    private WmsShipMapper shipMapper;

    @Mock
    private WmsOutOrderMapper outOrderMapper;

    @Mock
    private WmsCheckTaskMapper checkTaskMapper;

    @Mock
    private WmsPickTaskMapper pickTaskMapper;

    @Mock
    private IWmsStockService stockService;

    @InjectMocks
    private WmsShipServiceImpl shipService;

    @Test
    void createRejectsMissingOrder() {
        when(outOrderMapper.selectByNoForUpdate("CK001")).thenReturn(null);

        ServiceException error = assertThrows(ServiceException.class,
                () -> shipService.createShip(request("CK001", packageItem("SF001")), "shipper"));

        assertEquals("出库单不存在", error.getMessage());
        verifyNoInteractions(shipMapper, stockService);
    }

    @Test
    void createRejectsShippedOrder() {
        when(outOrderMapper.selectByNoForUpdate("CK001")).thenReturn(order(6));

        ServiceException error = assertThrows(ServiceException.class,
                () -> shipService.createShip(request("CK001", packageItem("SF001")), "shipper"));

        assertEquals("订单已发运，请勿重复发运", error.getMessage());
        verifyNoInteractions(stockService);
    }

    @Test
    void createRejectsCancelledOrder() {
        when(outOrderMapper.selectByNoForUpdate("CK001")).thenReturn(order(7));

        ServiceException error = assertThrows(ServiceException.class,
                () -> shipService.createShip(request("CK001", packageItem("SF001")), "shipper"));

        assertEquals("订单已取消", error.getMessage());
        verifyNoInteractions(stockService);
    }

    @Test
    void createRejectsOrderWithAbnormalCheck() {
        when(outOrderMapper.selectByNoForUpdate("CK001")).thenReturn(order(4));
        WmsCheckTask abnormal = new WmsCheckTask();
        abnormal.setStatus(3);
        when(checkTaskMapper.selectByOrderNo("CK001")).thenReturn(List.of(abnormal));

        ServiceException error = assertThrows(ServiceException.class,
                () -> shipService.createShip(request("CK001", packageItem("SF001")), "shipper"));

        assertEquals("复核异常，不能发货", error.getMessage());
        verifyNoInteractions(stockService);
    }

    @Test
    void createRejectsOrderNotChecked() {
        when(outOrderMapper.selectByNoForUpdate("CK001")).thenReturn(order(3));

        ServiceException error = assertThrows(ServiceException.class,
                () -> shipService.createShip(request("CK001", packageItem("SF001")), "shipper"));

        assertEquals("订单非已复核", error.getMessage());
        verifyNoInteractions(stockService);
    }

    @Test
    void createRejectsDuplicateTrackingNoWithinRequest() {
        when(outOrderMapper.selectByNoForUpdate("CK001")).thenReturn(order(5));

        ServiceException error = assertThrows(ServiceException.class,
                () -> shipService.createShip(request("CK001", packageItem("SF001"), packageItem("SF001")),
                        "shipper"));

        assertEquals("运单号重复：SF001", error.getMessage());
        verifyNoInteractions(stockService);
    }

    @Test
    void createRejectsExistingTrackingNo() {
        when(outOrderMapper.selectByNoForUpdate("CK001")).thenReturn(order(5));
        when(shipMapper.selectByTrackingNo("SF001")).thenReturn(new WmsShip());

        ServiceException error = assertThrows(ServiceException.class,
                () -> shipService.createShip(request("CK001", packageItem("SF001")), "shipper"));

        assertEquals("运单号重复：SF001", error.getMessage());
        verifyNoInteractions(stockService);
    }

    @Test
    void createRejectsOrderWithoutFinishedPickTasks() {
        when(outOrderMapper.selectByNoForUpdate("CK001")).thenReturn(order(5));
        when(shipMapper.selectByTrackingNo("SF001")).thenReturn(null);
        when(pickTaskMapper.selectByOrderNo("CK001")).thenReturn(Collections.emptyList());

        ServiceException error = assertThrows(ServiceException.class,
                () -> shipService.createShip(request("CK001", packageItem("SF001")), "shipper"));

        assertEquals("订单没有可发货的拣货任务", error.getMessage());
        verifyNoInteractions(stockService);
    }

    @Test
    void createShipsStockAndPersistsPackages() {
        when(outOrderMapper.selectByNoForUpdate("CK001")).thenReturn(order(5));
        when(shipMapper.selectByTrackingNo("SF001")).thenReturn(null);
        when(shipMapper.selectByTrackingNo("SF002")).thenReturn(null);
        WmsPickTask picked = pickTask(3, 6);
        WmsPickTask cancelled = pickTask(4, 3);
        when(pickTaskMapper.selectByOrderNo("CK001")).thenReturn(List.of(picked, cancelled));
        when(shipMapper.insertShip(any())).thenReturn(1);
        when(outOrderMapper.updateStatus("CK001", 6)).thenReturn(1);

        WmsShipResult result = shipService.createShip(
                request("CK001", packageItem("SF001"), packageItem("SF002")), "shipper");

        @SuppressWarnings("unchecked")
        ArgumentCaptor<List<WmsStockAllocation>> allocationCaptor = ArgumentCaptor.forClass(List.class);
        verify(stockService).ship(eq(1L), eq("CK001"), allocationCaptor.capture(), eq("shipper"));
        assertEquals(1, allocationCaptor.getValue().size());
        assertEquals(6, allocationCaptor.getValue().get(0).getQty());

        ArgumentCaptor<WmsShip> shipCaptor = ArgumentCaptor.forClass(WmsShip.class);
        verify(shipMapper, times(2)).insertShip(shipCaptor.capture());
        List<WmsShip> ships = shipCaptor.getAllValues();
        assertTrue(ships.get(0).getShipNo().startsWith("FY"));
        assertEquals("SF001", ships.get(0).getTrackingNo());
        assertEquals("SF002", ships.get(1).getTrackingNo());
        assertEquals(2, result.getShipNos().size());
        assertNotNull(result.getShipTime());
        assertEquals(ships.get(0).getShipTime(), ships.get(1).getShipTime());
        verify(outOrderMapper).updateStatus("CK001", 6);
    }

    @Test
    void createFailsWhenShipInsertFails() {
        when(outOrderMapper.selectByNoForUpdate("CK001")).thenReturn(order(5));
        when(shipMapper.selectByTrackingNo("SF001")).thenReturn(null);
        when(pickTaskMapper.selectByOrderNo("CK001")).thenReturn(List.of(pickTask(3, 6)));
        when(shipMapper.insertShip(any())).thenReturn(0);

        ServiceException error = assertThrows(ServiceException.class,
                () -> shipService.createShip(request("CK001", packageItem("SF001")), "shipper"));

        assertEquals("发运单保存失败", error.getMessage());
        verify(outOrderMapper, never()).updateStatus(any(), any());
    }

    private WmsShipCreateRequest request(String orderNo, WmsShipPackageRequest... packages) {
        WmsShipCreateRequest request = new WmsShipCreateRequest();
        request.setOrderNo(orderNo);
        request.setPackages(List.of(packages));
        return request;
    }

    private WmsShipPackageRequest packageItem(String trackingNo) {
        WmsShipPackageRequest packageRequest = new WmsShipPackageRequest();
        packageRequest.setCarrier("顺丰");
        packageRequest.setTrackingNo(trackingNo);
        packageRequest.setWeight(new BigDecimal("1.5"));
        return packageRequest;
    }

    private WmsOutOrder order(int status) {
        WmsOutOrder order = new WmsOutOrder();
        order.setOrderNo("CK001");
        order.setWarehouseId(1L);
        order.setStatus(status);
        return order;
    }

    private WmsPickTask pickTask(int status, int qty) {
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
}
