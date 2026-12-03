package com.ruoyi.wms.domain.dto;

import jakarta.validation.constraints.NotNull;

/**
 * 盘点计划创建请求
 */
public class WmsInventoryPlanCreateRequest {
    /** 仓库ID */
    @NotNull(message = "仓库不能为空")
    private Long warehouseId;
    /** 盘点类型 1全盘 2按范围盘 */
    @NotNull(message = "盘点类型不能为空")
    private Integer planType;
    /** 盲盘标记 0明盘 1盲盘 */
    @NotNull(message = "盲盘标记不能为空")
    private Integer blindFlag;
    /** 盘点范围：库位编码前缀，范围盘时必填 */
    private String scopePrefix;

    public Long getWarehouseId() { return warehouseId; }
    public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }

    public Integer getPlanType() { return planType; }
    public void setPlanType(Integer planType) { this.planType = planType; }

    public Integer getBlindFlag() { return blindFlag; }
    public void setBlindFlag(Integer blindFlag) { this.blindFlag = blindFlag; }

    public String getScopePrefix() { return scopePrefix; }
    public void setScopePrefix(String scopePrefix) { this.scopePrefix = scopePrefix; }
}
