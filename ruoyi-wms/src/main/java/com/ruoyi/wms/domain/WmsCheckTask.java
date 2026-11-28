package com.ruoyi.wms.domain;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.io.Serializable;
import java.util.Date;

/**
 * 复核任务对象 wms_check_task
 */
public class WmsCheckTask implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;
    /** 复核单号 */
    private String checkNo;
    /** 关联出库单号 */
    private String orderNo;
    /** 应复核数量 */
    private Integer checkQty;
    /** 实复核数量 */
    private Integer actualQty;
    /** 复核人 */
    private String checkUser;
    /** 状态：1待复核、2已复核、3异常 */
    private Integer status;
    /** 异常说明 */
    private String remark;
    /** 复核时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date checkTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getCheckNo() { return checkNo; }
    public void setCheckNo(String checkNo) { this.checkNo = checkNo; }

    public String getOrderNo() { return orderNo; }
    public void setOrderNo(String orderNo) { this.orderNo = orderNo; }

    public Integer getCheckQty() { return checkQty; }
    public void setCheckQty(Integer checkQty) { this.checkQty = checkQty; }

    public Integer getActualQty() { return actualQty; }
    public void setActualQty(Integer actualQty) { this.actualQty = actualQty; }

    public String getCheckUser() { return checkUser; }
    public void setCheckUser(String checkUser) { this.checkUser = checkUser; }

    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }

    public String getRemark() { return remark; }
    public void setRemark(String remark) { this.remark = remark; }

    public Date getCheckTime() { return checkTime; }
    public void setCheckTime(Date checkTime) { this.checkTime = checkTime; }
}
