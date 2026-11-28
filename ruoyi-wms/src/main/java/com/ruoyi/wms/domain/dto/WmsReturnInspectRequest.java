package com.ruoyi.wms.domain.dto;

import jakarta.validation.constraints.NotNull;

/**
 * 退货验货请求
 */
public class WmsReturnInspectRequest {
    /** 验货等级：1可再售、2报损 */
    @NotNull(message = "验货等级不能为空")
    private Integer grade;
    /** 验货备注 */
    private String remark;

    public Integer getGrade() { return grade; }
    public void setGrade(Integer grade) { this.grade = grade; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }
}
