package com.ruoyi.wms.domain.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.Date;
import java.util.List;

/**
 * 到货预约创建请求
 */
public class WmsAsnCreateRequest {
    /** 供应商ID */
    private Long supplierId;
    /** 仓库ID */
    @NotNull(message = "仓库ID不能为空")
    private Long warehouseId;
    /** 预计到货时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date expectArrive;
    /** 预约明细 */
    @Valid
    @NotEmpty(message = "预约明细不能为空")
    private List<WmsAsnDetailRequest> details;

    public Long getSupplierId() { return supplierId; }
    public void setSupplierId(Long supplierId) { this.supplierId = supplierId; }

    public Long getWarehouseId() { return warehouseId; }
    public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }

    public Date getExpectArrive() { return expectArrive; }
    public void setExpectArrive(Date expectArrive) { this.expectArrive = expectArrive; }

    public List<WmsAsnDetailRequest> getDetails() { return details; }
    public void setDetails(List<WmsAsnDetailRequest> details) { this.details = details; }
}
