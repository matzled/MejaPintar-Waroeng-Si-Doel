package com.mejapintar.model;
import com.mejapintar.model.enums.QueueStatus;
import java.time.LocalDateTime;
public class QueueTicket {
    private int id;
    private int queueNumber;
    private Integer customerId;
    private int guestCount;
    private QueueStatus status;
    private Integer tableNumber;
    private LocalDateTime createdAt;
    public QueueTicket() { this.status = QueueStatus.WAITING; }
    public void call() { this.status = QueueStatus.CALLED; }
    public void cancel() { this.status = QueueStatus.CANCELLED; }
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public int getQueueNumber() { return queueNumber; }
    public void setQueueNumber(int queueNumber) { this.queueNumber = queueNumber; }
    public Integer getCustomerId() { return customerId; }
    public void setCustomerId(Integer customerId) { this.customerId = customerId; }
    public int getGuestCount() { return guestCount; }
    public void setGuestCount(int guestCount) { this.guestCount = guestCount; }
    public QueueStatus getStatus() { return status; }
    public void setStatus(QueueStatus status) { this.status = status; }
    public Integer getTableNumber() { return tableNumber; }
    public void setTableNumber(Integer tableNumber) { this.tableNumber = tableNumber; }
    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }
}
