package ru.edu.pr06;

import java.util.Objects;

public class StockItem {

    private final String code;
    private final String name;
    private final Category category;
    private int quantity;

    public StockItem(String code, String name, Category category, int quantity) {
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("code must not be null/blank");
        }
        if (name == null || name.isBlank()) {
            throw new IllegalArgumentException("name must not be null/blank");
        }
        if (category == null) {
            throw new IllegalArgumentException("category must not be null");
        }
        if (quantity < 0) {
            throw new IllegalArgumentException("quantity must be >= 0, got " + quantity);
        }
        this.code = code;
        this.name = name;
        this.category = category;
        this.quantity = quantity;
    }

    public String getCode() { return code; }
    public String getName() { return name; }
    public Category getCategory() { return category; }
    public int getQuantity() { return quantity; }

    // TODO 1
    public void increase(int q) {
        if (q <= 0) {
            throw new IllegalArgumentException("increase amount must be > 0, got " + q);
        }
        this.quantity += q;
    }

    // TODO 2 (R2)
    public void decrease(int q) {
        if (q <= 0) {
            throw new IllegalArgumentException("decrease amount must be > 0, got " + q);
        }
        if (this.quantity - q < 0) {
            throw new IllegalArgumentException(
                "insufficient stock: have " + quantity + ", requested " + q);
        }
        this.quantity -= q;
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) return true;
        if (o == null || getClass() != o.getClass()) return false;
        StockItem other = (StockItem) o;
        return code.equals(other.code);
    }

    @Override
    public int hashCode() {
        return Objects.hash(code);
    }

    @Override
    public String toString() {
        return "StockItem{" +
                "code='" + code + '\'' +
                ", name='" + name + '\'' +
                ", category=" + category +
                ", quantity=" + quantity +
                '}';
    }
}