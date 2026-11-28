package com.ruoyi.wms.mapper;

import com.ruoyi.wms.domain.WmsPickTask;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

/**
 * 拣货任务数据层
 */
public interface WmsPickTaskMapper {

    /**
     * 新增拣货任务
     *
     * @param task 拣货任务
     * @return 影响行数
     */
    int insertTask(WmsPickTask task);

    /**
     * 按主键查询拣货任务
     *
     * @param id 主键ID
     * @return 拣货任务，不存在时返回null
     */
    WmsPickTask selectTaskById(Long id);

    /**
     * 查询拣货任务列表
     *
     * @param query 查询条件
     * @return 拣货任务列表
     */
    List<WmsPickTask> selectPickTaskList(WmsPickTask query);

    /**
     * 按出库单号查询拣货任务
     *
     * @param orderNo 出库单号
     * @return 拣货任务列表
     */
    List<WmsPickTask> selectByOrderNo(@Param("orderNo") String orderNo);

    /**
     * 按波次号查询拣货任务
     *
     * @param waveNo 波次号
     * @return 拣货任务列表
     */
    List<WmsPickTask> selectByWaveNo(@Param("waveNo") String waveNo);

    /**
     * 按任务号查询并锁定拣货任务
     *
     * @param taskNo 拣货任务号
     * @return 拣货任务，不存在时返回null
     */
    WmsPickTask selectByNoForUpdate(@Param("taskNo") String taskNo);

    /**
     * 回填波次号，仅对未加入波次的任务生效
     *
     * @param taskNo 拣货任务号
     * @param waveNo 波次号
     * @return 影响行数
     */
    int updateWaveNo(@Param("taskNo") String taskNo, @Param("waveNo") String waveNo);

    /**
     * 取消出库单下待拣和拣货中的任务
     *
     * @param orderNo 出库单号
     * @return 影响行数
     */
    int cancelPendingByOrder(@Param("orderNo") String orderNo);

    /**
     * 统计订单下未加入波次且未取消的任务数量
     *
     * @param orderNo 出库单号
     * @return 任务数量
     */
    int countUnwavedByOrder(@Param("orderNo") String orderNo);

    /**
     * 将订单下未加入波次的任务回填波次号
     *
     * @param orderNo 出库单号
     * @param waveNo 波次号
     * @return 影响行数
     */
    int assignWaveByOrder(@Param("orderNo") String orderNo, @Param("waveNo") String waveNo);

    /**
     * 开始拣货
     *
     * @param taskNo 拣货任务号
     * @param pickUser 拣货人
     * @return 影响行数
     */
    int startTask(@Param("taskNo") String taskNo, @Param("pickUser") String pickUser);

    /**
     * 完成拣货
     *
     * @param taskNo 拣货任务号
     * @param pickedQty 实拣数量
     * @param finishTime 完成时间
     * @return 影响行数
     */
    int completeTask(@Param("taskNo") String taskNo, @Param("pickedQty") Integer pickedQty,
            @Param("finishTime") Date finishTime);

    /**
     * 统计订单下未完成的拣货任务数量
     *
     * @param orderNo 出库单号
     * @return 任务数量
     */
    int countUnfinishedByOrder(@Param("orderNo") String orderNo);

    /**
     * 统计波次下未完成的拣货任务数量
     *
     * @param waveNo 波次号
     * @return 任务数量
     */
    int countUnfinishedByWave(@Param("waveNo") String waveNo);

    /**
     * 统计订单下已完成任务的应拣数量合计
     *
     * @param orderNo 出库单号
     * @return 应复核数量
     */
    int sumCompletedQtyByOrder(@Param("orderNo") String orderNo);
}
