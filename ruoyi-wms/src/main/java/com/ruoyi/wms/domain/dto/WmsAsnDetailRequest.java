package com.ruoyi.wms.domain.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * 到货预约明细请求
 */
public class WmsAsnDetailRequest {
    /** 物料ID */
    @NotNull(message = "SKU ID不能为空")
    private Long itemId;
    /** 预计数量 */
    @NotNull(message = "预计数量不能为空")
    @Min(value = 1, message = "预计数量必须大于0")
    private Integer expectQty;
    /** 批次号 */
    private String batchNo;

    public Long getItemId() { return itemId; }
    public void setItemId(Long itemId) { this.itemId = itemId; }

    public Integer getExpectQty() { return expectQty; }
    public void setExpectQty(Integer expectQty) { this.expectQty = expectQty; }

    public String getBatchNo() { return batchNo; }
    public void setBatchNo(String batchNo) { this.batchNo = batchNo; }
}
