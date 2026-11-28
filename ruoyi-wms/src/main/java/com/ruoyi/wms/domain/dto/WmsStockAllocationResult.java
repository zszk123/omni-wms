package com.ruoyi.wms.domain.dto;

import java.util.ArrayList;
import java.util.List;

/**
 * 整单库存分配结果
 */
public class WmsStockAllocationResult {
    /** 成功分配明细，存在缺货时为空 */
    private List<WmsStockAllocation> allocations = new ArrayList<>();
    /** 缺货明细 */
    private List<WmsStockShortage> shortages = new ArrayList<>();

    public List<WmsStockAllocation> getAllocations() { return allocations; }
    public void setAllocations(List<WmsStockAllocation> allocations) { this.allocations = allocations; }

    public List<WmsStockShortage> getShortages() { return shortages; }
    public void setShortages(List<WmsStockShortage> shortages) { this.shortages = shortages; }

    /**
     * 判断整单是否分配成功
     *
     * @return 没有缺货明细时返回true
     */
    public boolean isSuccess() { return shortages == null || shortages.isEmpty(); }
}
