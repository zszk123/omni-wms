package com.ruoyi.wms.domain.dto;

/**
 * 拣货操作结果
 */
public class WmsPickResult {
    /** 拣货任务号 */
    private String taskNo;
    /** 出库单当前状态 */
    private Integer orderStatus;
    /** 订单拣货完成时生成的复核单号 */
    private String checkNo;

    public String getTaskNo() { return taskNo; }
    public void setTaskNo(String taskNo) { this.taskNo = taskNo; }

    public Integer getOrderStatus() { return orderStatus; }
    public void setOrderStatus(Integer orderStatus) { this.orderStatus = orderStatus; }

    public String getCheckNo() { return checkNo; }
    public void setCheckNo(String checkNo) { this.checkNo = checkNo; }
}
