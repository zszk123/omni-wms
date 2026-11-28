package com.ruoyi.wms.domain;

import com.fasterxml.jackson.annotation.JsonProperty;
import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 库存对象 wms_stock
 */
public class WmsStock extends BaseEntity {
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;
    /** 仓库ID */
    private Long warehouseId;
    /** 库位编码 */
    private String locationCode;
    /** 物料ID */
    private Long itemId;
    /** 批次号，无批次为空串 */
    private String batchNo;
    /** 库存数量，包含已锁定数量 */
    private Integer qty;
    /** 锁定数量 */
    private Integer lockedQty;
    /** 可用数量，由数据库生成 */
    private Integer availableQty;
    /** 库存状态，1正常、2冻结 */
    private Integer stockStatus;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public Long getWarehouseId() { return warehouseId; }
    public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }

    public String getLocationCode() { return locationCode; }
    public void setLocationCode(String locationCode) { this.locationCode = locationCode; }

    public Long getItemId() { return itemId; }
    public void setItemId(Long itemId) { this.itemId = itemId; }

    public String getBatchNo() { return batchNo; }
    public void setBatchNo(String batchNo) { this.batchNo = batchNo; }

    public Integer getQty() { return qty; }
    public void setQty(Integer qty) { this.qty = qty; }

    public Integer getLockedQty() { return lockedQty; }
    public void setLockedQty(Integer lockedQty) { this.lockedQty = lockedQty; }

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    public Integer getAvailableQty() { return availableQty; }
    public void setAvailableQty(Integer availableQty) { this.availableQty = availableQty; }

    public Integer getStockStatus() { return stockStatus; }
    public void setStockStatus(Integer stockStatus) { this.stockStatus = stockStatus; }
}
