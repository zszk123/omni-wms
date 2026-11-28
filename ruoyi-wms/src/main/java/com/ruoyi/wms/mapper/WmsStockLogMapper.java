package com.ruoyi.wms.mapper;

import com.ruoyi.wms.domain.WmsStockLog;

import java.util.List;

/**
 * 库存流水数据层，仅允许库存服务调用
 */
public interface WmsStockLogMapper {

    /**
     * 查询库存流水列表
     *
     * @param stockLog 查询条件
     * @return 库存流水列表
     */
    List<WmsStockLog> selectStockLogList(WmsStockLog stockLog);

    /**
     * 新增库存流水
     *
     * @param stockLog 库存流水
     * @return 受影响行数
     */
    int insertStockLog(WmsStockLog stockLog);
}
