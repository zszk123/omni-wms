package com.ruoyi.wms.domain.dto;

/**
 * 上架操作结果
 */
public class WmsPutawayResult {
    /** 上架任务号 */
    private String taskNo;
    /** 上架任务状态 */
    private Integer status;
    /** 来源类型：1采购收货、2退货 */
    private Integer sourceType;
    /** 来源单号 */
    private String sourceNo;
    /** 来源单当前状态 */
    private Integer sourceStatus;

    public String getTaskNo() { return taskNo; }
    public void setTaskNo(String taskNo) { this.taskNo = taskNo; }

    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }

    public Integer getSourceType() { return sourceType; }
    public void setSourceType(Integer sourceType) { this.sourceType = sourceType; }

    public String getSourceNo() { return sourceNo; }
    public void setSourceNo(String sourceNo) { this.sourceNo = sourceNo; }

    public Integer getSourceStatus() { return sourceStatus; }
    public void setSourceStatus(Integer sourceStatus) { this.sourceStatus = sourceStatus; }
}
