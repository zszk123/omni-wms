package com.ruoyi.wms.domain.dto;

/**
 * 库存移库命令
 */
public class WmsStockMoveCommand {
    /** 仓库ID */
    private Long warehouseId;
    /** 物料ID */
    private Long itemId;
    /** 批次号，无批次为空串 */
    private String batchNo;
    /** 原库位编码 */
    private String fromLocation;
    /** 目标库位编码 */
    private String toLocation;
    /** 移库数量 */
    private Integer qty;
    /** 移库业务单号 */
    private String bizNo;
    /** 操作人 */
    private String operator;

    public Long getWarehouseId() { return warehouseId; }
    public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }

    public Long getItemId() { return itemId; }
    public void setItemId(Long itemId) { this.itemId = itemId; }

    public String getBatchNo() { return batchNo; }
    public void setBatchNo(String batchNo) { this.batchNo = batchNo; }

    public String getFromLocation() { return fromLocation; }
    public void setFromLocation(String fromLocation) { this.fromLocation = fromLocation; }

    public String getToLocation() { return toLocation; }
    public void setToLocation(String toLocation) { this.toLocation = toLocation; }

    public Integer getQty() { return qty; }
    public void setQty(Integer qty) { this.qty = qty; }

    public String getBizNo() { return bizNo; }
    public void setBizNo(String bizNo) { this.bizNo = bizNo; }

    public String getOperator() { return operator; }
    public void setOperator(String operator) { this.operator = operator; }
}
