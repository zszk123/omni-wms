package com.ruoyi.wms.domain;

import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 库存流水对象 wms_stock_log
 */
public class WmsStockLog extends BaseEntity {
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
    /** 变更类型，1上架入库、2发货出库 */
    private Integer changeType;
    /** 变更数量，入库为正、出库为负 */
    private Integer changeQty;
    /** 变更前库存数量 */
    private Integer beforeQty;
    /** 变更后库存数量 */
    private Integer afterQty;
    /** 关联业务单号 */
    private String bizNo;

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

    public Integer getChangeType() { return changeType; }
    public void setChangeType(Integer changeType) { this.changeType = changeType; }

    public Integer getChangeQty() { return changeQty; }
    public void setChangeQty(Integer changeQty) { this.changeQty = changeQty; }

    public Integer getBeforeQty() { return beforeQty; }
    public void setBeforeQty(Integer beforeQty) { this.beforeQty = beforeQty; }

    public Integer getAfterQty() { return afterQty; }
    public void setAfterQty(Integer afterQty) { this.afterQty = afterQty; }

    public String getBizNo() { return bizNo; }
    public void setBizNo(String bizNo) { this.bizNo = bizNo; }
}
