package com.mejapintar.model;
public class OrderItem {
    private int id;
    private int menuItemId;
    private String menuName;
    private int quantity;
    private double unitPrice;
    private String note;
    public OrderItem() {}
    public OrderItem(int menuItemId, String menuName, int quantity, double unitPrice, String note) {
        this.menuItemId = menuItemId;
        this.menuName = menuName;
        this.quantity = quantity;
        this.unitPrice = unitPrice;
        this.note = note;
    }
    public double getSubtotal() { return this.quantity * this.unitPrice; }
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getMenuItemId() { return menuItemId; }
    public void setMenuItemId(int menuItemId) { this.menuItemId = menuItemId; }
    public String getMenuName() { return menuName; }
    public void setMenuName(String menuName) { this.menuName = menuName; }
    public int getQuantity() { return quantity; }
    public void setQuantity(int quantity) { this.quantity = quantity; }
    public double getUnitPrice() { return unitPrice; }
    public void setUnitPrice(double unitPrice) { this.unitPrice = unitPrice; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
}
