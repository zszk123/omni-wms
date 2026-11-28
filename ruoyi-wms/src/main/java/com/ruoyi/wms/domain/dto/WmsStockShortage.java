package com.ruoyi.wms.domain.dto;

/**
 * 库存缺货明细
 */
public class WmsStockShortage {
    /** 出库明细ID */
    private Long detailId;
    /** 物料ID */
    private Long itemId;
    /** 需求批次号 */
    private String batchNo;
    /** 需求数量 */
    private Integer requiredQty;
    /** 当前可分配数量 */
    private Integer availableQty;
    /** 缺货数量 */
    private Integer shortageQty;

    public Long getDetailId() { return detailId; }
    public void setDetailId(Long detailId) { this.detailId = detailId; }

    public Long getItemId() { return itemId; }
    public void setItemId(Long itemId) { this.itemId = itemId; }

    public String getBatchNo() { return batchNo; }
    public void setBatchNo(String batchNo) { this.batchNo = batchNo; }

    public Integer getRequiredQty() { return requiredQty; }
    public void setRequiredQty(Integer requiredQty) { this.requiredQty = requiredQty; }

    public Integer getAvailableQty() { return availableQty; }
    public void setAvailableQty(Integer availableQty) { this.availableQty = availableQty; }

    public Integer getShortageQty() { return shortageQty; }
    public void setShortageQty(Integer shortageQty) { this.shortageQty = shortageQty; }
}
