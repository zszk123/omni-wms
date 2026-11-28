package com.ruoyi.wms.domain;

import com.ruoyi.common.core.domain.BaseEntity;

/**
 * 退货入库对象 wms_return_in
 */
public class WmsReturnIn extends BaseEntity {
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;
    /** 退货入库单号 */
    private String returnNo;
    /** 退货快递运单号，同一包裹多行共用 */
    private String trackingNo;
    /** 仓库ID */
    private Long warehouseId;
    /** 原出库单号 */
    private String sourceOrder;
    /** 物料ID */
    private Long itemId;
    /** 批次号 */
    private String batchNo;
    /** 退货数量 */
    private Integer qty;
    /** 验货等级：1可再售、2报损 */
    private Integer grade;
    /** 退货原因 */
    private String returnReason;
    /** 状态：1待验货、2已验货、3已完成 */
    private Integer status;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getReturnNo() { return returnNo; }
    public void setReturnNo(String returnNo) { this.returnNo = returnNo; }

    public String getTrackingNo() { return trackingNo; }
    public void setTrackingNo(String trackingNo) { this.trackingNo = trackingNo; }

    public Long getWarehouseId() { return warehouseId; }
    public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }

    public String getSourceOrder() { return sourceOrder; }
    public void setSourceOrder(String sourceOrder) { this.sourceOrder = sourceOrder; }

    public Long getItemId() { return itemId; }
    public void setItemId(Long itemId) { this.itemId = itemId; }

    public String getBatchNo() { return batchNo; }
    public void setBatchNo(String batchNo) { this.batchNo = batchNo; }

    public Integer getQty() { return qty; }
    public void setQty(Integer qty) { this.qty = qty; }

    public Integer getGrade() { return grade; }
    public void setGrade(Integer grade) { this.grade = grade; }

    public String getReturnReason() { return returnReason; }
    public void setReturnReason(String returnReason) { this.returnReason = returnReason; }

    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
}
