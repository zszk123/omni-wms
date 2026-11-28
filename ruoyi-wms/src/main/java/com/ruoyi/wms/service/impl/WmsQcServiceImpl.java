package com.ruoyi.wms.service.impl;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.wms.domain.WmsPutawayTask;
import com.ruoyi.wms.domain.WmsQcRecord;
import com.ruoyi.wms.domain.WmsReceive;
import com.ruoyi.wms.domain.WmsReceiveDetail;
import com.ruoyi.wms.domain.dto.WmsQcItemRequest;
import com.ruoyi.wms.domain.dto.WmsQcResult;
import com.ruoyi.wms.domain.dto.WmsQcSubmitRequest;
import com.ruoyi.wms.mapper.WmsPutawayTaskMapper;
import com.ruoyi.wms.mapper.WmsQcRecordMapper;
import com.ruoyi.wms.mapper.WmsReceiveDetailMapper;
import com.ruoyi.wms.mapper.WmsReceiveMapper;
import com.ruoyi.wms.service.IWmsQcService;
import com.ruoyi.wms.service.support.WmsNoGenerator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 质检服务实现
 */
@Service
public class WmsQcServiceImpl implements IWmsQcService {
    /** 收货待质检状态 */
    private static final int RECEIVE_STATUS_WAITING_QC = 1;
    /** 收货已质检状态 */
    private static final int RECEIVE_STATUS_QC_COMPLETED = 2;
    /** 收货已完成状态 */
    private static final int RECEIVE_STATUS_COMPLETED = 3;
    /** 采购收货来源 */
    private static final int SOURCE_TYPE_RECEIVE = 1;
    /** 上架待处理状态 */
    private static final int PUTAWAY_STATUS_WAITING = 1;
    /** 不合格退货 */
    private static final int HANDLE_TYPE_RETURN = 1;
    /** 不合格报废 */
    private static final int HANDLE_TYPE_SCRAP = 3;

    @Autowired
    private WmsReceiveMapper receiveMapper;

    @Autowired
    private WmsReceiveDetailMapper receiveDetailMapper;

    @Autowired
    private WmsQcRecordMapper qcRecordMapper;

    @Autowired
    private WmsPutawayTaskMapper putawayTaskMapper;

    @Override
    @Transactional
    public WmsQcResult submitQc(WmsQcSubmitRequest request, String username) {
        WmsReceive receive = receiveMapper.selectByNoForUpdate(request.getReceiveNo());
        if (receive == null) {
            throw new ServiceException("收货单不存在");
        }
        if (!Integer.valueOf(RECEIVE_STATUS_WAITING_QC).equals(receive.getStatus())) {
            throw new ServiceException("收货单状态不允许质检");
        }

        List<WmsReceiveDetail> receiveDetails = receiveDetailMapper.selectByReceiveNo(request.getReceiveNo());
        Set<Long> requestDetailIds = new HashSet<>();
        for (WmsQcItemRequest item : request.getRecords()) {
            if (!requestDetailIds.add(item.getReceiveDetailId())) {
                throw new ServiceException("质检明细不能重复");
            }
        }
        if (requestDetailIds.size() != receiveDetails.size()) {
            throw new ServiceException("质检明细必须完整覆盖收货明细");
        }
        Map<Long, WmsReceiveDetail> receiveDetailMap = receiveDetails.stream()
                .collect(Collectors.toMap(WmsReceiveDetail::getId, Function.identity()));
        if (!receiveDetailMap.keySet().containsAll(requestDetailIds)) {
            throw new ServiceException("质检明细不属于收货单");
        }

        for (WmsQcItemRequest item : request.getRecords()) {
            WmsReceiveDetail receiveDetail = receiveDetailMap.get(item.getReceiveDetailId());
            if (item.getQualifiedQty() + item.getUnqualifiedQty() != receiveDetail.getReceivedQty()) {
                throw new ServiceException("质检数量之和必须等于实收数量");
            }
            if (item.getUnqualifiedQty() > 0
                    && !Integer.valueOf(HANDLE_TYPE_RETURN).equals(item.getHandleType())
                    && !Integer.valueOf(HANDLE_TYPE_SCRAP).equals(item.getHandleType())) {
                throw new ServiceException("不合格处理方式只能为退货或报废");
            }
        }

        WmsQcResult result = new WmsQcResult();
        Date qcTime = new Date();
        for (WmsQcItemRequest item : request.getRecords()) {
            WmsReceiveDetail receiveDetail = receiveDetailMap.get(item.getReceiveDetailId());
            WmsQcRecord qcRecord = new WmsQcRecord();
            String qcNo = WmsNoGenerator.next("QC");
            qcRecord.setQcNo(qcNo);
            qcRecord.setReceiveNo(request.getReceiveNo());
            qcRecord.setItemId(receiveDetail.getItemId());
            qcRecord.setBatchNo(receiveDetail.getBatchNo());
            qcRecord.setQcQty(receiveDetail.getReceivedQty());
            qcRecord.setQualifiedQty(item.getQualifiedQty());
            qcRecord.setUnqualifiedQty(item.getUnqualifiedQty());
            qcRecord.setHandleType(item.getUnqualifiedQty() > 0 ? item.getHandleType() : null);
            qcRecord.setQcUser(username);
            qcRecord.setQcTime(qcTime);
            qcRecordMapper.insertQcRecord(qcRecord);
            result.getQcNos().add(qcNo);

            if (item.getQualifiedQty() > 0) {
                WmsPutawayTask task = new WmsPutawayTask();
                String taskNo = WmsNoGenerator.next("SJ");
                task.setTaskNo(taskNo);
                task.setSourceType(SOURCE_TYPE_RECEIVE);
                task.setSourceNo(request.getReceiveNo());
                task.setItemId(receiveDetail.getItemId());
                task.setBatchNo(receiveDetail.getBatchNo());
                task.setQty(item.getQualifiedQty());
                task.setStatus(PUTAWAY_STATUS_WAITING);
                putawayTaskMapper.insertTask(task);
                result.getTaskNos().add(taskNo);
            }
        }

        int receiveStatus = result.getTaskNos().isEmpty()
                ? RECEIVE_STATUS_COMPLETED : RECEIVE_STATUS_QC_COMPLETED;
        if (receiveMapper.updateReceiveStatus(request.getReceiveNo(), receiveStatus) != 1) {
            throw new ServiceException("收货单状态更新失败");
        }
        return result;
    }

    @Override
    public WmsQcRecord getQc(Long id) {
        return qcRecordMapper.selectQcRecordById(id);
    }

    @Override
    public List<WmsQcRecord> listQc(WmsQcRecord query) {
        return qcRecordMapper.selectQcRecordList(query);
    }
}
