package com.ruoyi.wms.domain.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * 盘点明细提交实盘结果请求
 */
public class WmsInventorySubmitRequest {
    /** 实盘数量 */
    @NotNull(message = "实盘数量不能为空")
    @Min(value = 0, message = "实盘数量不能小于0")
    private Integer actualQty;
    /** 差异原因，实盘与账面不一致时必填 */
    private String reason;

    public Integer getActualQty() { return actualQty; }
    public void setActualQty(Integer actualQty) { this.actualQty = actualQty; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }
}
