package com.ruoyi.wms.domain;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.ruoyi.common.core.domain.BaseEntity;
import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import java.math.BigDecimal;

/** 库位对象 wms_location */
public class WmsLocation extends BaseEntity {
    private static final long serialVersionUID = 1L;

    private Long id;
    private String locationCode;
    private Long warehouseId;
    private Long zoneId;
    private BigDecimal maxVolume;
    private BigDecimal maxWeight;
    private Integer occupiedFlag;
    private Integer status;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    @NotBlank(message = "库位编码不能为空")
    @Size(max = 32, message = "库位编码不能超过32个字符")
    public String getLocationCode() { return locationCode; }
    public void setLocationCode(String locationCode) { this.locationCode = locationCode; }

    @NotNull(message = "所属仓库不能为空")
    public Long getWarehouseId() { return warehouseId; }
    public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }

    @NotNull(message = "所属库区不能为空")
    public Long getZoneId() { return zoneId; }
    public void setZoneId(Long zoneId) { this.zoneId = zoneId; }

    @DecimalMin(value = "0.0", message = "最大体积不能小于0")
    public BigDecimal getMaxVolume() { return maxVolume; }
    public void setMaxVolume(BigDecimal maxVolume) { this.maxVolume = maxVolume; }

    @DecimalMin(value = "0.0", message = "最大承重不能小于0")
    public BigDecimal getMaxWeight() { return maxWeight; }
    public void setMaxWeight(BigDecimal maxWeight) { this.maxWeight = maxWeight; }

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    public Integer getOccupiedFlag() { return occupiedFlag; }
    public void setOccupiedFlag(Integer occupiedFlag) { this.occupiedFlag = occupiedFlag; }

    @Min(value = 0, message = "状态只能为0或1")
    @Max(value = 1, message = "状态只能为0或1")
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
}
