package org.example.houserentalsystem.model;
import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
public class Property {
    private String unitNo;
    private int ownerId;
    private int agentId;
    private String layoutName;
    private BigDecimal areaM2;
    private PropertyKind kind;
    private BigDecimal askRent;
    private String location;
    private String description;
    private Set<Facility> facilities;
    private List<String> tags;
    private boolean occupied;
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public Set<Facility> getFacilities() {
        return facilities == null ? EnumSet.noneOf(Facility.class) : EnumSet.copyOf(facilities);
    }
    public void setFacilities(Set<Facility> facilities) {
        this.facilities = facilities == null || facilities.isEmpty() ? null : EnumSet.copyOf(facilities);
    }
    public List<String> getTags() { return tags == null ? List.of() : new ArrayList<>(tags); }
    public void setTags(List<String> tags) {
        this.tags = tags == null || tags.isEmpty() ? null : new ArrayList<>(tags);
    }
    public boolean isOccupied() { return occupied; }
    public void setOccupied(boolean occupied) { this.occupied = occupied; }
    public String getUnitNo() { return unitNo; }
    public void setUnitNo(String unitNo) { this.unitNo = unitNo; }
    public int getOwnerId() { return ownerId; }
    public void setOwnerId(int ownerId) { this.ownerId = ownerId; }
    public int getAgentId() { return agentId; }
    public void setAgentId(int agentId) { this.agentId = agentId; }
    public String getLayoutName() { return layoutName; }
    public void setLayoutName(String layoutName) { this.layoutName = layoutName; }
    public BigDecimal getAreaM2() { return areaM2; }
    public void setAreaM2(BigDecimal areaM2) { this.areaM2 = areaM2; }
    public PropertyKind getKind() { return kind; }
    public void setKind(PropertyKind kind) { this.kind = kind; }
    public BigDecimal getAskRent() { return askRent; }
    public void setAskRent(BigDecimal askRent) { this.askRent = askRent; }
    public String getLocation() { return location; }
    public void setLocation(String location) { this.location = location; }
    @Override
    public String toString() { return unitNo + " · " + location; }
}
