package com.ruoyi.wms.mapper;

import com.ruoyi.wms.domain.WmsOutOrderDetail;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 出库明细数据层
 */
public interface WmsOutOrderDetailMapper {

    /**
     * 新增出库明细
     *
     * @param detail 出库明细
     * @return 影响行数
     */
    int insertDetail(WmsOutOrderDetail detail);

    /**
     * 按出库单号查询明细
     *
     * @param orderNo 出库单号
     * @return 出库明细列表
     */
    List<WmsOutOrderDetail> selectByOrderNo(@Param("orderNo") String orderNo);
}
