package com.ruoyi.wms.service.impl;

import com.ruoyi.common.exception.ServiceException;
import com.ruoyi.wms.domain.WmsSupplier;
import com.ruoyi.wms.mapper.WmsSupplierMapper;
import com.ruoyi.wms.service.IWmsSupplierService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import java.util.List;

/**
 * 供应商服务实现
 */
@Service
public class WmsSupplierServiceImpl implements IWmsSupplierService {
    @Autowired
    private WmsSupplierMapper supplierMapper;

    @Override
    public WmsSupplier selectSupplierById(Long id) {
        return supplierMapper.selectSupplierById(id);
    }

    @Override
    public List<WmsSupplier> selectSupplierList(WmsSupplier supplier) {
        return supplierMapper.selectSupplierList(supplier);
    }

    @Override
    public int insertSupplier(WmsSupplier supplier) {
        checkSupplierCodeUnique(supplier.getSupplierCode(), null);
        return supplierMapper.insertSupplier(supplier);
    }

    @Override
    public int updateSupplier(WmsSupplier supplier) {
        checkSupplierCodeUnique(supplier.getSupplierCode(), supplier.getId());
        return supplierMapper.updateSupplier(supplier);
    }

    @Override
    public int deleteSupplierById(Long id) {
        return supplierMapper.deleteSupplierById(id);
    }

    @Override
    public int deleteSupplierByIds(Long[] ids) {
        return supplierMapper.deleteSupplierByIds(ids);
    }

    private void checkSupplierCodeUnique(String supplierCode, Long excludeId) {
        if (supplierMapper.countSupplierCode(supplierCode, excludeId) > 0) {
            throw new ServiceException("供应商编码已存在，请重新输入");
        }
    }
}
