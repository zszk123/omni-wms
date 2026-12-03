package com.ruoyi.wms.service;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.wms.domain.WmsStockSnapshot;
import com.ruoyi.wms.mapper.WmsStockSnapshotMapper;
import com.ruoyi.wms.service.impl.WmsStockSnapshotServiceImpl;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.List;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

@ExtendWith(MockitoExtension.class)
class WmsStockSnapshotServiceTest {

    @Mock
    private WmsStockSnapshotMapper stockSnapshotMapper;

    @InjectMocks
    private WmsStockSnapshotServiceImpl stockSnapshotService;

    @Test
    void generateUsesTodayWhenDateIsNull() {
        when(stockSnapshotMapper.insertOrUpdateFromStock(LocalDate.now())).thenReturn(12);

        assertEquals(12, stockSnapshotService.generateSnapshot(null));

        verify(stockSnapshotMapper).insertOrUpdateFromStock(LocalDate.now());
    }

    @Test
    void generateRejectsPastAndFutureDate() {
        assertThrows(ServiceException.class,
                () -> stockSnapshotService.generateSnapshot(LocalDate.now().minusDays(1)));
        assertThrows(ServiceException.class,
                () -> stockSnapshotService.generateSnapshot(LocalDate.now().plusDays(1)));

        verifyNoInteractions(stockSnapshotMapper);
    }

    @Test
    void queryDelegatesToMapper() {
        WmsStockSnapshot snapshot = new WmsStockSnapshot();
        when(stockSnapshotMapper.selectStockSnapshotById(1L)).thenReturn(snapshot);
        when(stockSnapshotMapper.selectStockSnapshotList(snapshot)).thenReturn(List.of(snapshot));

        assertSame(snapshot, stockSnapshotService.selectStockSnapshotById(1L));
        assertEquals(1, stockSnapshotService.selectStockSnapshotList(snapshot).size());
    }
}
