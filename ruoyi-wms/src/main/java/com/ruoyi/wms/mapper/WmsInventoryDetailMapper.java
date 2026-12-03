package com.ruoyi.wms.mapper;

import com.ruoyi.wms.domain.WmsInventoryDetail;
import org.apache.ibatis.annotations.Param;

import java.util.Date;
import java.util.List;

/**
 * 盘点明细数据层
 */
public interface WmsInventoryDetailMapper {

    /**
     * 批量新增待盘明细，差异数量由数据库生成列自动计算
     *
     * @param details 明细列表，不可为空
     * @return 影响行数
     */
    int batchInsertDetails(@Param("details") List<WmsInventoryDetail> details);

    /**
     * 查询计划下的全部明细
     *
     * @param planNo 盘点单号
     * @return 明细列表
     */
    List<WmsInventoryDetail> selectDetailsByPlanNo(String planNo);

    /**
     * 按主键查询并锁定明细
     *
     * @param id 主键ID
     * @return 明细，不存在时返回null
     */
    WmsInventoryDetail selectDetailByIdForUpdate(Long id);

    /**
     * 统计计划下指定状态的明细数量
     *
     * @param planNo 盘点单号
     * @param status 明细状态
     * @return 明细数量
     */
    int countByPlanNoAndStatus(@Param("planNo") String planNo, @Param("status") Integer status);

    /**
     * 统计计划下已盘但实盘与账面不一致的明细数量
     *
     * @param planNo 盘点单号
     * @return 存在差异的已盘明细数量
     */
    int countDiffByPlanNo(@Param("planNo") String planNo);

    /**
     * 提交实盘结果，仅当明细处于待盘状态时生效
     *
     * @param id 明细ID
     * @param actualQty 实盘数量
     * @param reason 差异原因
     * @param inventoryUser 盘点人
     * @param inventoryTime 盘点时间
     * @return 影响行数
     */
    int submitDetail(@Param("id") Long id, @Param("actualQty") Integer actualQty,
            @Param("reason") String reason, @Param("inventoryUser") String inventoryUser,
            @Param("inventoryTime") Date inventoryTime);

    /**
     * 记录差异处理结果，仅当明细处于已盘状态时生效
     *
     * @param id 明细ID
     * @param handler 处理人
     * @param handleTime 处理时间
     * @return 影响行数
     */
    int adjustDetail(@Param("id") Long id, @Param("handler") String handler,
            @Param("handleTime") Date handleTime);

    /**
     * 按原状态批量更新计划下明细状态
     *
     * @param planNo 盘点单号
     * @param fromStatus 原状态
     * @param toStatus 目标状态
     * @return 影响行数
     */
    int updateStatusByPlanNo(@Param("planNo") String planNo,
            @Param("fromStatus") Integer fromStatus, @Param("toStatus") Integer toStatus);
}
