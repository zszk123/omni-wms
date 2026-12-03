package com.ruoyi.wms.domain;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.io.Serializable;
import java.util.Date;

/**
 * 盘点明细对象 wms_inventory_detail，同时承担差异处理记录
 */
public class WmsInventoryDetail implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 明细状态：待盘 */
    public static final int STATUS_PENDING = 1;
    /** 明细状态：已盘 */
    public static final int STATUS_COUNTED = 2;
    /** 明细状态：已调整库存 */
    public static final int STATUS_ADJUSTED = 3;

    /** 主键ID */
    private Long id;
    /** 盘点单号 */
    private String planNo;
    /** 库位编码 */
    private String locationCode;
    /** 物料ID */
    private Long itemId;
    /** 批次号，无批次为空串 */
    private String batchNo;
    /** 账面数量（开始盘点时的快照） */
    private Integer bookQty;
    /** 实盘数量，null表示尚未盘点 */
    private Integer actualQty;
    /** 差异数量，正为盘盈、负为盘亏，由数据库生成列计算 */
    private Integer diffQty;
    /** 盘点人 */
    private String inventoryUser;
    /** 盘点时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date inventoryTime;
    /** 差异原因 */
    private String reason;
    /** 差异处理人 */
    private String handler;
    /** 差异处理时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date handleTime;
    /** 状态 1待盘 2已盘 3已调整库存 */
    private Integer status;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getPlanNo() { return planNo; }
    public void setPlanNo(String planNo) { this.planNo = planNo; }

    public String getLocationCode() { return locationCode; }
    public void setLocationCode(String locationCode) { this.locationCode = locationCode; }

    public Long getItemId() { return itemId; }
    public void setItemId(Long itemId) { this.itemId = itemId; }

    public String getBatchNo() { return batchNo; }
    public void setBatchNo(String batchNo) { this.batchNo = batchNo; }

    public Integer getBookQty() { return bookQty; }
    public void setBookQty(Integer bookQty) { this.bookQty = bookQty; }

    public Integer getActualQty() { return actualQty; }
    public void setActualQty(Integer actualQty) { this.actualQty = actualQty; }

    public Integer getDiffQty() { return diffQty; }
    public void setDiffQty(Integer diffQty) { this.diffQty = diffQty; }

    public String getInventoryUser() { return inventoryUser; }
    public void setInventoryUser(String inventoryUser) { this.inventoryUser = inventoryUser; }

    public Date getInventoryTime() { return inventoryTime; }
    public void setInventoryTime(Date inventoryTime) { this.inventoryTime = inventoryTime; }

    public String getReason() { return reason; }
    public void setReason(String reason) { this.reason = reason; }

    public String getHandler() { return handler; }
    public void setHandler(String handler) { this.handler = handler; }

    public Date getHandleTime() { return handleTime; }
    public void setHandleTime(Date handleTime) { this.handleTime = handleTime; }

    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
}
