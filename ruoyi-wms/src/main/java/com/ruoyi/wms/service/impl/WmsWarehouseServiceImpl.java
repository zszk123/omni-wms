package com.ruoyi.wms.service.impl;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.wms.domain.WmsLocation;
import com.ruoyi.wms.domain.WmsWarehouse;
import com.ruoyi.wms.domain.WmsZone;
import com.ruoyi.wms.domain.vo.WmsWarehouseTreeVo;
import com.ruoyi.wms.domain.vo.WmsZoneTreeVo;
import com.ruoyi.wms.mapper.WmsLocationMapper;
import com.ruoyi.wms.mapper.WmsWarehouseMapper;
import com.ruoyi.wms.mapper.WmsZoneMapper;
import com.ruoyi.wms.service.IWmsWarehouseService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

@Service
public class WmsWarehouseServiceImpl implements IWmsWarehouseService {
    @Autowired private WmsWarehouseMapper warehouseMapper;
    @Autowired private WmsZoneMapper zoneMapper;
    @Autowired private WmsLocationMapper locationMapper;

    @Override
    public WmsWarehouse selectWarehouseById(Long id) {
        return warehouseMapper.selectWarehouseById(id);
    }

    @Override
    public List<WmsWarehouse> selectWarehouseList(WmsWarehouse warehouse) {
        return warehouseMapper.selectWarehouseList(warehouse);
    }

    @Override
    public List<WmsWarehouseTreeVo> selectWarehouseTree() {
        List<WmsWarehouse> warehouses = warehouseMapper.selectWarehouseList(new WmsWarehouse());
        List<WmsZone> zones = zoneMapper.selectZoneList(new WmsZone());
        List<WmsLocation> locations = locationMapper.selectLocationList(new WmsLocation());

        Map<Long, WmsWarehouseTreeVo> warehouseMap = new LinkedHashMap<>();
        Map<Long, WmsZoneTreeVo> zoneMap = new LinkedHashMap<>();
        for (WmsWarehouse warehouse : warehouses) {
            warehouseMap.put(warehouse.getId(), new WmsWarehouseTreeVo(warehouse));
        }
        for (WmsZone zone : zones) {
            WmsZoneTreeVo zoneNode = new WmsZoneTreeVo(zone);
            zoneMap.put(zone.getId(), zoneNode);
            WmsWarehouseTreeVo warehouseNode = warehouseMap.get(zone.getWarehouseId());
            if (warehouseNode != null) {
                warehouseNode.getZones().add(zoneNode);
            }
        }
        for (WmsLocation location : locations) {
            WmsZoneTreeVo zoneNode = zoneMap.get(location.getZoneId());
            if (zoneNode != null) {
                zoneNode.getLocations().add(location);
            }
        }
        return new ArrayList<>(warehouseMap.values());
    }

    @Override
    public int insertWarehouse(WmsWarehouse warehouse) {
        checkWarehouseCodeUnique(warehouse.getWarehouseCode(), null);
        return warehouseMapper.insertWarehouse(warehouse);
    }

    @Override
    public int updateWarehouse(WmsWarehouse warehouse) {
        checkWarehouseCodeUnique(warehouse.getWarehouseCode(), warehouse.getId());
        return warehouseMapper.updateWarehouse(warehouse);
    }

    @Override
    public int deleteWarehouseById(Long id) {
        return deleteWarehouseByIds(new Long[]{id});
    }

    @Override
    public int deleteWarehouseByIds(Long[] ids) {
        for (Long id : ids) {
            if (zoneMapper.countZoneByWarehouseId(id) > 0) {
                throw new ServiceException("仓库下存在库区，不能删除");
            }
        }
        return warehouseMapper.deleteWarehouseByIds(ids);
    }

    private void checkWarehouseCodeUnique(String code, Long excludeId) {
        if (warehouseMapper.countWarehouseCode(code, excludeId) > 0) {
            throw new ServiceException("仓库编码已存在，请重新输入");
        }
    }
}
