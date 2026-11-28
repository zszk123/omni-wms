package com.ruoyi.wms.domain.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * 复核提交请求
 */
public class WmsCheckSubmitRequest {
    /** 实复核数量 */
    @NotNull(message = "实复核数量不能为空")
    @Min(value = 0, message = "实复核数量不能为负数")
    private Integer actualQty;
    /** 异常说明，数量不一致时必填 */
    private String remark;

    public Integer getActualQty() { return actualQty; }
    public void setActualQty(Integer actualQty) { this.actualQty = actualQty; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
