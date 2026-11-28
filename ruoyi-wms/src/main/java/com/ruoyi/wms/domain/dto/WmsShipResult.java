package com.ruoyi.wms.domain.dto;

import java.util.Date;
import java.util.List;

/**
 * 发运创建结果
 */
public class WmsShipResult {
    /** 发运单号列表，一个包裹一个单号 */
    private List<String> shipNos;
    /** 发货时间 */
    private Date shipTime;

    public List<String> getShipNos() { return shipNos; }
    public void setShipNos(List<String> shipNos) { this.shipNos = shipNos; }

    public Date getShipTime() { return shipTime; }
    public void setShipTime(Date shipTime) { this.shipTime = shipTime; }
}
