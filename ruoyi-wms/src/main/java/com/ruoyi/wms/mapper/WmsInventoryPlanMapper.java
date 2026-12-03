package com.ruoyi.wms.mapper;

import com.ruoyi.wms.domain.WmsInventoryPlan;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

/**
 * 盘点计划数据层
 */
public interface WmsInventoryPlanMapper {

    /**
     * 新增盘点计划
     *
     * @param plan 盘点计划
     * @return 影响行数
     */
    int insertPlan(WmsInventoryPlan plan);

    /**
     * 按主键查询盘点计划
     *
     * @param id 主键ID
     * @return 盘点计划，不存在时返回null
     */
    WmsInventoryPlan selectPlanById(Long id);

    /**
     * 按盘点单号查询并锁定计划，用于串行化同一计划的开始、提交、调整、完成和取消
     *
     * @param planNo 盘点单号
     * @return 盘点计划，不存在时返回null
     */
    WmsInventoryPlan selectPlanByNoForUpdate(String planNo);

    /**
     * 查询盘点计划列表
     *
     * @param query 盘点单号、仓库、类型和状态查询条件
     * @return 盘点计划列表
     */
    List<WmsInventoryPlan> selectPlanList(WmsInventoryPlan query);

    /**
     * 按原状态更新计划状态，仅当当前状态等于原状态时生效
     *
     * @param planNo 盘点单号
     * @param fromStatus 原状态
     * @param toStatus 目标状态
     * @return 影响行数
     */
    int updatePlanStatus(@Param("planNo") String planNo, @Param("fromStatus") Integer fromStatus,
            @Param("toStatus") Integer toStatus);

    /**
     * 完成盘点计划，状态由盘点中置为已完成并记录完成时间
     *
     * @param planNo 盘点单号
     * @param finishTime 完成时间
     * @return 影响行数
     */
    int finishPlan(@Param("planNo") String planNo, @Param("finishTime") Date finishTime);
}
