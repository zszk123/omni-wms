package com.ruoyi.wms.domain.dto;

import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;

/**
 * 移库创建请求
 */
public class WmsStockMoveCreateRequest {
    /** 仓库ID */
    @NotNull(message = "仓库不能为空")
    private Long warehouseId;
    /** 物料ID */
    @NotNull(message = "SKU不能为空")
    private Long itemId;
    /** 批次号，无批次时可为空 */
    private String batchNo;
    /** 原库位编码 */
    @NotBlank(message = "原库位不能为空")
    private String fromLocation;
    /** 目标库位编码 */
    @NotBlank(message = "目标库位不能为空")
    private String toLocation;
    /** 移库数量 */
    @NotNull(message = "移库数量不能为空")
    @Min(value = 1, message = "移库数量必须大于0")
    private Integer qty;

    public Long getWarehouseId() { return warehouseId; }
    public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }

    public Long getItemId() { return itemId; }
    public void setItemId(Long itemId) { this.itemId = itemId; }

    public String getBatchNo() { return batchNo; }
    public void setBatchNo(String batchNo) { this.batchNo = batchNo; }

    public String getFromLocation() { return fromLocation; }
    public void setFromLocation(String fromLocation) { this.fromLocation = fromLocation; }

    public String getToLocation() { return toLocation; }
    public void setToLocation(String toLocation) { this.toLocation = toLocation; }

    public Integer getQty() { return qty; }
    public void setQty(Integer qty) { this.qty = qty; }
}
