package com.ruoyi.wms.mapper;

import com.ruoyi.wms.domain.WmsStock;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 库存数据层，仅允许库存服务调用
 */
public interface WmsStockMapper {

    /**
     * 根据主键查询库存
     *
     * @param id 库存ID
     * @return 库存对象，不存在时返回null
     */
    WmsStock selectStockById(Long id);

    /**
     * 查询库存列表
     *
     * @param stock 查询条件
     * @return 库存列表
     */
    List<WmsStock> selectStockList(WmsStock stock);

    /**
     * 新增库存记录
     *
     * @param stock 库存对象
     * @return 受影响行数
     */
    int insertStock(WmsStock stock);

    /**
     * 按库存唯一维度查询并锁定记录
     *
     * @param warehouseId 仓库ID
     * @param locationCode 库位编码
     * @param itemId 物料ID
     * @param batchNo 批次号
     * @return 库存对象，不存在时返回null
     */
    WmsStock selectForUpdate(@Param("warehouseId") Long warehouseId,
            @Param("locationCode") String locationCode, @Param("itemId") Long itemId,
            @Param("batchNo") String batchNo);

    /**
     * 查询可分配库存并锁定记录
     *
     * @param warehouseId 仓库ID
     * @param itemId 物料ID
     * @param batchNo 指定批次号，空串表示不限制批次
     * @return 可分配库存列表
     */
    List<WmsStock> selectAvailableForUpdate(@Param("warehouseId") Long warehouseId,
            @Param("itemId") Long itemId, @Param("batchNo") String batchNo);

    /**
     * 增加库存总数量
     *
     * @param id 库存ID
     * @param qty 增加数量
     * @return 受影响行数
     */
    int increaseQty(@Param("id") Long id, @Param("qty") Integer qty);

    /**
     * 增加锁定数量，仅在可用数量充足时更新
     *
     * @param id 库存ID
     * @param qty 锁定数量
     * @return 受影响行数
     */
    int increaseLockedQty(@Param("id") Long id, @Param("qty") Integer qty);

    /**
     * 减少锁定数量，仅在锁定数量充足时更新
     *
     * @param id 库存ID
     * @param qty 释放数量
     * @return 受影响行数
     */
    int decreaseLockedQty(@Param("id") Long id, @Param("qty") Integer qty);

    /**
     * 发运时同时扣减库存总数量和锁定数量
     *
     * @param id 库存ID
     * @param qty 发运数量
     * @return 受影响行数
     */
    int decreaseShippedQty(@Param("id") Long id, @Param("qty") Integer qty);
}
