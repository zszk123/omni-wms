package com.ruoyi.wms.mapper;

import com.ruoyi.wms.domain.WmsZone;
import org.apache.ibatis.annotations.Param;
import java.util.List;

public interface WmsZoneMapper {
    WmsZone selectZoneById(Long id);
    List<WmsZone> selectZoneList(WmsZone zone);
    int insertZone(WmsZone zone);
    int updateZone(WmsZone zone);
    int deleteZoneById(Long id);
    int deleteZoneByIds(Long[] ids);
    int countZoneCode(@Param("zoneCode") String zoneCode, @Param("excludeId") Long excludeId);
    int countZoneByWarehouseId(Long warehouseId);
}
