package com.ruoyi.wms.domain.dto;

/**
 * 库存数量变更命令
 */
public class WmsStockChangeCommand {
    /** 仓库ID */
    private Long warehouseId;
    /** 库位编码 */
    private String locationCode;
    /** 物料ID */
    private Long itemId;
    /** 批次号，无批次为空串 */
    private String batchNo;
    /** 变更数量 */
    private Integer qty;
    /** 关联业务单号 */
    private String bizNo;
    /** 操作人 */
    private String operator;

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

    public String getBizNo() { return bizNo; }
    public void setBizNo(String bizNo) { this.bizNo = bizNo; }

    public String getOperator() { return operator; }
    public void setOperator(String operator) { this.operator = operator; }
}
