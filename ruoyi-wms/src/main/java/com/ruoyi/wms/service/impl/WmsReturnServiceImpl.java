package com.ruoyi.wms.service.impl;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.wms.domain.WmsItem;
import com.ruoyi.wms.domain.WmsPutawayTask;
import com.ruoyi.wms.domain.WmsReturnIn;
import com.ruoyi.wms.domain.WmsWarehouse;
import com.ruoyi.wms.domain.dto.WmsReturnCreateRequest;
import com.ruoyi.wms.domain.dto.WmsReturnInspectRequest;
import com.ruoyi.wms.domain.dto.WmsReturnInspectResult;
import com.ruoyi.wms.domain.dto.WmsReturnItemRequest;
import com.ruoyi.wms.mapper.WmsItemMapper;
import com.ruoyi.wms.mapper.WmsPutawayTaskMapper;
import com.ruoyi.wms.mapper.WmsReturnInMapper;
import com.ruoyi.wms.mapper.WmsWarehouseMapper;
import com.ruoyi.wms.service.IWmsReturnService;
import com.ruoyi.wms.service.support.WmsNoGenerator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Date;
import java.util.List;

/**
 * 退货入库服务实现
 */
@Service
public class WmsReturnServiceImpl implements IWmsReturnService {
    /** 启用状态 */
    private static final int STATUS_ENABLED = 1;
    /** 退货待验货状态 */
    private static final int RETURN_STATUS_WAITING = 1;
    /** 退货已验货状态 */
    private static final int RETURN_STATUS_INSPECTED = 2;
    /** 退货已完成状态 */
    private static final int RETURN_STATUS_COMPLETED = 3;
    /** 验货等级：可再售 */
    private static final int GRADE_RESELLABLE = 1;
    /** 验货等级：报损 */
    private static final int GRADE_DAMAGED = 2;
    /** 上架任务来源：退货 */
    private static final int PUTAWAY_SOURCE_RETURN = 2;
    /** 上架任务待处理状态 */
    private static final int PUTAWAY_STATUS_WAITING = 1;

    @Autowired
    private WmsReturnInMapper returnInMapper;

    @Autowired
    private WmsPutawayTaskMapper putawayTaskMapper;

    @Autowired
    private WmsWarehouseMapper warehouseMapper;

    @Autowired
    private WmsItemMapper itemMapper;

    @Override
    @Transactional
    public List<String> createReturns(WmsReturnCreateRequest request, String username) {
        WmsWarehouse warehouse = warehouseMapper.selectWarehouseById(request.getWarehouseId());
        if (warehouse == null || !Integer.valueOf(STATUS_ENABLED).equals(warehouse.getStatus())) {
            throw new ServiceException("仓库不存在或已停用");
        }

        Date createTime = new Date();
        List<String> returnNos = new ArrayList<>();
        for (WmsReturnItemRequest item : request.getItems()) {
            WmsItem wmsItem = itemMapper.selectItemById(item.getItemId());
            if (wmsItem == null || !Integer.valueOf(STATUS_ENABLED).equals(wmsItem.getStatus())) {
                throw new ServiceException("SKU不存在或已停用");
            }
            WmsReturnIn returnIn = new WmsReturnIn();
            returnIn.setReturnNo(WmsNoGenerator.next("TH"));
            returnIn.setTrackingNo(request.getTrackingNo());
            returnIn.setWarehouseId(request.getWarehouseId());
            returnIn.setSourceOrder(request.getSourceOrder());
            returnIn.setItemId(item.getItemId());
            returnIn.setBatchNo(item.getBatchNo());
            returnIn.setQty(item.getQty());
            returnIn.setReturnReason(item.getReturnReason());
            returnIn.setStatus(RETURN_STATUS_WAITING);
            returnIn.setCreateBy(username);
            returnIn.setCreateTime(createTime);
            returnInMapper.insertReturnIn(returnIn);
            returnNos.add(returnIn.getReturnNo());
        }
        return returnNos;
    }

    @Override
    public WmsReturnIn getReturn(Long id) {
        return returnInMapper.selectReturnInById(id);
    }

    @Override
    public List<WmsReturnIn> listReturns(WmsReturnIn query) {
        return returnInMapper.selectReturnInList(query);
    }

    @Override
    @Transactional
    public WmsReturnInspectResult inspect(String returnNo, WmsReturnInspectRequest request) {
        WmsReturnIn returnIn = returnInMapper.selectByNoForUpdate(returnNo);
        if (returnIn == null) {
            throw new ServiceException("退货单不存在");
        }
        if (!Integer.valueOf(RETURN_STATUS_WAITING).equals(returnIn.getStatus())) {
            throw new ServiceException("退货单状态不允许验货");
        }

        Integer grade = request.getGrade();
        if (!Integer.valueOf(GRADE_RESELLABLE).equals(grade)
                && !Integer.valueOf(GRADE_DAMAGED).equals(grade)) {
            throw new ServiceException("验货等级只能为可再售或报损");
        }

        WmsReturnInspectResult result = new WmsReturnInspectResult();
        result.setReturnNo(returnNo);
        if (Integer.valueOf(GRADE_RESELLABLE).equals(grade)) {
            // 可再售商品生成待上架任务，待上架完成后库存才增加
            WmsPutawayTask task = new WmsPutawayTask();
            String taskNo = WmsNoGenerator.next("SJ");
            task.setTaskNo(taskNo);
            task.setSourceType(PUTAWAY_SOURCE_RETURN);
            task.setSourceNo(returnNo);
            task.setItemId(returnIn.getItemId());
            task.setBatchNo(returnIn.getBatchNo());
            task.setQty(returnIn.getQty());
            task.setStatus(PUTAWAY_STATUS_WAITING);
            putawayTaskMapper.insertTask(task);
            if (returnInMapper.updateInspectResult(returnNo, grade, request.getRemark(),
                    RETURN_STATUS_INSPECTED) != 1) {
                throw new ServiceException("退货单验货失败");
            }
            result.setTaskNo(taskNo);
            result.setStatus(RETURN_STATUS_INSPECTED);
            return result;
        }

        // 报损直接完成退货单，不产生库存
        if (returnInMapper.updateInspectResult(returnNo, grade, request.getRemark(),
                RETURN_STATUS_COMPLETED) != 1) {
            throw new ServiceException("退货单验货失败");
        }
        result.setStatus(RETURN_STATUS_COMPLETED);
        return result;
    }
}
