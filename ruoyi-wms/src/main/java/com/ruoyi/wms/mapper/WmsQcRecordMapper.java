package com.ruoyi.wms.mapper;

import com.ruoyi.wms.domain.WmsQcRecord;

import java.util.List;

/**
 * 质检记录数据层
 */
public interface WmsQcRecordMapper {

    /**
     * 新增质检记录
     *
     * @param qcRecord 质检记录
     * @return 影响行数
     */
    int insertQcRecord(WmsQcRecord qcRecord);

    /**
     * 按主键查询质检记录
     *
     * @param id 主键ID
     * @return 质检记录，不存在时返回null
     */
    WmsQcRecord selectQcRecordById(Long id);

    /**
     * 查询质检记录列表
     *
     * @param query 查询条件
     * @return 质检记录列表
     */
    List<WmsQcRecord> selectQcRecordList(WmsQcRecord query);
}
