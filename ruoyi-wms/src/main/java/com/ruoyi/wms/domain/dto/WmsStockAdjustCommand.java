package com.ruoyi.wms.domain.dto;

/**
 * 盘点库存调整命令
 */
public class WmsStockAdjustCommand {
    /** 仓库ID */
    private Long warehouseId;
    /** 库位编码 */
    private String locationCode;
    /** 物料ID */
    private Long itemId;
    /** 批次号，无批次为空串 */
    private String batchNo;
    /** 盘点开始时的账面数量 */
    private Integer bookQty;
    /** 实盘数量 */
    private Integer actualQty;
    /** 盘点业务单号 */
    private String bizNo;
    /** 差异处理人 */
    private String operator;

    public Long getWarehouseId() { return warehouseId; }
    public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }

    public String getLocationCode() { return locationCode; }
    public void setLocationCode(String locationCode) { this.locationCode = locationCode; }

    public Long getItemId() { return itemId; }
    public void setItemId(Long itemId) { this.itemId = itemId; }

    public String getBatchNo() { return batchNo; }
    public void setBatchNo(String batchNo) { this.batchNo = batchNo; }

    public Integer getBookQty() { return bookQty; }
    public void setBookQty(Integer bookQty) { this.bookQty = bookQty; }

    public Integer getActualQty() { return actualQty; }
    public void setActualQty(Integer actualQty) { this.actualQty = actualQty; }

    public String getBizNo() { return bizNo; }
    public void setBizNo(String bizNo) { this.bizNo = bizNo; }

    public String getOperator() { return operator; }
    public void setOperator(String operator) { this.operator = operator; }
}
