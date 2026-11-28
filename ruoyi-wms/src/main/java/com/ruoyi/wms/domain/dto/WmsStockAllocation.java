package com.ruoyi.wms.domain.dto;

/**
 * 库存分配结果明细
 */
public class WmsStockAllocation {
    /** 出库明细ID */
    private Long detailId;
    /** 物料ID */
    private Long itemId;
    /** 实际分配批次号 */
    private String batchNo;
    /** 分配库位编码 */
    private String locationCode;
    /** 分配数量 */
    private Integer qty;

    public Long getDetailId() { return detailId; }
    public void setDetailId(Long detailId) { this.detailId = detailId; }

    public Long getItemId() { return itemId; }
    public void setItemId(Long itemId) { this.itemId = itemId; }

    public String getBatchNo() { return batchNo; }
    public void setBatchNo(String batchNo) { this.batchNo = batchNo; }

    public String getLocationCode() { return locationCode; }
    public void setLocationCode(String locationCode) { this.locationCode = locationCode; }

    public Integer getQty() { return qty; }
    public void setQty(Integer qty) { this.qty = qty; }
}
