package com.ruoyi.wms.domain.dto;

import jakarta.validation.constraints.DecimalMin;
import jakarta.validation.constraints.NotBlank;

import java.math.BigDecimal;

/**
 * 发运包裹请求
 */
public class WmsShipPackageRequest {
    /** 快递公司 */
    private String carrier;
    /** 快递运单号 */
    @NotBlank(message = "运单号不能为空")
    private String trackingNo;
    /** 包裹重量(kg) */
    @DecimalMin(value = "0", inclusive = false, message = "包裹重量必须大于0")
    private BigDecimal weight;

    public String getCarrier() { return carrier; }
    public void setCarrier(String carrier) { this.carrier = carrier; }

    public String getTrackingNo() { return trackingNo; }
    public void setTrackingNo(String trackingNo) { this.trackingNo = trackingNo; }

    public BigDecimal getWeight() { return weight; }
    public void setWeight(BigDecimal weight) { this.weight = weight; }
}
