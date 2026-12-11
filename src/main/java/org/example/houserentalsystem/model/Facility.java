package org.example.houserentalsystem.model;
public enum Facility {
    FRIDGE("冰箱"),
    WASHER("洗衣机"),
    WATER_HEATER("热水器"),
    AIR_CONDITIONER("空调"),
    TELEVISION("电视"),
    SOFA("沙发"),
    BED("床"),
    WARDROBE("衣柜"),
    GAS_STOVE("燃气灶"),
    BROADBAND("宽带"),
    ELEVATOR("电梯"),
    PARKING("停车位");
    private final String label;
    Facility(String label) { this.label = label; }
    public String getLabel() { return label; }
    @Override
    public String toString() { return label; }
}
