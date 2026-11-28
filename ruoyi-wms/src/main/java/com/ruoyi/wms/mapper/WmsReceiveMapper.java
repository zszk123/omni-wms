package com.ruoyi.wms.mapper;

import com.ruoyi.wms.domain.WmsReceive;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 收货主单数据层
 */
public interface WmsReceiveMapper {

    /**
     * 新增收货主单
     *
     * @param receive 收货主单
     * @return 影响行数
     */
    int insertReceive(WmsReceive receive);

    /**
     * 按主键查询收货主单
     *
     * @param id 主键ID
     * @return 收货主单，不存在时返回null
     */
    WmsReceive selectReceiveById(Long id);

    /**
     * 查询收货主单列表
     *
     * @param query 查询条件
     * @return 收货主单列表
     */
    List<WmsReceive> selectReceiveList(WmsReceive query);

    /**
     * 按收货单号查询并锁定主单
     *
     * @param receiveNo 收货单号
     * @return 收货主单，不存在时返回null
     */
    WmsReceive selectByNoForUpdate(String receiveNo);

    /**
     * 更新收货状态
     *
     * @param receiveNo 收货单号
     * @param status 目标状态
     * @return 影响行数
     */
    int updateReceiveStatus(@Param("receiveNo") String receiveNo, @Param("status") Integer status);
}
