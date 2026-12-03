package com.ruoyi.wms.domain;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 盘点计划对象 wms_inventory_plan
 */
public class WmsInventoryPlan implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;
    /** 盘点单号 */
    private String planNo;
    /** 仓库ID */
    private Long warehouseId;
    /** 盘点类型 1全盘 2按范围盘 */
    private Integer planType;
    /** 盲盘标记 0明盘 1盲盘 */
    private Integer blindFlag;
    /** 盘点范围：库位编码前缀，全盘为空 */
    private String scopePrefix;
    /** 状态 1待开始 2盘点中 3已完成 4已取消 */
    private Integer status;
    /** 创建人 */
    private String createBy;
    /** 创建时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date createTime;
    /** 完成时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date finishTime;
    /** 盘点明细列表，仅详情接口加载 */
    private List<WmsInventoryDetail> details;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getPlanNo() { return planNo; }
    public void setPlanNo(String planNo) { this.planNo = planNo; }

    public Long getWarehouseId() { return warehouseId; }
    public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }

    public Integer getPlanType() { return planType; }
    public void setPlanType(Integer planType) { this.planType = planType; }

    public Integer getBlindFlag() { return blindFlag; }
    public void setBlindFlag(Integer blindFlag) { this.blindFlag = blindFlag; }

    public String getScopePrefix() { return scopePrefix; }
    public void setScopePrefix(String scopePrefix) { this.scopePrefix = scopePrefix; }

    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }

    public String getCreateBy() { return createBy; }
    public void setCreateBy(String createBy) { this.createBy = createBy; }

    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }

    public Date getFinishTime() { return finishTime; }
    public void setFinishTime(Date finishTime) { this.finishTime = finishTime; }

    public List<WmsInventoryDetail> getDetails() { return details; }
    public void setDetails(List<WmsInventoryDetail> details) { this.details = details; }
}
