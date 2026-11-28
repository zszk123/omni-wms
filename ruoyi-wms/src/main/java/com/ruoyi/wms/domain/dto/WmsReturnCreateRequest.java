package com.ruoyi.wms.domain.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/**
 * 退货创建请求
 */
public class WmsReturnCreateRequest {
    /** 退货快递运单号 */
    @NotBlank(message = "退货运单号不能为空")
    private String trackingNo;
    /** 仓库ID */
    @NotNull(message = "仓库不能为空")
    private Long warehouseId;
    /** 原出库单号 */
    private String sourceOrder;
    /** 退货明细 */
    @Valid
    @NotEmpty(message = "退货明细不能为空")
    private List<WmsReturnItemRequest> items;

    public String getTrackingNo() { return trackingNo; }
    public void setTrackingNo(String trackingNo) { this.trackingNo = trackingNo; }

    public Long getWarehouseId() { return warehouseId; }
    public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }

    public String getSourceOrder() { return sourceOrder; }
    public void setSourceOrder(String sourceOrder) { this.sourceOrder = sourceOrder; }

    public List<WmsReturnItemRequest> getItems() { return items; }
    public void setItems(List<WmsReturnItemRequest> items) { this.items = items; }
}
