package com.ruoyi.wms.service.impl;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.wms.domain.WmsAsn;
import com.ruoyi.wms.domain.WmsAsnDetail;
import com.ruoyi.wms.domain.WmsReceive;
import com.ruoyi.wms.domain.WmsReceiveDetail;
import com.ruoyi.wms.domain.dto.WmsReceiveCreateRequest;
import com.ruoyi.wms.domain.dto.WmsReceiveDetailRequest;
import com.ruoyi.wms.mapper.WmsAsnDetailMapper;
import com.ruoyi.wms.mapper.WmsAsnMapper;
import com.ruoyi.wms.mapper.WmsReceiveDetailMapper;
import com.ruoyi.wms.mapper.WmsReceiveMapper;
import com.ruoyi.wms.service.IWmsReceiveService;
import com.ruoyi.wms.service.support.WmsNoGenerator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.Date;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

/**
 * 收货服务实现
 */
@Service
public class WmsReceiveServiceImpl implements IWmsReceiveService {
    /** 预约待收货状态 */
    private static final int ASN_STATUS_WAITING = 1;
    /** 预约已收货状态 */
    private static final int ASN_STATUS_RECEIVED = 2;
    /** 收货待质检状态 */
    private static final int RECEIVE_STATUS_WAITING_QC = 1;

    @Autowired
    private WmsAsnMapper asnMapper;

    @Autowired
    private WmsAsnDetailMapper asnDetailMapper;

    @Autowired
    private WmsReceiveMapper receiveMapper;

    @Autowired
    private WmsReceiveDetailMapper receiveDetailMapper;

    @Override
    @Transactional
    public String submitReceive(WmsReceiveCreateRequest request, String username) {
        WmsAsn asn = asnMapper.selectByNoForUpdate(request.getAsnNo());
        if (asn == null) {
            throw new ServiceException("预约单不存在");
        }
        if (!Integer.valueOf(ASN_STATUS_WAITING).equals(asn.getStatus())) {
            throw new ServiceException("预约单状态不允许收货");
        }

        List<WmsAsnDetail> asnDetails = asnDetailMapper.selectByAsnNo(request.getAsnNo());
        Set<Long> requestDetailIds = new HashSet<>();
        for (WmsReceiveDetailRequest item : request.getDetails()) {
            if (!requestDetailIds.add(item.getAsnDetailId())) {
                throw new ServiceException("收货明细不能重复");
            }
        }
        if (requestDetailIds.size() != asnDetails.size()) {
            throw new ServiceException("收货明细必须完整覆盖预约明细");
        }
        Map<Long, WmsAsnDetail> asnDetailMap = asnDetails.stream()
                .collect(Collectors.toMap(WmsAsnDetail::getId, Function.identity()));
        if (!asnDetailMap.keySet().containsAll(requestDetailIds)) {
            throw new ServiceException("收货明细不属于预约单");
        }

        String receiveNo = WmsNoGenerator.next("SH");
        int totalQty = 0;
        List<WmsReceiveDetail> details = new ArrayList<>();
        for (WmsReceiveDetailRequest item : request.getDetails()) {
            WmsAsnDetail asnDetail = asnDetailMap.get(item.getAsnDetailId());
            if (!item.getReceivedQty().equals(asnDetail.getExpectQty())
                    && (item.getDiffReason() == null || item.getDiffReason().isBlank())) {
                throw new ServiceException("存在数量差异时必须填写差异原因");
            }
            WmsReceiveDetail detail = new WmsReceiveDetail();
            detail.setReceiveNo(receiveNo);
            detail.setItemId(asnDetail.getItemId());
            detail.setBatchNo(asnDetail.getBatchNo());
            detail.setExpectQty(asnDetail.getExpectQty());
            detail.setReceivedQty(item.getReceivedQty());
            detail.setDiffReason(item.getDiffReason());
            details.add(detail);
            totalQty += item.getReceivedQty();
        }

        WmsReceive receive = new WmsReceive();
        receive.setReceiveNo(receiveNo);
        receive.setAsnNo(asn.getAsnNo());
        receive.setSupplierId(asn.getSupplierId());
        receive.setWarehouseId(asn.getWarehouseId());
        receive.setReceiveTime(request.getReceiveTime() == null ? new Date() : request.getReceiveTime());
        receive.setTotalQty(totalQty);
        receive.setStatus(RECEIVE_STATUS_WAITING_QC);
        receive.setCreateBy(username);
        receiveMapper.insertReceive(receive);
        receiveDetailMapper.insertBatch(details);
        if (asnMapper.updateAsnStatus(asn.getAsnNo(), ASN_STATUS_RECEIVED) != 1) {
            throw new ServiceException("预约单状态更新失败");
        }
        return receiveNo;
    }

    @Override
    public WmsReceive getReceive(Long id) {
        WmsReceive receive = receiveMapper.selectReceiveById(id);
        if (receive == null) {
            return null;
        }
        receive.setDetails(receiveDetailMapper.selectByReceiveNo(receive.getReceiveNo()));
        return receive;
    }

    @Override
    public List<WmsReceive> listReceive(WmsReceive query) {
        return receiveMapper.selectReceiveList(query);
    }

    @Override
    public int updateReceiveStatus(String receiveNo, Integer status) {
        return receiveMapper.updateReceiveStatus(receiveNo, status);
    }
}
