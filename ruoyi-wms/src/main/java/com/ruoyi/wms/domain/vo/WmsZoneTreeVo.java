package com.ruoyi.wms.domain.vo;

import com.ruoyi.wms.domain.WmsLocation;
import com.ruoyi.wms.domain.WmsZone;
import java.util.ArrayList;
import java.util.List;

/** 库区树节点 */
public class WmsZoneTreeVo {
    private final Long id;
    private final String zoneCode;
    private final String zoneName;
    private final Integer zoneType;
    private final Integer status;
    private final List<WmsLocation> locations = new ArrayList<>();

    public WmsZoneTreeVo(WmsZone zone) {
        this.id = zone.getId();
        this.zoneCode = zone.getZoneCode();
        this.zoneName = zone.getZoneName();
        this.zoneType = zone.getZoneType();
        this.status = zone.getStatus();
    }

    public Long getId() { return id; }
    public String getZoneCode() { return zoneCode; }
    public String getZoneName() { return zoneName; }
    public Integer getZoneType() { return zoneType; }
    public Integer getStatus() { return status; }
    public List<WmsLocation> getLocations() { return locations; }
}
