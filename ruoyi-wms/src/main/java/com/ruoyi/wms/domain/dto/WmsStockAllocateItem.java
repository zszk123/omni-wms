package com.ruoyi.wms.domain.dto;

/**
 * 库存分配明细
 */
public class WmsStockAllocateItem {
    /** 出库明细ID */
    private Long detailId;
    /** 物料ID */
    private Long itemId;
    /** 指定批次号，空串表示不限制批次 */
    private String batchNo;
    /** 需求数量 */
    private Integer qty;

    public Long getDetailId() { return detailId; }
    public void setDetailId(Long detailId) { this.detailId = detailId; }

    public Long getItemId() { return itemId; }
    public void setItemId(Long itemId) { this.itemId = itemId; }

    public String getBatchNo() { return batchNo; }
    public void setBatchNo(String batchNo) { this.batchNo = batchNo; }

    public Integer getQty() { return qty; }
    public void setQty(Integer qty) { this.qty = qty; }
}
