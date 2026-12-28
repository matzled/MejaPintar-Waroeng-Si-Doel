package com.mejapintar.model;
import com.mejapintar.exception.MenuOutOfStockException;
public class MenuItem {
    private int id;
    private String name;
    private String category;
    private String description;
    private double price;
    private int stock;
    private String badge;
    private String imageUrl;
    public MenuItem() {}
    public void decreaseStock(int quantity) throws MenuOutOfStockException {
        if (quantity <= 0 || this.stock < quantity) {
            throw new MenuOutOfStockException("Stok menu \"" + name + "\" tidak mencukupi (sisa: " + stock + ").");
        }
        this.stock -= quantity;
    }
    public void increaseStock(int quantity) {
        if (quantity > 0) this.stock += quantity;
    }
    public int getId() { return id; }
    public void setId(int id) { this.id = id; }
    public String getName() { return name; }
    public void setName(String name) { this.name = name; }
    public String getCategory() { return category; }
    public void setCategory(String category) { this.category = category; }
    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }
    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }
    public int getStock() { return stock; }
    public void setStock(int stock) { this.stock = stock; }
    public String getBadge() { return badge; }
    public void setBadge(String badge) { this.badge = badge; }
    public String getImageUrl() { return imageUrl; }
    public void setImageUrl(String imageUrl) { this.imageUrl = imageUrl; }
}
