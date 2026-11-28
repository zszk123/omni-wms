package com.ruoyi.wms.domain.dto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.List;

/**
 * 波次创建请求
 */
public class WmsWaveCreateRequest {
    /** 仓库ID */
    @NotNull(message = "仓库不能为空")
    private Long warehouseId;
    /** 加入波次的出库单号 */
    @NotEmpty(message = "请选择出库单")
    private List<@NotBlank(message = "出库单号不能为空") String> orderNos;

    public Long getWarehouseId() { return warehouseId; }
    public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }

    public List<String> getOrderNos() { return orderNos; }
    public void setOrderNos(List<String> orderNos) { this.orderNos = orderNos; }
}
