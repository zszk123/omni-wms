package com.ruoyi.wms.service;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.wms.domain.WmsLocation;
import com.ruoyi.wms.domain.WmsWarehouse;
import com.ruoyi.wms.domain.WmsZone;
import com.ruoyi.wms.domain.vo.WmsWarehouseTreeVo;
import com.ruoyi.wms.mapper.WmsLocationMapper;
import com.ruoyi.wms.mapper.WmsWarehouseMapper;
import com.ruoyi.wms.mapper.WmsZoneMapper;
import com.ruoyi.wms.service.impl.WmsWarehouseServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WmsWarehouseServiceTest {

    @Mock private WmsWarehouseMapper warehouseMapper;
    @Mock private WmsZoneMapper zoneMapper;
    @Mock private WmsLocationMapper locationMapper;
    @InjectMocks private WmsWarehouseServiceImpl warehouseService;

    @Test
    void warehouseTreeContainsZonesAndLocations() {
        WmsWarehouse warehouse = new WmsWarehouse();
        warehouse.setId(1L);
        warehouse.setWarehouseCode("WH01");
        WmsZone zone = new WmsZone();
        zone.setId(2L);
        zone.setWarehouseId(1L);
        WmsLocation location = new WmsLocation();
        location.setId(3L);
        location.setZoneId(2L);
        when(warehouseMapper.selectWarehouseList(any())).thenReturn(List.of(warehouse));
        when(zoneMapper.selectZoneList(any())).thenReturn(List.of(zone));
        when(locationMapper.selectLocationList(any())).thenReturn(List.of(location));

        List<WmsWarehouseTreeVo> tree = warehouseService.selectWarehouseTree();

        assertEquals(1, tree.size());
        assertEquals(2L, tree.get(0).getZones().get(0).getId());
        assertEquals(3L, tree.get(0).getZones().get(0).getLocations().get(0).getId());
    }

    @Test
    void deleteWarehouseRejectsExistingZones() {
        when(zoneMapper.countZoneByWarehouseId(1L)).thenReturn(1);

        ServiceException exception = assertThrows(ServiceException.class,
                () -> warehouseService.deleteWarehouseByIds(new Long[]{1L}));

        assertEquals("仓库下存在库区，不能删除", exception.getMessage());
        verify(warehouseMapper, never()).deleteWarehouseByIds(any());
    }

    @Test
    void insertWarehouseRejectsDuplicateCode() {
        WmsWarehouse warehouse = warehouse(1L, "WH01");
        when(warehouseMapper.countWarehouseCode("WH01", null)).thenReturn(1);

        ServiceException exception = assertThrows(ServiceException.class,
                () -> warehouseService.insertWarehouse(warehouse));

        assertEquals("仓库编码已存在，请重新输入", exception.getMessage());
        verify(warehouseMapper, never()).insertWarehouse(warehouse);
    }

    @Test
    void insertWarehouseWithUniqueCodeSucceeds() {
        WmsWarehouse warehouse = warehouse(null, "WH01");
        when(warehouseMapper.countWarehouseCode("WH01", null)).thenReturn(0);
        when(warehouseMapper.insertWarehouse(warehouse)).thenReturn(1);

        assertEquals(1, warehouseService.insertWarehouse(warehouse));
        verify(warehouseMapper).insertWarehouse(warehouse);
    }

    @Test
    void updateWarehouseRejectsCodeUsedByAnotherWarehouse() {
        WmsWarehouse warehouse = warehouse(1L, "WH02");
        when(warehouseMapper.countWarehouseCode("WH02", 1L)).thenReturn(1);

        ServiceException exception = assertThrows(ServiceException.class,
                () -> warehouseService.updateWarehouse(warehouse));

        assertEquals("仓库编码已存在，请重新输入", exception.getMessage());
        verify(warehouseMapper, never()).updateWarehouse(warehouse);
    }

    @Test
    void updateWarehouseWithUnchangedCodeSucceeds() {
        WmsWarehouse warehouse = warehouse(1L, "WH01");
        when(warehouseMapper.countWarehouseCode("WH01", 1L)).thenReturn(0);
        when(warehouseMapper.updateWarehouse(warehouse)).thenReturn(1);

        assertEquals(1, warehouseService.updateWarehouse(warehouse));
        verify(warehouseMapper).countWarehouseCode("WH01", 1L);
        verify(warehouseMapper).updateWarehouse(warehouse);
    }

    private WmsWarehouse warehouse(Long id, String code) {
        WmsWarehouse warehouse = new WmsWarehouse();
        warehouse.setId(id);
        warehouse.setWarehouseCode(code);
        return warehouse;
    }
}
