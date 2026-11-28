package com.ruoyi.wms.mapper;

import com.ruoyi.wms.domain.WmsPutawayTask;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

/**
 * 上架任务数据层
 */
public interface WmsPutawayTaskMapper {

    /**
     * 新增上架任务
     *
     * @param task 上架任务
     * @return 影响行数
     */
    int insertTask(WmsPutawayTask task);

    /**
     * 按主键查询上架任务
     *
     * @param id 主键ID
     * @return 上架任务，不存在时返回null
     */
    WmsPutawayTask selectPutawayTaskById(Long id);

    /**
     * 查询上架任务列表
     *
     * @param query 查询条件
     * @return 上架任务列表
     */
    List<WmsPutawayTask> selectPutawayTaskList(WmsPutawayTask query);

    /**
     * 统计来源单据的未完成任务数
     *
     * @param sourceType 来源类型
     * @param sourceNo 来源单号
     * @return 未完成任务数
     */
    int countUnfinishedBySource(@Param("sourceType") Integer sourceType, @Param("sourceNo") String sourceNo);

    /**
     * 按任务号查询并锁定上架任务
     *
     * @param taskNo 上架任务号
     * @return 上架任务，不存在时返回null
     */
    WmsPutawayTask selectByNoForUpdate(@Param("taskNo") String taskNo);

    /**
     * 领取上架任务
     *
     * @param taskNo 上架任务号
     * @param assignUser 领取人
     * @return 影响行数
     */
    int claimTask(@Param("taskNo") String taskNo, @Param("assignUser") String assignUser);

    /**
     * 完成上架任务
     *
     * @param taskNo 上架任务号
     * @param actualLoc 实际上架库位
     * @param assignUser 领取人
     * @param finishTime 完成时间
     * @return 影响行数
     */
    int completeTask(@Param("taskNo") String taskNo, @Param("actualLoc") String actualLoc,
            @Param("assignUser") String assignUser, @Param("finishTime") Date finishTime);
}
