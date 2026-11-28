package com.ruoyi.wms.domain.dto;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotEmpty;
import jakarta.validation.constraints.NotNull;

import java.util.Date;
import java.util.List;

/**
 * 出库单创建请求
 */
public class WmsOutOrderCreateRequest {
    /** 仓库ID */
    @NotNull(message = "仓库不能为空")
    private Long warehouseId;
    /** 平台订单号 */
    private String extOrderNo;
    /** 收件人 */
    @NotBlank(message = "收件人不能为空")
    private String receiverName;
    /** 收件电话 */
    @NotBlank(message = "收件电话不能为空")
    private String receiverPhone;
    /** 收件地址 */
    @NotBlank(message = "收件地址不能为空")
    private String receiverAddress;
    /** 优先级 */
    private Integer priority;
    /** 预计发货日期 */
    private Date expectShipDate;
    /** 出库明细 */
    @Valid
    @NotEmpty(message = "出库明细不能为空")
    private List<WmsOutOrderDetailRequest> details;

    public Long getWarehouseId() { return warehouseId; }
    public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }

    public String getExtOrderNo() { return extOrderNo; }
    public void setExtOrderNo(String extOrderNo) { this.extOrderNo = extOrderNo; }

    public String getReceiverName() { return receiverName; }
    public void setReceiverName(String receiverName) { this.receiverName = receiverName; }

    public String getReceiverPhone() { return receiverPhone; }
    public void setReceiverPhone(String receiverPhone) { this.receiverPhone = receiverPhone; }

    public String getReceiverAddress() { return receiverAddress; }
    public void setReceiverAddress(String receiverAddress) { this.receiverAddress = receiverAddress; }

    public Integer getPriority() { return priority; }
    public void setPriority(Integer priority) { this.priority = priority; }

    public Date getExpectShipDate() { return expectShipDate; }
    public void setExpectShipDate(Date expectShipDate) { this.expectShipDate = expectShipDate; }

    public List<WmsOutOrderDetailRequest> getDetails() { return details; }
    public void setDetails(List<WmsOutOrderDetailRequest> details) { this.details = details; }
}
