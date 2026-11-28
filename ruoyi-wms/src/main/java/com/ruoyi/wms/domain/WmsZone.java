package com.ruoyi.wms.domain;

import com.ruoyi.common.core.domain.BaseEntity;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;

/** 库区对象 wms_zone */
public class WmsZone extends BaseEntity {
    private static final long serialVersionUID = 1L;

    private Long id;
    private String zoneCode;
    private String zoneName;
    private Long warehouseId;
    private Integer zoneType;
    private Integer status;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    @NotBlank(message = "库区编码不能为空")
    @Size(max = 16, message = "库区编码不能超过16个字符")
    public String getZoneCode() { return zoneCode; }
    public void setZoneCode(String zoneCode) { this.zoneCode = zoneCode; }

    @NotBlank(message = "库区名称不能为空")
    @Size(max = 64, message = "库区名称不能超过64个字符")
    public String getZoneName() { return zoneName; }
    public void setZoneName(String zoneName) { this.zoneName = zoneName; }

    @NotNull(message = "所属仓库不能为空")
    public Long getWarehouseId() { return warehouseId; }
    public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }

    @Min(value = 1, message = "库区类型只能为1至4")
    @Max(value = 4, message = "库区类型只能为1至4")
    public Integer getZoneType() { return zoneType; }
    public void setZoneType(Integer zoneType) { this.zoneType = zoneType; }

    @Min(value = 0, message = "状态只能为0或1")
    @Max(value = 1, message = "状态只能为0或1")
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
}
