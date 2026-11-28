package com.ruoyi.wms.domain.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * 退货明细请求
 */
public class WmsReturnItemRequest {
    /** 物料ID */
    @NotNull(message = "退货SKU不能为空")
    private Long itemId;
    /** 退货数量 */
    @NotNull(message = "退货数量不能为空")
    @Min(value = 1, message = "退货数量必须大于0")
    private Integer qty;
    /** 批次号 */
    private String batchNo;
    /** 退货原因 */
    private String returnReason;

    public Long getItemId() { return itemId; }
    public void setItemId(Long itemId) { this.itemId = itemId; }

    public Integer getQty() { return qty; }
    public void setQty(Integer qty) { this.qty = qty; }

    public String getBatchNo() { return batchNo; }
    public void setBatchNo(String batchNo) { this.batchNo = batchNo; }

    public String getReturnReason() { return returnReason; }
    public void setReturnReason(String returnReason) { this.returnReason = returnReason; }
}
