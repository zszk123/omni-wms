package com.ruoyi.wms.service;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.wms.domain.WmsItem;
import com.ruoyi.wms.domain.WmsLocation;
import com.ruoyi.wms.domain.WmsStockMove;
import com.ruoyi.wms.domain.WmsWarehouse;
import com.ruoyi.wms.domain.dto.WmsStockMoveCommand;
import com.ruoyi.wms.domain.dto.WmsStockMoveCreateRequest;
import com.ruoyi.wms.mapper.WmsItemMapper;
import com.ruoyi.wms.mapper.WmsLocationMapper;
import com.ruoyi.wms.mapper.WmsStockMoveMapper;
import com.ruoyi.wms.mapper.WmsWarehouseMapper;
import com.ruoyi.wms.service.impl.WmsStockMoveServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.ArgumentCaptor;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WmsStockMoveServiceTest {

    @Mock
    private WmsStockMoveMapper stockMoveMapper;

    @Mock
    private WmsWarehouseMapper warehouseMapper;

    @Mock
    private WmsItemMapper itemMapper;

    @Mock
    private WmsLocationMapper locationMapper;

    @Mock
    private IWmsStockService stockService;

    @InjectMocks
    private WmsStockMoveServiceImpl stockMoveService;

    @Test
    void createMoveExecutesStockMoveThenRecordsMove() {
        enableWarehouseAndItem();
        when(locationMapper.selectEnabledByCode("WH01-A-001")).thenReturn(location("WH01-A-001"));
        when(locationMapper.selectEnabledByCode("WH01-A-002")).thenReturn(location("WH01-A-002"));
        when(stockMoveMapper.insertStockMove(any(WmsStockMove.class))).thenReturn(1);

        String moveNo = stockMoveService.createMove(request("WH01-A-001", "WH01-A-002", 2), "worker");

        assertTrue(moveNo.startsWith("YK"));
        ArgumentCaptor<WmsStockMoveCommand> commandCaptor = ArgumentCaptor.forClass(WmsStockMoveCommand.class);
        verify(stockService).move(commandCaptor.capture());
        WmsStockMoveCommand command = commandCaptor.getValue();
        assertEquals(1L, command.getWarehouseId());
        assertEquals(2L, command.getItemId());
        assertEquals("", command.getBatchNo());
        assertEquals("WH01-A-001", command.getFromLocation());
        assertEquals("WH01-A-002", command.getToLocation());
        assertEquals(2, command.getQty());
        assertEquals(moveNo, command.getBizNo());
        assertEquals("worker", command.getOperator());
        ArgumentCaptor<WmsStockMove> moveCaptor = ArgumentCaptor.forClass(WmsStockMove.class);
        verify(stockMoveMapper).insertStockMove(moveCaptor.capture());
        WmsStockMove move = moveCaptor.getValue();
        assertEquals(moveNo, move.getMoveNo());
        assertEquals(2, move.getMoveQty());
        assertEquals("WH01-A-002", move.getToLocation());
        assertEquals("worker", move.getMoveUser());
    }

    @Test
    void createMoveRejectsDisabledWarehouseWithoutTouchingStock() {
        WmsWarehouse warehouse = new WmsWarehouse();
        warehouse.setId(1L);
        warehouse.setStatus(0);
        when(warehouseMapper.selectWarehouseById(1L)).thenReturn(warehouse);

        assertThrows(ServiceException.class,
                () -> stockMoveService.createMove(request("WH01-A-001", "WH01-A-002", 2), "worker"));

        verifyNoInteractions(stockService, stockMoveMapper);
    }

    @Test
    void createMoveRejectsLocationFromOtherWarehouse() {
        enableWarehouseAndItem();
        WmsLocation foreign = location("WH01-A-001");
        foreign.setWarehouseId(9L);
        when(locationMapper.selectEnabledByCode("WH01-A-001")).thenReturn(foreign);
        when(locationMapper.selectEnabledByCode("WH01-A-002")).thenReturn(location("WH01-A-002"));

        ServiceException exception = assertThrows(ServiceException.class,
                () -> stockMoveService.createMove(request("WH01-A-001", "WH01-A-002", 2), "worker"));

        assertEquals("原库位和目标库位必须属于该仓库", exception.getMessage());
        verifyNoInteractions(stockService, stockMoveMapper);
    }

    @Test
    void createMoveRejectsSameLocation() {
        enableWarehouseAndItem();
        when(locationMapper.selectEnabledByCode("WH01-A-001")).thenReturn(location("WH01-A-001"));

        ServiceException exception = assertThrows(ServiceException.class,
                () -> stockMoveService.createMove(request("WH01-A-001", "WH01-A-001", 2), "worker"));

        assertEquals("原库位和目标库位不能相同", exception.getMessage());
        verifyNoInteractions(stockService, stockMoveMapper);
    }

    @Test
    void createMoveRejectsFailedRecordInsert() {
        enableWarehouseAndItem();
        when(locationMapper.selectEnabledByCode("WH01-A-001")).thenReturn(location("WH01-A-001"));
        when(locationMapper.selectEnabledByCode("WH01-A-002")).thenReturn(location("WH01-A-002"));
        when(stockMoveMapper.insertStockMove(any(WmsStockMove.class))).thenReturn(0);

        assertThrows(ServiceException.class,
                () -> stockMoveService.createMove(request("WH01-A-001", "WH01-A-002", 2), "worker"));

        verify(stockService).move(any(WmsStockMoveCommand.class));
    }

    @Test
    void queryDelegatesToMapper() {
        WmsStockMove move = new WmsStockMove();
        when(stockMoveMapper.selectStockMoveById(1L)).thenReturn(move);
        when(stockMoveMapper.selectStockMoveList(move)).thenReturn(List.of(move));

        assertSame(move, stockMoveService.getMove(1L));
        assertEquals(1, stockMoveService.listMoves(move).size());
    }

    private void enableWarehouseAndItem() {
        WmsWarehouse warehouse = new WmsWarehouse();
        warehouse.setId(1L);
        warehouse.setStatus(1);
        when(warehouseMapper.selectWarehouseById(1L)).thenReturn(warehouse);
        WmsItem item = new WmsItem();
        item.setId(2L);
        item.setStatus(1);
        when(itemMapper.selectItemById(2L)).thenReturn(item);
    }

    private static WmsLocation location(String locationCode) {
        WmsLocation location = new WmsLocation();
        location.setLocationCode(locationCode);
        location.setWarehouseId(1L);
        location.setStatus(1);
        return location;
    }

    private static WmsStockMoveCreateRequest request(String fromLocation, String toLocation, int qty) {
        WmsStockMoveCreateRequest request = new WmsStockMoveCreateRequest();
        request.setWarehouseId(1L);
        request.setItemId(2L);
        request.setFromLocation(fromLocation);
        request.setToLocation(toLocation);
        request.setQty(qty);
        return request;
    }
}
