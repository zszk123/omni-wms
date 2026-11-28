package com.ruoyi.wms.domain.vo;

import com.ruoyi.wms.domain.WmsWarehouse;
import java.util.ArrayList;
import java.util.List;

/** 仓库三级树节点 */
public class WmsWarehouseTreeVo {
    private final Long id;
    private final String warehouseCode;
    private final String warehouseName;
    private final Integer status;
    private final List<WmsZoneTreeVo> zones = new ArrayList<>();

    public WmsWarehouseTreeVo(WmsWarehouse warehouse) {
        this.id = warehouse.getId();
        this.warehouseCode = warehouse.getWarehouseCode();
        this.warehouseName = warehouse.getWarehouseName();
        this.status = warehouse.getStatus();
    }

    public Long getId() { return id; }
    public String getWarehouseCode() { return warehouseCode; }
    public String getWarehouseName() { return warehouseName; }
    public Integer getStatus() { return status; }
    public List<WmsZoneTreeVo> getZones() { return zones; }
}
