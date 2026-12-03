package com.ruoyi.wms.service;

import com.ruoyi.wms.domain.WmsStockSnapshot;

import java.time.LocalDate;
import java.util.List;

/**
 * 库存快照服务
 */
public interface IWmsStockSnapshotService {

    /**
     * 生成指定日期的库存快照，仅允许生成当天快照，重复生成时覆盖数量
     *
     * @param snapshotDate 快照日期，为空时取当天
     * @return 当天快照记录数
     */
    int generateSnapshot(LocalDate snapshotDate);

    /**
     * 按主键查询库存快照
     *
     * @param id 主键ID
     * @return 库存快照，不存在时返回null
     */
    WmsStockSnapshot selectStockSnapshotById(Long id);

    /**
     * 查询库存快照列表
     *
     * @param query 快照日期、仓库、库位、物料和批次查询条件
     * @return 库存快照列表
     */
    List<WmsStockSnapshot> selectStockSnapshotList(WmsStockSnapshot query);
}
