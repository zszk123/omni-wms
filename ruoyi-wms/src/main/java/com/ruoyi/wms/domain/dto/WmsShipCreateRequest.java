package com.ruoyi.wms.domain.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

/**
 * 发运创建请求
 */
public class WmsShipCreateRequest {
    /** 出库单号 */
    @NotBlank(message = "出库单号不能为空")
    private String orderNo;
    /** 包裹列表 */
    @Valid
    @NotEmpty(message = "包裹不能为空")
    private List<WmsShipPackageRequest> packages;

    public String getOrderNo() { return orderNo; }
    public void setOrderNo(String orderNo) { this.orderNo = orderNo; }

    public List<WmsShipPackageRequest> getPackages() { return packages; }
    public void setPackages(List<WmsShipPackageRequest> packages) { this.packages = packages; }
}
