package com.ruoyi.wms.domain;

import java.io.Serializable;

/**
 * 出库明细对象 wms_out_order_detail
 */
public class WmsOutOrderDetail implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;
    /** 关联出库单号 */
    private String orderNo;
    /** 物料ID */
    private Long itemId;
    /** 指定批次号 */
    private String batchNo;
    /** 订单数量 */
    private Integer orderQty;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getOrderNo() { return orderNo; }
    public void setOrderNo(String orderNo) { this.orderNo = orderNo; }

    public Long getItemId() { return itemId; }
    public void setItemId(Long itemId) { this.itemId = itemId; }

    public String getBatchNo() { return batchNo; }
    public void setBatchNo(String batchNo) { this.batchNo = batchNo; }

    public Integer getOrderQty() { return orderQty; }
    public void setOrderQty(Integer orderQty) { this.orderQty = orderQty; }
}
