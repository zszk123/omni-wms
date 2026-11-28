package com.ruoyi.wms.domain;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.io.Serializable;
import java.util.Date;

/**
 * 拣货任务对象 wms_pick_task，同时作为库存分配记录
 */
public class WmsPickTask implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;
    /** 拣货单号 */
    private String taskNo;
    /** 关联波次号 */
    private String waveNo;
    /** 关联出库单号 */
    private String orderNo;
    /** 关联出库明细ID */
    private Long detailId;
    /** 物料ID */
    private Long itemId;
    /** 批次号 */
    private String batchNo;
    /** 拣货库位 */
    private String locationCode;
    /** 应拣数量（也是锁定的库存数量） */
    private Integer pickQty;
    /** 实拣数量 */
    private Integer pickedQty;
    /** 拣货人 */
    private String pickUser;
    /** 路径排序 */
    private Integer sortNo;
    /** 状态：1待拣、2拣货中、3已完成、4已取消 */
    private Integer status;
    /** 完成时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date finishTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getTaskNo() { return taskNo; }
    public void setTaskNo(String taskNo) { this.taskNo = taskNo; }

    public String getWaveNo() { return waveNo; }
    public void setWaveNo(String waveNo) { this.waveNo = waveNo; }

    public String getOrderNo() { return orderNo; }
    public void setOrderNo(String orderNo) { this.orderNo = orderNo; }

    public Long getDetailId() { return detailId; }
    public void setDetailId(Long detailId) { this.detailId = detailId; }

    public Long getItemId() { return itemId; }
    public void setItemId(Long itemId) { this.itemId = itemId; }

    public String getBatchNo() { return batchNo; }
    public void setBatchNo(String batchNo) { this.batchNo = batchNo; }

    public String getLocationCode() { return locationCode; }
    public void setLocationCode(String locationCode) { this.locationCode = locationCode; }

    public Integer getPickQty() { return pickQty; }
    public void setPickQty(Integer pickQty) { this.pickQty = pickQty; }

    public Integer getPickedQty() { return pickedQty; }
    public void setPickedQty(Integer pickedQty) { this.pickedQty = pickedQty; }

    public String getPickUser() { return pickUser; }
    public void setPickUser(String pickUser) { this.pickUser = pickUser; }

    public Integer getSortNo() { return sortNo; }
    public void setSortNo(Integer sortNo) { this.sortNo = sortNo; }

    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }

    public Date getFinishTime() { return finishTime; }
    public void setFinishTime(Date finishTime) { this.finishTime = finishTime; }
}
