package com.ruoyi.wms.domain;

import com.fasterxml.jackson.annotation.JsonProperty;

import java.io.Serializable;

/**
 * 收货明细对象 wms_receive_detail
 */
public class WmsReceiveDetail implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;
    /** 收货单号 */
    private String receiveNo;
    /** 物料ID */
    private Long itemId;
    /** 批次号 */
    private String batchNo;
    /** 预计数量 */
    private Integer expectQty;
    /** 实收数量 */
    private Integer receivedQty;
    /** 差异数量，由数据库生成 */
    private Integer diffQty;
    /** 差异原因 */
    private String diffReason;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getReceiveNo() { return receiveNo; }
    public void setReceiveNo(String receiveNo) { this.receiveNo = receiveNo; }

    public Long getItemId() { return itemId; }
    public void setItemId(Long itemId) { this.itemId = itemId; }

    public String getBatchNo() { return batchNo; }
    public void setBatchNo(String batchNo) { this.batchNo = batchNo; }

    public Integer getExpectQty() { return expectQty; }
    public void setExpectQty(Integer expectQty) { this.expectQty = expectQty; }

    public Integer getReceivedQty() { return receivedQty; }
    public void setReceivedQty(Integer receivedQty) { this.receivedQty = receivedQty; }

    @JsonProperty(access = JsonProperty.Access.READ_ONLY)
    public Integer getDiffQty() { return diffQty; }
    public void setDiffQty(Integer diffQty) { this.diffQty = diffQty; }

    public String getDiffReason() { return diffReason; }
    public void setDiffReason(String diffReason) { this.diffReason = diffReason; }
}
