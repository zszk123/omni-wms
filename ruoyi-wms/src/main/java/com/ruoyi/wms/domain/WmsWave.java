package com.ruoyi.wms.domain;

import java.io.Serializable;
import java.util.Date;
import java.util.List;

/**
 * 波次对象 wms_wave
 */
public class WmsWave implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;
    /** 波次号 */
    private String waveNo;
    /** 仓库ID */
    private Long warehouseId;
    /** 状态：1待拣货、2拣货中、3已完成 */
    private Integer status;
    /** 创建人 */
    private String createBy;
    /** 创建时间 */
    private Date createTime;
    /** 波次下的拣货任务 */
    private List<WmsPickTask> pickTasks;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getWaveNo() { return waveNo; }
    public void setWaveNo(String waveNo) { this.waveNo = waveNo; }

    public Long getWarehouseId() { return warehouseId; }
    public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }

    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }

    public String getCreateBy() { return createBy; }
    public void setCreateBy(String createBy) { this.createBy = createBy; }

    public Date getCreateTime() { return createTime; }
    public void setCreateTime(Date createTime) { this.createTime = createTime; }

    public List<WmsPickTask> getPickTasks() { return pickTasks; }
    public void setPickTasks(List<WmsPickTask> pickTasks) { this.pickTasks = pickTasks; }
}
