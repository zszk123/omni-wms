package com.ruoyi.wms.domain.dto;

/**
 * 复核提交结果
 */
public class WmsCheckResult {
    /** 复核单号 */
    private String checkNo;
    /** 复核状态 */
    private Integer status;
    /** 出库单状态 */
    private Integer orderStatus;

    public String getCheckNo() { return checkNo; }
    public void setCheckNo(String checkNo) { this.checkNo = checkNo; }

    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }

    public Integer getOrderStatus() { return orderStatus; }
    public void setOrderStatus(Integer orderStatus) { this.orderStatus = orderStatus; }
}
