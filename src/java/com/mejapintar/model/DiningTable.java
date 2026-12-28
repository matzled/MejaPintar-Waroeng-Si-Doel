package com.mejapintar.model;
import com.mejapintar.model.enums.TableStatus;
public class DiningTable {
    private int tableNumber;
    private int capacity;
    private TableStatus status;
    public DiningTable() { this.status = TableStatus.AVAILABLE; }
    public DiningTable(int tableNumber, int capacity, TableStatus status) {
        this.tableNumber = tableNumber;
        this.capacity = capacity;
        this.status = status;
    }
    public void occupy() { this.status = TableStatus.RESERVED; }
    public void release() { this.status = TableStatus.AVAILABLE; }
    public int getTableNumber() { return tableNumber; }
    public void setTableNumber(int tableNumber) { this.tableNumber = tableNumber; }
    public int getCapacity() { return capacity; }
    public void setCapacity(int capacity) { this.capacity = capacity; }
    public TableStatus getStatus() { return status; }
    public void setStatus(TableStatus status) { this.status = status; }
}
