package com.ruoyi.wms.mapper;

import com.ruoyi.wms.domain.WmsStockSnapshot;
import org.apache.ibatis.annotations.Param;

import java.time.LocalDate;
import java.util.List;

/**
 * 库存快照数据层
 */
public interface WmsStockSnapshotMapper {

    /**
     * 将当前全量库存写入指定日期的快照，同日重复生成时覆盖数量
     *
     * @param snapshotDate 快照日期
     * @return 写入或更新的记录数
     */
    int insertOrUpdateFromStock(@Param("snapshotDate") LocalDate snapshotDate);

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
