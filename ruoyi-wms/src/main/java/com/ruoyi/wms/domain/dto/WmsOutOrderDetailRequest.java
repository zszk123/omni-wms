package com.ruoyi.wms.domain.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * 出库明细请求
 */
public class WmsOutOrderDetailRequest {
    /** 物料ID */
    @NotNull(message = "出库SKU不能为空")
    private Long itemId;
    /** 订单数量 */
    @NotNull(message = "订单数量不能为空")
    @Min(value = 1, message = "订单数量必须大于0")
    private Integer orderQty;
    /** 指定批次号 */
    private String batchNo;

    public Long getItemId() { return itemId; }
    public void setItemId(Long itemId) { this.itemId = itemId; }

    public Integer getOrderQty() { return orderQty; }
    public void setOrderQty(Integer orderQty) { this.orderQty = orderQty; }

    public String getBatchNo() { return batchNo; }
    public void setBatchNo(String batchNo) { this.batchNo = batchNo; }
}
