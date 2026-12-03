package com.ruoyi.wms.mapper;

import com.ruoyi.wms.domain.WmsStockMove;

import java.util.List;

/**
 * 移库记录数据层
 */
public interface WmsStockMoveMapper {

    /**
     * 新增移库记录
     *
     * @param stockMove 移库记录
     * @return 影响行数
     */
    int insertStockMove(WmsStockMove stockMove);

    /**
     * 按主键查询移库记录
     *
     * @param id 主键ID
     * @return 移库记录，不存在时返回null
     */
    WmsStockMove selectStockMoveById(Long id);

    /**
     * 查询移库记录列表
     *
     * @param query 查询条件
     * @return 移库记录列表
     */
    List<WmsStockMove> selectStockMoveList(WmsStockMove query);
}
