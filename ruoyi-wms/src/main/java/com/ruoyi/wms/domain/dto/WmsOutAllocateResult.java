package com.ruoyi.wms.domain.dto;

import com.ruoyi.wms.domain.WmsPickTask;

import java.util.ArrayList;
import java.util.List;

/**
 * 出库整单分配结果
 */
public class WmsOutAllocateResult {
    /** 是否整单分配成功 */
    private boolean success;
    /** 出库单号 */
    private String orderNo;
    /** 出库单状态 */
    private Integer status;
    /** 缺货标记 */
    private Integer shortageFlag;
    /** 分配成功后生成的拣货任务 */
    private List<WmsPickTask> tasks = new ArrayList<>();
    /** 缺货明细 */
    private List<WmsStockShortage> shortages = new ArrayList<>();

    public boolean isSuccess() { return success; }
    public void setSuccess(boolean success) { this.success = success; }

    public String getOrderNo() { return orderNo; }
    public void setOrderNo(String orderNo) { this.orderNo = orderNo; }

    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }

    public Integer getShortageFlag() { return shortageFlag; }
    public void setShortageFlag(Integer shortageFlag) { this.shortageFlag = shortageFlag; }

    public List<WmsPickTask> getTasks() { return tasks; }
    public void setTasks(List<WmsPickTask> tasks) { this.tasks = tasks; }

    public List<WmsStockShortage> getShortages() { return shortages; }
    public void setShortages(List<WmsStockShortage> shortages) { this.shortages = shortages; }
}
