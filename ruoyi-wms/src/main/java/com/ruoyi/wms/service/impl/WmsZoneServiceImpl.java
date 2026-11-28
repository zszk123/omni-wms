package com.ruoyi.wms.service.impl;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.wms.domain.WmsZone;
import com.ruoyi.wms.mapper.WmsLocationMapper;
import com.ruoyi.wms.mapper.WmsWarehouseMapper;
import com.ruoyi.wms.mapper.WmsZoneMapper;
import com.ruoyi.wms.service.IWmsZoneService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;

@Service
public class WmsZoneServiceImpl implements IWmsZoneService {
    @Autowired private WmsZoneMapper zoneMapper;
    @Autowired private WmsWarehouseMapper warehouseMapper;
    @Autowired private WmsLocationMapper locationMapper;

    @Override
    public WmsZone selectZoneById(Long id) {
        return zoneMapper.selectZoneById(id);
    }

    @Override
    public List<WmsZone> selectZoneList(WmsZone zone) {
        return zoneMapper.selectZoneList(zone);
    }

    @Override
    public int insertZone(WmsZone zone) {
        checkZoneCodeUnique(zone.getZoneCode(), null);
        checkWarehouseExists(zone.getWarehouseId());
        return zoneMapper.insertZone(zone);
    }

    @Override
    public int updateZone(WmsZone zone) {
        checkZoneCodeUnique(zone.getZoneCode(), zone.getId());
        checkWarehouseExists(zone.getWarehouseId());
        return zoneMapper.updateZone(zone);
    }

    @Override
    public int deleteZoneById(Long id) {
        return deleteZoneByIds(new Long[]{id});
    }

    @Override
    public int deleteZoneByIds(Long[] ids) {
        for (Long id : ids) {
            if (locationMapper.countLocationByZoneId(id) > 0) {
                throw new ServiceException("库区下存在库位，不能删除");
            }
        }
        return zoneMapper.deleteZoneByIds(ids);
    }

    private void checkWarehouseExists(Long warehouseId) {
        if (warehouseMapper.selectWarehouseById(warehouseId) == null) {
            throw new ServiceException("所属仓库不存在");
        }
    }

    private void checkZoneCodeUnique(String code, Long excludeId) {
        if (zoneMapper.countZoneCode(code, excludeId) > 0) {
            throw new ServiceException("库区编码已存在，请重新输入");
        }
    }
}
