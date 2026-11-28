package com.ruoyi.wms.domain;

import com.ruoyi.common.core.domain.BaseEntity;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;

/**
 * 供应商对象 wms_supplier
 */
public class WmsSupplier extends BaseEntity {
    private static final long serialVersionUID = 1L;

    private Long id;
    private String supplierCode;
    private String supplierName;
    private String contact;
    private String phone;
    private String address;
    private Integer status;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    @NotBlank(message = "供应商编码不能为空")
    @Size(max = 32, message = "供应商编码不能超过32个字符")
    public String getSupplierCode() { return supplierCode; }
    public void setSupplierCode(String supplierCode) { this.supplierCode = supplierCode; }

    @NotBlank(message = "供应商名称不能为空")
    @Size(max = 128, message = "供应商名称不能超过128个字符")
    public String getSupplierName() { return supplierName; }
    public void setSupplierName(String supplierName) { this.supplierName = supplierName; }

    @Size(max = 32, message = "联系人不能超过32个字符")
    public String getContact() { return contact; }
    public void setContact(String contact) { this.contact = contact; }

    @Size(max = 20, message = "联系电话不能超过20个字符")
    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    @Size(max = 255, message = "地址不能超过255个字符")
    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    @Min(value = 0, message = "状态只能为0或1")
    @Max(value = 1, message = "状态只能为0或1")
    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }
}
