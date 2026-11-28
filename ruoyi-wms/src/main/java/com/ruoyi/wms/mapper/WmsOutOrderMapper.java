package com.ruoyi.wms.mapper;

import com.ruoyi.wms.domain.WmsOutOrder;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 出库单数据层
 */
public interface WmsOutOrderMapper {

    /**
     * 新增出库单
     *
     * @param order 出库单
     * @return 影响行数
     */
    int insertOrder(WmsOutOrder order);

    /**
     * 按主键查询出库单
     *
     * @param id 主键ID
     * @return 出库单，不存在时返回null
     */
    WmsOutOrder selectOrderById(Long id);

    /**
     * 查询出库单列表
     *
     * @param query 查询条件
     * @return 出库单列表
     */
    List<WmsOutOrder> selectOrderList(WmsOutOrder query);

    /**
     * 按出库单号查询并锁定
     *
     * @param orderNo 出库单号
     * @return 出库单，不存在时返回null
     */
    WmsOutOrder selectByNoForUpdate(@Param("orderNo") String orderNo);

    /**
     * 按出库单号查询，不加锁
     *
     * @param orderNo 出库单号
     * @return 出库单，不存在时返回null
     */
    WmsOutOrder selectOrderByNo(@Param("orderNo") String orderNo);

    /**
     * 更新出库单状态
     *
     * @param orderNo 出库单号
     * @param status 目标状态
     * @return 影响行数
     */
    int updateStatus(@Param("orderNo") String orderNo, @Param("status") Integer status);

    /**
     * 更新缺货标记
     *
     * @param orderNo 出库单号
     * @param shortageFlag 缺货标记
     * @return 影响行数
     */
    int updateShortageFlag(@Param("orderNo") String orderNo, @Param("shortageFlag") Integer shortageFlag);
}
