package com.ruoyi.wms.domain.dto;

import java.util.List;

/**
 * 库存分配命令
 */
public class WmsStockAllocateCommand {
    /** 仓库ID */
    private Long warehouseId;
    /** 出库单号 */
    private String orderNo;
    /** 待分配明细 */
    private List<WmsStockAllocateItem> items;

    public Long getWarehouseId() { return warehouseId; }
    public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }

    public String getOrderNo() { return orderNo; }
    public void setOrderNo(String orderNo) { this.orderNo = orderNo; }

    public List<WmsStockAllocateItem> getItems() { return items; }
    public void setItems(List<WmsStockAllocateItem> items) { this.items = items; }
}
