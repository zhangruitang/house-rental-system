package org.example.houserentalsystem.model;

import java.math.BigDecimal;

/** 房产。按最新要求取消挂牌/下架，故不再有 listed 字段；房源录入后即可被租客查询。 */
public class Property {

    private String unitNo;
    private int ownerId;
    private int agentId;
    private String layoutName;
    private BigDecimal areaM2;
    private PropertyKind kind;
    private BigDecimal askRent;
    private String location;

    public String getUnitNo() {
        return unitNo;
    }

    public void setUnitNo(String unitNo) {
        this.unitNo = unitNo;
    }

    public int getOwnerId() {
        return ownerId;
    }

    public void setOwnerId(int ownerId) {
        this.ownerId = ownerId;
    }

    public int getAgentId() {
        return agentId;
    }

    public void setAgentId(int agentId) {
        this.agentId = agentId;
    }

    public String getLayoutName() {
        return layoutName;
    }

    public void setLayoutName(String layoutName) {
        this.layoutName = layoutName;
    }

    public BigDecimal getAreaM2() {
        return areaM2;
    }

    public void setAreaM2(BigDecimal areaM2) {
        this.areaM2 = areaM2;
    }

    public PropertyKind getKind() {
        return kind;
    }

    public void setKind(PropertyKind kind) {
        this.kind = kind;
    }

    public BigDecimal getAskRent() {
        return askRent;
    }

    public void setAskRent(BigDecimal askRent) {
        this.askRent = askRent;
    }

    public String getLocation() {
        return location;
    }

    public void setLocation(String location) {
        this.location = location;
    }

    /** 房源名称沿用原型口径：由位置、性质、户型生成，不单独存库。 */
    public String displayName() {
        return location;
    }

    public Property copy() {
        Property copy = new Property();
        copy.unitNo = unitNo;
        copy.ownerId = ownerId;
        copy.agentId = agentId;
        copy.layoutName = layoutName;
        copy.areaM2 = areaM2;
        copy.kind = kind;
        copy.askRent = askRent;
        copy.location = location;
        return copy;
    }

    @Override
    public String toString() {
        return unitNo + " · " + location;
    }
}