package com.ruoyi.wms.service;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.wms.domain.WmsLocation;
import com.ruoyi.wms.domain.WmsZone;
import com.ruoyi.wms.mapper.WmsLocationMapper;
import com.ruoyi.wms.mapper.WmsZoneMapper;
import com.ruoyi.wms.service.impl.WmsLocationServiceImpl;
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
class WmsLocationServiceTest {

    @Mock private WmsLocationMapper locationMapper;
    @Mock private WmsZoneMapper zoneMapper;
    @InjectMocks private WmsLocationServiceImpl locationService;

    @Test
    void insertLocationRejectsMismatchedWarehouseAndZone() {
        WmsLocation location = new WmsLocation();
        location.setLocationCode("WH01-A-001");
        location.setWarehouseId(1L);
        location.setZoneId(2L);
        WmsZone zone = new WmsZone();
        zone.setId(2L);
        zone.setWarehouseId(3L);
        when(locationMapper.countLocationCode("WH01-A-001", null)).thenReturn(0);
        when(zoneMapper.selectZoneById(2L)).thenReturn(zone);

        ServiceException exception = assertThrows(ServiceException.class,
                () -> locationService.insertLocation(location));

        assertEquals("库位所属仓库与库区不一致", exception.getMessage());
        verify(locationMapper, never()).insertLocation(location);
    }

    @Test
    void changeLocationStatusOnlyUpdatesStatus() {
        when(locationMapper.updateLocationStatus(1L, 0)).thenReturn(1);

        int rows = locationService.changeLocationStatus(1L, 0);

        assertEquals(1, rows);
        verify(locationMapper).updateLocationStatus(1L, 0);
    }

    @Test
    void insertLocationRejectsDuplicateCode() {
        WmsLocation location = location(null, "WH01-A-001");
        when(locationMapper.countLocationCode("WH01-A-001", null)).thenReturn(1);

        ServiceException exception = assertThrows(ServiceException.class,
                () -> locationService.insertLocation(location));

        assertEquals("库位编码已存在，请重新输入", exception.getMessage());
        verify(locationMapper, never()).insertLocation(location);
    }

    @Test
    void insertLocationWithUniqueCodeSucceeds() {
        WmsLocation location = location(null, "WH01-A-001");
        when(locationMapper.countLocationCode("WH01-A-001", null)).thenReturn(0);
        when(zoneMapper.selectZoneById(2L)).thenReturn(parentZone());
        when(locationMapper.insertLocation(location)).thenReturn(1);

        assertEquals(1, locationService.insertLocation(location));
        verify(locationMapper).insertLocation(location);
    }

    @Test
    void updateLocationRejectsCodeUsedByAnotherLocation() {
        WmsLocation location = location(3L, "WH01-A-002");
        when(locationMapper.countLocationCode("WH01-A-002", 3L)).thenReturn(1);

        ServiceException exception = assertThrows(ServiceException.class,
                () -> locationService.updateLocation(location));

        assertEquals("库位编码已存在，请重新输入", exception.getMessage());
        verify(locationMapper, never()).updateLocation(location);
    }

    @Test
    void updateLocationWithUnchangedCodeSucceeds() {
        WmsLocation location = location(3L, "WH01-A-001");
        when(locationMapper.countLocationCode("WH01-A-001", 3L)).thenReturn(0);
        when(zoneMapper.selectZoneById(2L)).thenReturn(parentZone());
        when(locationMapper.updateLocation(location)).thenReturn(1);

        assertEquals(1, locationService.updateLocation(location));
        verify(locationMapper).countLocationCode("WH01-A-001", 3L);
        verify(locationMapper).updateLocation(location);
    }

    private WmsLocation location(Long id, String code) {
        WmsLocation location = new WmsLocation();
        location.setId(id);
        location.setLocationCode(code);
        location.setWarehouseId(1L);
        location.setZoneId(2L);
        return location;
    }

    private WmsZone parentZone() {
        WmsZone zone = new WmsZone();
        zone.setId(2L);
        zone.setWarehouseId(1L);
        return zone;
    }
}
