package com.ruoyi.wms.service.impl;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.wms.domain.WmsOutOrder;
import com.ruoyi.wms.domain.WmsWarehouse;
import com.ruoyi.wms.domain.WmsWave;
import com.ruoyi.wms.domain.dto.WmsWaveCreateRequest;
import com.ruoyi.wms.mapper.WmsOutOrderMapper;
import com.ruoyi.wms.mapper.WmsPickTaskMapper;
import com.ruoyi.wms.mapper.WmsWarehouseMapper;
import com.ruoyi.wms.mapper.WmsWaveMapper;
import com.ruoyi.wms.service.IWmsWaveService;
import com.ruoyi.wms.service.support.WmsNoGenerator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;

/**
 * 波次服务实现
 */
@Service
public class WmsWaveServiceImpl implements IWmsWaveService {
    /** 启用状态 */
    private static final int STATUS_ENABLED = 1;
    /** 订单状态：已分配 */
    private static final int ORDER_STATUS_ALLOCATED = 2;
    /** 波次状态：待拣货 */
    private static final int WAVE_STATUS_WAITING = 1;

    @Autowired
    private WmsWaveMapper waveMapper;

    @Autowired
    private WmsOutOrderMapper outOrderMapper;

    @Autowired
    private WmsPickTaskMapper pickTaskMapper;

    @Autowired
    private WmsWarehouseMapper warehouseMapper;

    @Override
    @Transactional
    public String createWave(WmsWaveCreateRequest request, String username) {
        WmsWarehouse warehouse = warehouseMapper.selectWarehouseById(request.getWarehouseId());
        if (warehouse == null || !Integer.valueOf(STATUS_ENABLED).equals(warehouse.getStatus())) {
            throw new ServiceException("仓库不存在或已停用");
        }

        Set<String> orderNos = new LinkedHashSet<>(request.getOrderNos());
        for (String orderNo : orderNos) {
            WmsOutOrder order = outOrderMapper.selectOrderByNo(orderNo);
            if (order == null) {
                throw new ServiceException("出库单不存在");
            }
            if (!request.getWarehouseId().equals(order.getWarehouseId())) {
                throw new ServiceException("订单不属于所选仓库");
            }
            if (!Integer.valueOf(ORDER_STATUS_ALLOCATED).equals(order.getStatus())) {
                throw new ServiceException("订单状态不允许生成波次");
            }
            if (pickTaskMapper.countUnwavedByOrder(orderNo) == 0) {
                throw new ServiceException("订单没有可加入波次的拣货任务");
            }
        }

        WmsWave wave = new WmsWave();
        wave.setWaveNo(WmsNoGenerator.next("BC"));
        wave.setWarehouseId(request.getWarehouseId());
        wave.setStatus(WAVE_STATUS_WAITING);
        wave.setCreateBy(username);
        waveMapper.insertWave(wave);

        for (String orderNo : orderNos) {
            if (pickTaskMapper.assignWaveByOrder(orderNo, wave.getWaveNo()) == 0) {
                throw new ServiceException("拣货任务加入波次失败");
            }
        }
        return wave.getWaveNo();
    }

    @Override
    public WmsWave getWave(Long id) {
        WmsWave wave = waveMapper.selectWaveById(id);
        if (wave == null) {
            return null;
        }
        wave.setPickTasks(pickTaskMapper.selectByWaveNo(wave.getWaveNo()));
        return wave;
    }

    @Override
    public List<WmsWave> listWaves(WmsWave query) {
        return waveMapper.selectWaveList(query);
    }
}
