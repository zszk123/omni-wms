package com.ruoyi.wms.service;

import com.ruoyi.wms.domain.WmsZone;
import java.util.List;

public interface IWmsZoneService {
    WmsZone selectZoneById(Long id);
    List<WmsZone> selectZoneList(WmsZone zone);
    int insertZone(WmsZone zone);
    int updateZone(WmsZone zone);
    int deleteZoneById(Long id);
    int deleteZoneByIds(Long[] ids);
}
