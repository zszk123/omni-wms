package com.ruoyi.wms.domain.dto;

import java.util.ArrayList;
import java.util.List;

/**
 * 质检提交结果
 */
public class WmsQcResult {
    /** 质检单号列表 */
    private List<String> qcNos = new ArrayList<>();
    /** 上架任务号列表 */
    private List<String> taskNos = new ArrayList<>();

    public List<String> getQcNos() { return qcNos; }
    public void setQcNos(List<String> qcNos) { this.qcNos = qcNos; }

    public List<String> getTaskNos() { return taskNos; }
    public void setTaskNos(List<String> taskNos) { this.taskNos = taskNos; }
}
