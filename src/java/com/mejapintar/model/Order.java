package com.mejapintar.model;
import com.mejapintar.model.enums.OrderStatus;
import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;
public class Order {
    private int id;
    private String orderCode;
    private Integer customerId;
    private int tableNumber;
    private OrderStatus status;
    private double totalAmount;
    private String note;
    private LocalDateTime createdAt;
    private LocalDateTime paymentDeadline;
    private List<OrderItem> items = new ArrayList<>();
    public Order() {
        this.status = OrderStatus.UNPAID;
        this.createdAt = LocalDateTime.now();
        this.paymentDeadline = this.createdAt.plusMinutes(30);
    }
    public void addItem(OrderItem item) {
        this.items.add(item);
        calculateTotal();
    }
    public double calculateTotal() {
        double sum = 0;
        for (OrderItem item : items) sum += item.getSubtotal();
        this.totalAmount = sum;
        return this.totalAmount;
    }
    public void cancel() { this.status = OrderStatus.CANCELLED; }
    public boolean isExpired() {
        return this.status == OrderStatus.UNPAID
                && this.paymentDeadline != null
                && LocalDateTime.now().isAfter(this.paymentDeadline);
    }
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getOrderCode() { return orderCode; }
    public void setOrderCode(String orderCode) { this.orderCode = orderCode; }
    public Integer getCustomerId() { return customerId; }
    public void setCustomerId(Integer customerId) { this.customerId = customerId; }
    public int getTableNumber() { return tableNumber; }
    public void setTableNumber(int tableNumber) { this.tableNumber = tableNumber; }
    public OrderStatus getStatus() { return status; }
    public void setStatus(OrderStatus status) { this.status = status; }
    public double getTotalAmount() { return totalAmount; }
    public void setTotalAmount(double totalAmount) { this.totalAmount = totalAmount; }
    public String getNote() { return note; }
    public void setNote(String note) { this.note = note; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
    public LocalDateTime getPaymentDeadline() { return paymentDeadline; }
    public void setPaymentDeadline(LocalDateTime paymentDeadline) { this.paymentDeadline = paymentDeadline; }
    public List<OrderItem> getItems() { return items; }
    public void setItems(List<OrderItem> items) { this.items = items; }
}
