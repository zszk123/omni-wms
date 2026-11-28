package com.ruoyi.wms.mapper;

import com.ruoyi.wms.domain.WmsReceiveDetail;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 收货明细数据层
 */
public interface WmsReceiveDetailMapper {

    /**
     * 批量新增收货明细
     *
     * @param details 收货明细列表
     * @return 影响行数
     */
    int insertBatch(@Param("details") List<WmsReceiveDetail> details);

    /**
     * 按收货单号查询明细
     *
     * @param receiveNo 收货单号
     * @return 收货明细列表
     */
    List<WmsReceiveDetail> selectByReceiveNo(String receiveNo);
}
