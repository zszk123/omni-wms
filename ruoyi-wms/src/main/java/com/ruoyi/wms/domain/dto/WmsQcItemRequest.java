package com.ruoyi.wms.domain.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotNull;

/**
 * 质检明细请求
 */
public class WmsQcItemRequest {
    /** 收货明细ID */
    @NotNull(message = "收货明细ID不能为空")
    private Long receiveDetailId;
    /** 合格数量 */
    @NotNull(message = "合格数量不能为空")
    @Min(value = 0, message = "合格数量不能小于0")
    private Integer qualifiedQty;
    /** 不合格数量 */
    @NotNull(message = "不合格数量不能为空")
    @Min(value = 0, message = "不合格数量不能小于0")
    private Integer unqualifiedQty;
    /** 不合格处理方式：1退货、3报废 */
    private Integer handleType;

    public Long getReceiveDetailId() { return receiveDetailId; }
    public void setReceiveDetailId(Long receiveDetailId) { this.receiveDetailId = receiveDetailId; }

    public Integer getQualifiedQty() { return qualifiedQty; }
    public void setQualifiedQty(Integer qualifiedQty) { this.qualifiedQty = qualifiedQty; }

    public Integer getUnqualifiedQty() { return unqualifiedQty; }
    public void setUnqualifiedQty(Integer unqualifiedQty) { this.unqualifiedQty = unqualifiedQty; }

    public Integer getHandleType() { return handleType; }
    public void setHandleType(Integer handleType) { this.handleType = handleType; }
}
