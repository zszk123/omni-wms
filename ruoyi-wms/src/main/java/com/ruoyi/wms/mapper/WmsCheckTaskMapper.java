package com.ruoyi.wms.mapper;

import com.ruoyi.wms.domain.WmsCheckTask;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

/**
 * 复核任务数据层
 */
public interface WmsCheckTaskMapper {

    /**
     * 新增复核任务
     *
     * @param task 复核任务
     * @return 影响行数
     */
    int insertCheckTask(WmsCheckTask task);

    /**
     * 按主键查询复核任务
     *
     * @param id 主键ID
     * @return 复核任务，不存在时返回null
     */
    WmsCheckTask selectCheckTaskById(Long id);

    /**
     * 查询复核任务列表
     *
     * @param query 查询条件
     * @return 复核任务列表
     */
    List<WmsCheckTask> selectCheckTaskList(WmsCheckTask query);

    /**
     * 按复核单号查询并锁定
     *
     * @param checkNo 复核单号
     * @return 复核任务，不存在时返回null
     */
    WmsCheckTask selectByNoForUpdate(@Param("checkNo") String checkNo);

    /**
     * 提交复核结果
     *
     * @param checkNo 复核单号
     * @param actualQty 实复核数量
     * @param checkUser 复核人
     * @param status 复核状态
     * @param remark 异常说明
     * @param checkTime 复核时间
     * @return 影响行数
     */
    int submitCheckTask(@Param("checkNo") String checkNo, @Param("actualQty") Integer actualQty,
            @Param("checkUser") String checkUser, @Param("status") Integer status,
            @Param("remark") String remark, @Param("checkTime") Date checkTime);

    /**
     * 按出库单号查询复核任务
     *
     * @param orderNo 出库单号
     * @return 复核任务列表
     */
    List<WmsCheckTask> selectByOrderNo(@Param("orderNo") String orderNo);
}
