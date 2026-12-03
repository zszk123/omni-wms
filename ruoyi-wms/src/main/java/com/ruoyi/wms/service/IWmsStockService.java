package com.ruoyi.wms.service;

import com.ruoyi.wms.domain.WmsStock;
import com.ruoyi.wms.domain.WmsStockLog;
import com.ruoyi.wms.domain.dto.WmsStockAllocateCommand;
import com.ruoyi.wms.domain.dto.WmsStockAllocation;
import com.ruoyi.wms.domain.dto.WmsStockAllocationResult;
import com.ruoyi.wms.domain.dto.WmsStockAdjustCommand;
import com.ruoyi.wms.domain.dto.WmsStockChangeCommand;
import com.ruoyi.wms.domain.dto.WmsStockMoveCommand;

import java.util.List;

/**
 * 库存核心服务层
 */
public interface IWmsStockService {

    /**
     * 对整单需求执行库存分配，全部明细充足时才增加锁定数量
     *
     * @param command 库存分配命令
     * @return 分配结果；存在缺货时allocations为空并返回全部缺货明细
     */
    WmsStockAllocationResult allocate(WmsStockAllocateCommand command);

    /**
     * 释放指定库位库存的锁定数量，不写库存流水
     *
     * @param warehouseId 仓库ID
     * @param allocations 已分配库存明细
     */
    void release(Long warehouseId, List<WmsStockAllocation> allocations);

    /**
     * 上架增加库存并写入上架流水，库存不存在时自动新增
     *
     * @param command 库存增加命令
     * @return 变更后的库存对象
     */
    WmsStock increase(WmsStockChangeCommand command);

    /**
     * 发运扣减库存总数量和锁定数量，并写入发货流水
     *
     * @param warehouseId 仓库ID
     * @param orderNo 出库单号
     * @param allocations 待发运的分配明细
     * @param operator 操作人
     */
    void ship(Long warehouseId, String orderNo, List<WmsStockAllocation> allocations, String operator);

    /**
     * 在同一仓库内执行移库并写入转出、转入流水
     *
     * @param command 移库命令
     */
    void move(WmsStockMoveCommand command);

    /**
     * 按盘点结果调整库存并写入盘盈或盘亏流水
     *
     * @param command 盘点调整命令
     */
    void adjust(WmsStockAdjustCommand command);

    /**
     * 查询库存列表
     *
     * @param query 查询条件
     * @return 库存列表
     */
    List<WmsStock> selectStockList(WmsStock query);

    /**
     * 根据主键查询库存
     *
     * @param id 库存ID
     * @return 库存对象，不存在时返回null
     */
    WmsStock selectStockById(Long id);

    /**
     * 查询库存流水列表
     *
     * @param query 查询条件
     * @return 库存流水列表
     */
    List<WmsStockLog> selectStockLogList(WmsStockLog query);
}
