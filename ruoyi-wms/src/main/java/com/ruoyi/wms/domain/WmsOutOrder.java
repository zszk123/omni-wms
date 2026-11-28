package com.ruoyi.wms.domain;

import com.fasterxml.jackson.annotation.JsonFormat;
import com.ruoyi.common.core.domain.BaseEntity;

import java.util.Date;
import java.util.List;

/**
 * 出库单对象 wms_out_order
 */
public class WmsOutOrder extends BaseEntity {
    private static final long serialVersionUID = 1L;

    /** 主键ID */
    private Long id;
    /** 出库单号 */
    private String orderNo;
    /** 平台订单号 */
    private String extOrderNo;
    /** 仓库ID */
    private Long warehouseId;
    /** 收件人 */
    private String receiverName;
    /** 收件电话 */
    private String receiverPhone;
    /** 收件地址 */
    private String receiverAddress;
    /** 优先级，数字大的优先 */
    private Integer priority;
    /** 预计发货日期 */
    @JsonFormat(pattern = "yyyy-MM-dd")
    private Date expectShipDate;
    /** 状态：1待分配、2已分配、3拣货中、4待复核、5已复核、6已发货、7已取消 */
    private Integer status;
    /** 缺货标记：0正常、1缺货 */
    private Integer shortageFlag;
    /** 出库明细 */
    private List<WmsOutOrderDetail> details;
    /** 拣货任务 */
    private List<WmsPickTask> pickTasks;

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getOrderNo() { return orderNo; }
    public void setOrderNo(String orderNo) { this.orderNo = orderNo; }

    public String getExtOrderNo() { return extOrderNo; }
    public void setExtOrderNo(String extOrderNo) { this.extOrderNo = extOrderNo; }

    public Long getWarehouseId() { return warehouseId; }
    public void setWarehouseId(Long warehouseId) { this.warehouseId = warehouseId; }

    public String getReceiverName() { return receiverName; }
    public void setReceiverName(String receiverName) { this.receiverName = receiverName; }

    public String getReceiverPhone() { return receiverPhone; }
    public void setReceiverPhone(String receiverPhone) { this.receiverPhone = receiverPhone; }

    public String getReceiverAddress() { return receiverAddress; }
    public void setReceiverAddress(String receiverAddress) { this.receiverAddress = receiverAddress; }

    public Integer getPriority() { return priority; }
    public void setPriority(Integer priority) { this.priority = priority; }

    public Date getExpectShipDate() { return expectShipDate; }
    public void setExpectShipDate(Date expectShipDate) { this.expectShipDate = expectShipDate; }

    public Integer getStatus() { return status; }
    public void setStatus(Integer status) { this.status = status; }

    public Integer getShortageFlag() { return shortageFlag; }
    public void setShortageFlag(Integer shortageFlag) { this.shortageFlag = shortageFlag; }

    public List<WmsOutOrderDetail> getDetails() { return details; }
    public void setDetails(List<WmsOutOrderDetail> details) { this.details = details; }

    public List<WmsPickTask> getPickTasks() { return pickTasks; }
    public void setPickTasks(List<WmsPickTask> pickTasks) { this.pickTasks = pickTasks; }
}
