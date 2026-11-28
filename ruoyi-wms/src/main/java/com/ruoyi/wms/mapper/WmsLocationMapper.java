package com.ruoyi.wms.mapper;

import com.ruoyi.wms.domain.WmsLocation;
import org.apache.ibatis.annotations.Param;
import java.util.List;

public interface WmsLocationMapper {
    WmsLocation selectLocationById(Long id);
    List<WmsLocation> selectLocationList(WmsLocation location);
    int insertLocation(WmsLocation location);
    int updateLocation(WmsLocation location);
    int deleteLocationById(Long id);
    int deleteLocationByIds(Long[] ids);
    int countLocationCode(@Param("locationCode") String locationCode, @Param("excludeId") Long excludeId);
    int countLocationByZoneId(Long zoneId);
    int updateLocationStatus(@Param("id") Long id, @Param("status") Integer status);
}
