package com.ruoyi.wms.service.impl;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.wms.domain.WmsLocation;
import com.ruoyi.wms.domain.WmsZone;
import com.ruoyi.wms.mapper.WmsLocationMapper;
import com.ruoyi.wms.mapper.WmsZoneMapper;
import com.ruoyi.wms.service.IWmsLocationService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;
import java.util.Objects;

@Service
public class WmsLocationServiceImpl implements IWmsLocationService {
    @Autowired private WmsLocationMapper locationMapper;
    @Autowired private WmsZoneMapper zoneMapper;

    @Override
    public WmsLocation selectLocationById(Long id) {
        return locationMapper.selectLocationById(id);
    }

    @Override
    public List<WmsLocation> selectLocationList(WmsLocation location) {
        return locationMapper.selectLocationList(location);
    }

    @Override
    public int insertLocation(WmsLocation location) {
        checkLocationCodeUnique(location.getLocationCode(), null);
        checkParentRelation(location);
        return locationMapper.insertLocation(location);
    }

    @Override
    public int updateLocation(WmsLocation location) {
        checkLocationCodeUnique(location.getLocationCode(), location.getId());
        checkParentRelation(location);
        return locationMapper.updateLocation(location);
    }

    @Override
    public int deleteLocationById(Long id) {
        return locationMapper.deleteLocationById(id);
    }

    @Override
    public int deleteLocationByIds(Long[] ids) {
        return locationMapper.deleteLocationByIds(ids);
    }

    @Override
    public int changeLocationStatus(Long id, Integer status) {
        if (id == null) {
            throw new ServiceException("库位ID不能为空");
        }
        if (status == null || (status != 0 && status != 1)) {
            throw new ServiceException("库位状态只能为0或1");
        }
        return locationMapper.updateLocationStatus(id, status);
    }

    private void checkParentRelation(WmsLocation location) {
        WmsZone zone = zoneMapper.selectZoneById(location.getZoneId());
        if (zone == null) {
            throw new ServiceException("所属库区不存在");
        }
        if (!Objects.equals(location.getWarehouseId(), zone.getWarehouseId())) {
            throw new ServiceException("库位所属仓库与库区不一致");
        }
    }

    private void checkLocationCodeUnique(String code, Long excludeId) {
        if (locationMapper.countLocationCode(code, excludeId) > 0) {
            throw new ServiceException("库位编码已存在，请重新输入");
        }
    }
}
