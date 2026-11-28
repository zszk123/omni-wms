package com.ruoyi.wms.mapper;

import com.ruoyi.wms.domain.WmsShip;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 发运数据层
 */
public interface WmsShipMapper {

    /**
     * 新增发运单
     *
     * @param ship 发运单
     * @return 影响行数
     */
    int insertShip(WmsShip ship);

    /**
     * 按主键查询发运单
     *
     * @param id 主键ID
     * @return 发运单，不存在时返回null
     */
    WmsShip selectShipById(Long id);

    /**
     * 查询发运单列表
     *
     * @param query 查询条件
     * @return 发运单列表
     */
    List<WmsShip> selectShipList(WmsShip query);

    /**
     * 按运单号查询发运单
     *
     * @param trackingNo 快递运单号
     * @return 发运单，不存在时返回null
     */
    WmsShip selectByTrackingNo(@Param("trackingNo") String trackingNo);
}
