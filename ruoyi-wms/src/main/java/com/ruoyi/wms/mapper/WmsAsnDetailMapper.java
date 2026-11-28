package com.ruoyi.wms.mapper;

import com.ruoyi.wms.domain.WmsAsnDetail;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 到货预约明细数据层
 */
public interface WmsAsnDetailMapper {

    /**
     * 批量新增预约明细
     *
     * @param details 预约明细列表
     * @return 影响行数
     */
    int insertBatch(@Param("details") List<WmsAsnDetail> details);

    /**
     * 按预约单号查询明细
     *
     * @param asnNo 预约单号
     * @return 预约明细列表
     */
    List<WmsAsnDetail> selectByAsnNo(String asnNo);
}
