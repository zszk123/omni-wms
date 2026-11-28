package com.ruoyi.wms.domain;

import java.io.Serializable;

/**
 * 到货预约明细对象 wms_asn_detail
 */
public class WmsAsnDetail implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;
    /** 预约单号 */
    private String asnNo;
    /** 物料ID */
    private Long itemId;
    /** 预计数量 */
    private Integer expectQty;
    /** 批次号 */
    private String batchNo;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getAsnNo() { return asnNo; }
    public void setAsnNo(String asnNo) { this.asnNo = asnNo; }

    public Long getItemId() { return itemId; }
    public void setItemId(Long itemId) { this.itemId = itemId; }

    public Integer getExpectQty() { return expectQty; }
    public void setExpectQty(Integer expectQty) { this.expectQty = expectQty; }

    public String getBatchNo() { return batchNo; }
    public void setBatchNo(String batchNo) { this.batchNo = batchNo; }
}
