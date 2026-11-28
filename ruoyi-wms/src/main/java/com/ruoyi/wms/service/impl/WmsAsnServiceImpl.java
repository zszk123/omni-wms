package com.ruoyi.wms.service.impl;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.wms.domain.WmsAsn;
import com.ruoyi.wms.domain.WmsAsnDetail;
import com.ruoyi.wms.domain.dto.WmsAsnCreateRequest;
import com.ruoyi.wms.domain.dto.WmsAsnDetailRequest;
import com.ruoyi.wms.mapper.WmsAsnDetailMapper;
import com.ruoyi.wms.mapper.WmsAsnMapper;
import com.ruoyi.wms.mapper.WmsItemMapper;
import com.ruoyi.wms.mapper.WmsSupplierMapper;
import com.ruoyi.wms.mapper.WmsWarehouseMapper;
import com.ruoyi.wms.service.IWmsAsnService;
import com.ruoyi.wms.service.support.WmsNoGenerator;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.util.ArrayList;
import java.util.List;

/**
 * 到货预约服务实现
 */
@Service
public class WmsAsnServiceImpl implements IWmsAsnService {
    /** 待收货状态 */
    private static final int ASN_STATUS_WAITING = 1;

    @Autowired
    private WmsAsnMapper asnMapper;

    @Autowired
    private WmsAsnDetailMapper asnDetailMapper;

    @Autowired
    private WmsWarehouseMapper warehouseMapper;

    @Autowired
    private WmsSupplierMapper supplierMapper;

    @Autowired
    private WmsItemMapper itemMapper;

    @Override
    @Transactional
    public String createAsn(WmsAsnCreateRequest request, String username) {
        if (warehouseMapper.selectWarehouseById(request.getWarehouseId()) == null) {
            throw new ServiceException("仓库不存在");
        }
        if (request.getSupplierId() != null
                && supplierMapper.selectSupplierById(request.getSupplierId()) == null) {
            throw new ServiceException("供应商不存在");
        }
        for (WmsAsnDetailRequest detail : request.getDetails()) {
            if (itemMapper.selectItemById(detail.getItemId()) == null) {
                throw new ServiceException("SKU不存在");
            }
        }

        String asnNo = WmsNoGenerator.next("YY");
        WmsAsn asn = new WmsAsn();
        asn.setAsnNo(asnNo);
        asn.setSupplierId(request.getSupplierId());
        asn.setWarehouseId(request.getWarehouseId());
        asn.setExpectArrive(request.getExpectArrive());
        asn.setStatus(ASN_STATUS_WAITING);
        asn.setCreateBy(username);
        asnMapper.insertAsn(asn);

        List<WmsAsnDetail> details = new ArrayList<>();
        for (WmsAsnDetailRequest item : request.getDetails()) {
            WmsAsnDetail detail = new WmsAsnDetail();
            detail.setAsnNo(asnNo);
            detail.setItemId(item.getItemId());
            detail.setExpectQty(item.getExpectQty());
            detail.setBatchNo(item.getBatchNo());
            details.add(detail);
        }
        asnDetailMapper.insertBatch(details);
        return asnNo;
    }

    @Override
    public WmsAsn getAsn(Long id) {
        WmsAsn asn = asnMapper.selectAsnById(id);
        if (asn == null) {
            return null;
        }
        asn.setDetails(asnDetailMapper.selectByAsnNo(asn.getAsnNo()));
        return asn;
    }

    @Override
    public List<WmsAsn> listAsn(WmsAsn query) {
        return asnMapper.selectAsnList(query);
    }
}
