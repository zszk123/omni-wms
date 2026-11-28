package com.ruoyi.wms.domain.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * 收货明细请求
 */
public class WmsReceiveDetailRequest {
    /** 预约明细ID */
    @NotNull(message = "预约明细ID不能为空")
    private Long asnDetailId;
    /** 实收数量 */
    @NotNull(message = "实收数量不能为空")
    @Min(value = 0, message = "实收数量不能小于0")
    private Integer receivedQty;
    /** 差异原因 */
    private String diffReason;

    public Long getAsnDetailId() { return asnDetailId; }
    public void setAsnDetailId(Long asnDetailId) { this.asnDetailId = asnDetailId; }

    public Integer getReceivedQty() { return receivedQty; }
    public void setReceivedQty(Integer receivedQty) { this.receivedQty = receivedQty; }

    public String getDiffReason() { return diffReason; }
    public void setDiffReason(String diffReason) { this.diffReason = diffReason; }
}
