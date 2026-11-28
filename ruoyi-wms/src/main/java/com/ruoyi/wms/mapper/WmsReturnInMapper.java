package com.ruoyi.wms.mapper;

import com.ruoyi.wms.domain.WmsReturnIn;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 退货入库数据层
 */
public interface WmsReturnInMapper {

    /**
     * 新增退货单
     *
     * @param returnIn 退货单
     * @return 影响行数
     */
    int insertReturnIn(WmsReturnIn returnIn);

    /**
     * 按主键查询退货单
     *
     * @param id 主键ID
     * @return 退货单，不存在时返回null
     */
    WmsReturnIn selectReturnInById(Long id);

    /**
     * 查询退货单列表
     *
     * @param query 查询条件
     * @return 退货单列表
     */
    List<WmsReturnIn> selectReturnInList(WmsReturnIn query);

    /**
     * 按退货单号查询并锁定
     *
     * @param returnNo 退货单号
     * @return 退货单，不存在时返回null
     */
    WmsReturnIn selectByNoForUpdate(@Param("returnNo") String returnNo);

    /**
     * 更新验货结果
     *
     * @param returnNo 退货单号
     * @param grade 验货等级
     * @param remark 验货备注
     * @param status 目标状态
     * @return 影响行数
     */
    int updateInspectResult(@Param("returnNo") String returnNo, @Param("grade") Integer grade,
            @Param("remark") String remark, @Param("status") Integer status);

    /**
     * 更新退货单状态
     *
     * @param returnNo 退货单号
     * @param status 目标状态
     * @return 影响行数
     */
    int updateStatus(@Param("returnNo") String returnNo, @Param("status") Integer status);
}
