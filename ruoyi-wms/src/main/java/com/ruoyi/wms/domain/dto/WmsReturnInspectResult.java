package com.ruoyi.wms.domain.dto;

/**
 * 退货验货结果
 */
public class WmsReturnInspectResult {
    /** 退货单号 */
    private String returnNo;
    /** 生成的待上架任务号，可再售时返回 */
    private String taskNo;
    /** 退货单当前状态 */
    private Integer status;

    public String getReturnNo() { return returnNo; }
    public void setReturnNo(String returnNo) { this.returnNo = returnNo; }

    public String getTaskNo() { return taskNo; }
    public void setTaskNo(String taskNo) { this.taskNo = taskNo; }

    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
}
