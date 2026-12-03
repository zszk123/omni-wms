package com.ruoyi.wms.service;

import com.ruoyi.wms.domain.WmsStockMove;
import com.ruoyi.wms.domain.dto.WmsStockMoveCreateRequest;

import java.util.List;

/**
 * 移库服务
 */
public interface IWmsStockMoveService {

    /**
     * 创建并立即执行移库，库存变更与移库记录在同一事务内完成
     *
     * @param request 移库创建请求
     * @param username 操作人
     * @return 移库单号
     */
    String createMove(WmsStockMoveCreateRequest request, String username);

    /**
     * 按主键查询移库记录
     *
     * @param id 主键ID
     * @return 移库记录，不存在时返回null
     */
    WmsStockMove getMove(Long id);

    /**
     * 查询移库记录列表
     *
     * @param query 移库单号、仓库、物料、批次和库位查询条件
     * @return 移库记录列表
     */
    List<WmsStockMove> listMoves(WmsStockMove query);
}
