package com.ruoyi.wms.mapper;

import com.ruoyi.wms.domain.WmsAsn;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 到货预约主单数据层
 */
public interface WmsAsnMapper {

    /**
     * 新增预约主单
     *
     * @param asn 预约主单
     * @return 影响行数
     */
    int insertAsn(WmsAsn asn);

    /**
     * 按主键查询预约主单
     *
     * @param id 主键ID
     * @return 预约主单，不存在时返回null
     */
    WmsAsn selectAsnById(Long id);

    /**
     * 查询预约主单列表
     *
     * @param query 查询条件
     * @return 预约主单列表
     */
    List<WmsAsn> selectAsnList(WmsAsn query);

    /**
     * 按预约单号查询并锁定主单
     *
     * @param asnNo 预约单号
     * @return 预约主单，不存在时返回null
     */
    WmsAsn selectByNoForUpdate(String asnNo);

    /**
     * 更新预约状态
     *
     * @param asnNo 预约单号
     * @param status 目标状态
     * @return 影响行数
     */
    int updateAsnStatus(@Param("asnNo") String asnNo, @Param("status") Integer status);
}
