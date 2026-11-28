package com.ruoyi.wms.domain;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.core.domain.BaseEntity;

import java.util.Date;
import java.util.List;

/**
 * 收货主单对象 wms_receive
 */
public class WmsReceive extends BaseEntity {
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;
    /** 收货单号 */
    private String receiveNo;
    /** 预约单号 */
    private String asnNo;
    /** 供应商ID */
    private Long supplierId;
    /** 仓库ID */
    private Long warehouseId;
    /** 收货时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date receiveTime;
    /** 实收总数量 */
    private Integer totalQty;
    /** 状态：1待质检、2已质检、3已完成 */
    private Integer status;
    /** 收货明细 */
    private List<WmsReceiveDetail> details;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getReceiveNo() { return receiveNo; }
    public void setReceiveNo(String receiveNo) { this.receiveNo = receiveNo; }

    public String getAsnNo() { return asnNo; }
    public void setAsnNo(String asnNo) { this.asnNo = asnNo; }

    public Long getSupplierId() { return supplierId; }
    public void setSupplierId(Long supplierId) { this.supplierId = supplierId; }

    public Long getWarehouseId() { return warehouseId; }
    public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }

    public Date getReceiveTime() { return receiveTime; }
    public void setReceiveTime(Date receiveTime) { this.receiveTime = receiveTime; }

    public Integer getTotalQty() { return totalQty; }
    public void setTotalQty(Integer totalQty) { this.totalQty = totalQty; }

    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }

    public List<WmsReceiveDetail> getDetails() { return details; }
    public void setDetails(List<WmsReceiveDetail> details) { this.details = details; }
}
