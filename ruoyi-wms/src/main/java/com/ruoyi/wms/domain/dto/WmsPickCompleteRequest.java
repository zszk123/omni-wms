package com.ruoyi.wms.domain.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * 拣货完成请求
 */
public class WmsPickCompleteRequest {
    /** 实拣数量 */
    @NotNull(message = "实拣数量不能为空")
    @Min(value = 0, message = "实拣数量不能为负数")
    private Integer pickedQty;

    public Integer getPickedQty() { return pickedQty; }
    public void setPickedQty(Integer pickedQty) { this.pickedQty = pickedQty; }
}
