package com.ruoyi.wms.domain;

import com.fasterxml.jackson.annotation.JsonFormat;

import java.io.Serializable;
import java.util.Date;

/**
 * 移库记录对象 wms_stock_move
 */
public class WmsStockMove implements Serializable {
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;
    /** 移库单号 */
    private String moveNo;
    /** 仓库ID */
    private Long warehouseId;
    /** 物料ID(SKU) */
    private Long itemId;
    /** 批次号，无批次为空串 */
    private String batchNo;
    /** 原库位编码 */
    private String fromLocation;
    /** 目标库位编码 */
    private String toLocation;
    /** 移库数量 */
    private Integer moveQty;
    /** 操作人 */
    private String moveUser;
    /** 移库时间 */
    @JsonFormat(pattern = "yyyy-MM-dd HH:mm:ss")
    private Date moveTime;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getMoveNo() { return moveNo; }
    public void setMoveNo(String moveNo) { this.moveNo = moveNo; }

    public Long getWarehouseId() { return warehouseId; }
    public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }

    public Long getItemId() { return itemId; }
    public void setItemId(Long itemId) { this.itemId = itemId; }

    public String getBatchNo() { return batchNo; }
    public void setBatchNo(String batchNo) { this.batchNo = batchNo; }

    public String getFromLocation() { return fromLocation; }
    public void setFromLocation(String fromLocation) { this.fromLocation = fromLocation; }

    public String getToLocation() { return toLocation; }
    public void setToLocation(String toLocation) { this.toLocation = toLocation; }

    public Integer getMoveQty() { return moveQty; }
    public void setMoveQty(Integer moveQty) { this.moveQty = moveQty; }

    public String getMoveUser() { return moveUser; }
    public void setMoveUser(String moveUser) { this.moveUser = moveUser; }

    public Date getMoveTime() { return moveTime; }
    public void setMoveTime(Date moveTime) { this.moveTime = moveTime; }
}
