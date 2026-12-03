package com.ruoyi.wms.service.impl;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.wms.domain.WmsStockSnapshot;
import com.ruoyi.wms.mapper.WmsStockSnapshotMapper;
import com.ruoyi.wms.service.IWmsStockSnapshotService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDate;
import java.util.List;

/**
 * 库存快照服务实现
 */
@Service
public class WmsStockSnapshotServiceImpl implements IWmsStockSnapshotService {

    @Autowired
    private WmsStockSnapshotMapper stockSnapshotMapper;

    @Override
    @Transactional
    public int generateSnapshot(LocalDate snapshotDate) {
        LocalDate today = LocalDate.now();
        LocalDate targetDate = snapshotDate == null ? today : snapshotDate;
        // 过去无法追补、未来尚无库存，只允许对当天实时库存拍照
        if (!today.equals(targetDate)) {
            throw new ServiceException("仅允许生成当天库存快照");
        }
        return stockSnapshotMapper.insertOrUpdateFromStock(targetDate);
    }

    @Override
    public WmsStockSnapshot selectStockSnapshotById(Long id) {
        return stockSnapshotMapper.selectStockSnapshotById(id);
    }

    @Override
    public List<WmsStockSnapshot> selectStockSnapshotList(WmsStockSnapshot query) {
        return stockSnapshotMapper.selectStockSnapshotList(query);
    }
}
