package com.ruoyi.wms.domain;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.core.domain.BaseEntity;

import java.util.Date;
import java.util.List;

/**
 * 到货预约主单对象 wms_asn
 */
public class WmsAsn extends BaseEntity {
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;
    /** 预约单号 */
    private String asnNo;
    /** 供应商ID */
    private Long supplierId;
    /** 仓库ID */
    private Long warehouseId;
    /** 预计到货时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date expectArrive;
    /** 状态：1待收货、2已收货、3已取消 */
    private Integer status;
    /** 预约明细 */
    private List<WmsAsnDetail> details;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getAsnNo() { return asnNo; }
    public void setAsnNo(String asnNo) { this.asnNo = asnNo; }

    public Long getSupplierId() { return supplierId; }
    public void setSupplierId(Long supplierId) { this.supplierId = supplierId; }

    public Long getWarehouseId() { return warehouseId; }
    public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }

    public Date getExpectArrive() { return expectArrive; }
    public void setExpectArrive(Date expectArrive) { this.expectArrive = expectArrive; }

    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }

    public List<WmsAsnDetail> getDetails() { return details; }
    public void setDetails(List<WmsAsnDetail> details) { this.details = details; }
}
