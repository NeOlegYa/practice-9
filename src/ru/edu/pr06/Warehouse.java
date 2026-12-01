package ru.edu.pr06;

import java.util.*;

public class Warehouse {

    public static final int LOW_STOCK_THRESHOLD = 3;

    private final Map<String, StockItem> items = new HashMap<>();
    private final List<StockMovement> movements = new ArrayList<>();

    // TODO 3 (R1, R8)
    public void addItem(StockItem item) {
        Objects.requireNonNull(item, "item must not be null");
        if (items.containsKey(item.getCode())) {
            throw new IllegalArgumentException("duplicate code: " + item.getCode());
        }
        items.put(item.getCode(), item);
    }

    // TODO 4 (R9, R3)
    public void receive(String code, int q) {
        StockItem item = requireItem(code);
        item.increase(q);
        movements.add(new StockMovement(code, MovementType.RECEIVE, q));
    }

    // TODO 5 (R9, R2, R3) + вариант 1, часть А
    public void issue(String code, int q) {
        StockItem item = requireItem(code);
        if (q <= 0) {
            throw new IllegalArgumentException("issue amount must be > 0, got " + q);
        }
        if (item.getQuantity() - q < LOW_STOCK_THRESHOLD) {
            throw new IllegalArgumentException(
                "issue would drop below reserve: have " + item.getQuantity()
                + ", requested " + q + ", reserve " + LOW_STOCK_THRESHOLD);
        }
        item.decrease(q);
        movements.add(new StockMovement(code, MovementType.ISSUE, q));
    }

    // TODO 6 (R4, R5)
    public List<StockItem> findByCategory(Category c) {
        Objects.requireNonNull(c, "category must not be null");
        List<StockItem> result = new ArrayList<>();
        for (StockItem item : items.values()) {
            if (item.getCategory() == c) {
                result.add(item);
            }
        }
        return result;
    }

    // TODO 7
    public Map<Category, Integer> totalsByCategory() {
        Map<Category, Integer> totals = new HashMap<>();
        for (StockItem item : items.values()) {
            totals.merge(item.getCategory(), item.getQuantity(), Integer::sum);
        }
        return totals;
    }

    // Вариант 1, часть Б
    public List<StockItem> addLowStockItems(int threshold) {
        if (threshold <= 0) {
            throw new IllegalArgumentException("threshold must be > 0, got " + threshold);
        }
        List<StockItem> low = new ArrayList<>();
        for (StockItem item : items.values()) {
            if (item.getQuantity() < threshold) {
                low.add(item);
            }
        }
        return low;
    }

    // R9
    private StockItem requireItem(String code) {
        if (code == null || code.isBlank()) {
            throw new IllegalArgumentException("code must not be null/blank");
        }
        StockItem item = items.get(code);
        if (item == null) {
            throw new IllegalArgumentException("unknown code: " + code);
        }
        return item;
    }

    // R6
    public List<StockMovement> getMovements() {
        return new ArrayList<>(movements);
    }

    public int size() {
        return items.size();
    }
}