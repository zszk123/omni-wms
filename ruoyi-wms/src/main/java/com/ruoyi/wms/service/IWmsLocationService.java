package com.ruoyi.wms.service;

import com.ruoyi.wms.domain.WmsLocation;
import java.util.List;

public interface IWmsLocationService {
    WmsLocation selectLocationById(Long id);
    List<WmsLocation> selectLocationList(WmsLocation location);
    int insertLocation(WmsLocation location);
    int updateLocation(WmsLocation location);
    int deleteLocationById(Long id);
    int deleteLocationByIds(Long[] ids);
    int changeLocationStatus(Long id, Integer status);
}
