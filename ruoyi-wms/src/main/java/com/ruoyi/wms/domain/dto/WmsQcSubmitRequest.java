package com.ruoyi.wms.domain.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.List;

/**
 * 质检提交请求
 */
public class WmsQcSubmitRequest {
    /** 收货单号 */
    @NotBlank(message = "收货单号不能为空")
    private String receiveNo;
    /** 质检明细 */
    @Valid
    @NotEmpty(message = "质检明细不能为空")
    private List<WmsQcItemRequest> records;

    public String getReceiveNo() { return receiveNo; }
    public void setReceiveNo(String receiveNo) { this.receiveNo = receiveNo; }

    public List<WmsQcItemRequest> getRecords() { return records; }
    public void setRecords(List<WmsQcItemRequest> records) { this.records = records; }
}
