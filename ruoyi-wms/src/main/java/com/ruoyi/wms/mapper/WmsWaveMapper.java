package com.ruoyi.wms.mapper;

import com.ruoyi.wms.domain.WmsWave;
import org.apache.ibatis.annotations.Param;

import java.util.List;

/**
 * 波次数据层
 */
public interface WmsWaveMapper {

    /**
     * 新增波次
     *
     * @param wave 波次
     * @return 影响行数
     */
    int insertWave(WmsWave wave);

    /**
     * 按主键查询波次
     *
     * @param id 主键ID
     * @return 波次，不存在时返回null
     */
    WmsWave selectWaveById(Long id);

    /**
     * 查询波次列表
     *
     * @param query 查询条件
     * @return 波次列表
     */
    List<WmsWave> selectWaveList(WmsWave query);

    /**
     * 按波次号查询并锁定
     *
     * @param waveNo 波次号
     * @return 波次，不存在时返回null
     */
    WmsWave selectByNoForUpdate(@Param("waveNo") String waveNo);

    /**
     * 更新波次状态
     *
     * @param waveNo 波次号
     * @param status 目标状态
     * @return 影响行数
     */
    int updateStatus(@Param("waveNo") String waveNo, @Param("status") Integer status);
}
