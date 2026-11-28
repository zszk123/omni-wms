package com.ruoyi.wms.service;

import com.ruoyi.wms.domain.WmsSupplier;
import java.util.List;

/**
 * 供应商服务层
 */
public interface IWmsSupplierService {
    WmsSupplier selectSupplierById(Long id);
    List<WmsSupplier> selectSupplierList(WmsSupplier supplier);
    int insertSupplier(WmsSupplier supplier);
    int updateSupplier(WmsSupplier supplier);
    int deleteSupplierById(Long id);
    int deleteSupplierByIds(Long[] ids);
}
