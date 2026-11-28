package com.ruoyi.wms.domain;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.io.Serializable;
import java.util.Date;

/**
 * 上架任务对象 wms_putaway_task
 */
public class WmsPutawayTask implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;
    /** 上架任务号 */
    private String taskNo;
    /** 来源类型：1采购收货、2退货 */
    private Integer sourceType;
    /** 来源单号 */
    private String sourceNo;
    /** 物料ID */
    private Long itemId;
    /** 批次号 */
    private String batchNo;
    /** 上架数量 */
    private Integer qty;
    /** 推荐库位 */
    private String recommendLoc;
    /** 实际库位 */
    private String actualLoc;
    /** 指派作业人 */
    private String assignUser;
    /** 状态：1待上架、2上架中、3已上架 */
    private Integer status;
    /** 完成时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date finishTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTaskNo() { return taskNo; }
    public void setTaskNo(String taskNo) { this.taskNo = taskNo; }

    public Integer getSourceType() { return sourceType; }
    public void setSourceType(Integer sourceType) { this.sourceType = sourceType; }

    public String getSourceNo() { return sourceNo; }
    public void setSourceNo(String sourceNo) { this.sourceNo = sourceNo; }

    public Long getItemId() { return itemId; }
    public void setItemId(Long itemId) { this.itemId = itemId; }

    public String getBatchNo() { return batchNo; }
    public void setBatchNo(String batchNo) { this.batchNo = batchNo; }

    public Integer getQty() { return qty; }
    public void setQty(Integer qty) { this.qty = qty; }

    public String getRecommendLoc() { return recommendLoc; }
    public void setRecommendLoc(String recommendLoc) { this.recommendLoc = recommendLoc; }

    public String getActualLoc() { return actualLoc; }
    public void setActualLoc(String actualLoc) { this.actualLoc = actualLoc; }

    public String getAssignUser() { return assignUser; }
    public void setAssignUser(String assignUser) { this.assignUser = assignUser; }

    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }

    public Date getFinishTime() { return finishTime; }
    public void setFinishTime(Date finishTime) { this.finishTime = finishTime; }
}
