package com.ruoyi.wms.domain;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.io.Serializable;
import java.util.Date;

/**
 * 质检记录对象 wms_qc_record
 */
public class WmsQcRecord implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;
    /** 质检单号 */
    private String qcNo;
    /** 收货单号 */
    private String receiveNo;
    /** 物料ID */
    private Long itemId;
    /** 批次号 */
    private String batchNo;
    /** 送检数量 */
    private Integer qcQty;
    /** 合格数量 */
    private Integer qualifiedQty;
    /** 不合格数量 */
    private Integer unqualifiedQty;
    /** 不合格处理方式：1退货、3报废 */
    private Integer handleType;
    /** 质检人 */
    private String qcUser;
    /** 质检时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date qcTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getQcNo() { return qcNo; }
    public void setQcNo(String qcNo) { this.qcNo = qcNo; }

    public String getReceiveNo() { return receiveNo; }
    public void setReceiveNo(String receiveNo) { this.receiveNo = receiveNo; }

    public Long getItemId() { return itemId; }
    public void setItemId(Long itemId) { this.itemId = itemId; }

    public String getBatchNo() { return batchNo; }
    public void setBatchNo(String batchNo) { this.batchNo = batchNo; }

    public Integer getQcQty() { return qcQty; }
    public void setQcQty(Integer qcQty) { this.qcQty = qcQty; }

    public Integer getQualifiedQty() { return qualifiedQty; }
    public void setQualifiedQty(Integer qualifiedQty) { this.qualifiedQty = qualifiedQty; }

    public Integer getUnqualifiedQty() { return unqualifiedQty; }
    public void setUnqualifiedQty(Integer unqualifiedQty) { this.unqualifiedQty = unqualifiedQty; }

    public Integer getHandleType() { return handleType; }
    public void setHandleType(Integer handleType) { this.handleType = handleType; }

    public String getQcUser() { return qcUser; }
    public void setQcUser(String qcUser) { this.qcUser = qcUser; }

    public Date getQcTime() { return qcTime; }
    public void setQcTime(Date qcTime) { this.qcTime = qcTime; }
}
