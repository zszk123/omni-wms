package com.ruoyi.wms.service;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.wms.domain.WmsZone;
import com.ruoyi.wms.mapper.WmsWarehouseMapper;
import com.ruoyi.wms.mapper.WmsZoneMapper;
import com.ruoyi.wms.service.impl.WmsZoneServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WmsZoneServiceTest {

    @Mock private WmsZoneMapper zoneMapper;
    @Mock private WmsWarehouseMapper warehouseMapper;
    @InjectMocks private WmsZoneServiceImpl zoneService;

    @Test
    void insertZoneRejectsMissingWarehouse() {
        WmsZone zone = new WmsZone();
        zone.setZoneCode("WH01-A");
        zone.setWarehouseId(99L);
        when(zoneMapper.countZoneCode("WH01-A", null)).thenReturn(0);
        when(warehouseMapper.selectWarehouseById(99L)).thenReturn(null);

        ServiceException exception = assertThrows(ServiceException.class,
                () -> zoneService.insertZone(zone));

        assertEquals("所属仓库不存在", exception.getMessage());
        verify(zoneMapper, never()).insertZone(zone);
    }

    @Test
    void insertZoneRejectsDuplicateCode() {
        WmsZone zone = zone(null, "WH01-A");
        when(zoneMapper.countZoneCode("WH01-A", null)).thenReturn(1);

        ServiceException exception = assertThrows(ServiceException.class,
                () -> zoneService.insertZone(zone));

        assertEquals("库区编码已存在，请重新输入", exception.getMessage());
        verify(zoneMapper, never()).insertZone(zone);
    }

    @Test
    void insertZoneWithUniqueCodeSucceeds() {
        WmsZone zone = zone(null, "WH01-A");
        when(zoneMapper.countZoneCode("WH01-A", null)).thenReturn(0);
        when(warehouseMapper.selectWarehouseById(1L)).thenReturn(new com.ruoyi.wms.domain.WmsWarehouse());
        when(zoneMapper.insertZone(zone)).thenReturn(1);

        assertEquals(1, zoneService.insertZone(zone));
        verify(zoneMapper).insertZone(zone);
    }

    @Test
    void updateZoneRejectsCodeUsedByAnotherZone() {
        WmsZone zone = zone(2L, "WH01-B");
        when(zoneMapper.countZoneCode("WH01-B", 2L)).thenReturn(1);

        ServiceException exception = assertThrows(ServiceException.class,
                () -> zoneService.updateZone(zone));

        assertEquals("库区编码已存在，请重新输入", exception.getMessage());
        verify(zoneMapper, never()).updateZone(zone);
    }

    @Test
    void updateZoneWithUnchangedCodeSucceeds() {
        WmsZone zone = zone(2L, "WH01-A");
        when(zoneMapper.countZoneCode("WH01-A", 2L)).thenReturn(0);
        when(warehouseMapper.selectWarehouseById(1L)).thenReturn(new com.ruoyi.wms.domain.WmsWarehouse());
        when(zoneMapper.updateZone(zone)).thenReturn(1);

        assertEquals(1, zoneService.updateZone(zone));
        verify(zoneMapper).countZoneCode("WH01-A", 2L);
        verify(zoneMapper).updateZone(zone);
    }

    private WmsZone zone(Long id, String code) {
        WmsZone zone = new WmsZone();
        zone.setId(id);
        zone.setZoneCode(code);
        zone.setWarehouseId(1L);
        return zone;
    }
}
