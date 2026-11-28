package com.ruoyi.wms.domain.dto;

import com.fasterxml.jackson.annotation.JsonFormat;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;

import java.util.Date;
import java.util.List;

/**
 * 收货提交请求
 */
public class WmsReceiveCreateRequest {
    /** 预约单号 */
    @NotBlank(message = "预约单号不能为空")
    private String asnNo;
    /** 收货时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date receiveTime;
    /** 收货明细 */
    @Valid
    @NotEmpty(message = "收货明细不能为空")
    private List<WmsReceiveDetailRequest> details;

    public String getAsnNo() { return asnNo; }
    public void setAsnNo(String asnNo) { this.asnNo = asnNo; }

    public Date getReceiveTime() { return receiveTime; }
    public void setReceiveTime(Date receiveTime) { this.receiveTime = receiveTime; }

    public List<WmsReceiveDetailRequest> getDetails() { return details; }
    public void setDetails(List<WmsReceiveDetailRequest> details) { this.details = details; }
}
