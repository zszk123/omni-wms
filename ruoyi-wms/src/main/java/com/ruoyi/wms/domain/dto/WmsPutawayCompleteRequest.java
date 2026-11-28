package com.ruoyi.wms.domain.dto;

import jakarta.validation.constraints.NotBlank;

/**
 * 上架完成请求
 */
public class WmsPutawayCompleteRequest {
    /** 实际上架库位 */
    @NotBlank(message = "实际库位不能为空")
    private String actualLoc;

    public String getActualLoc() { return actualLoc; }
    public void setActualLoc(String actualLoc) { this.actualLoc = actualLoc; }
}
