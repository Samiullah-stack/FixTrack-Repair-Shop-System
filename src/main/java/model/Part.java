package model;

/**
 * Represents a spare part or consumable item stored in the shop's inventory.
 * Tracks stock quantity and price, and provides utility methods for stock management.
 */
public class Part {

    private static final int LOW_STOCK_THRESHOLD = 5;

    private int    partId;
    private String partName;
    private int    stockQuantity;
    private double price;

    public Part(int partId, String partName, int stockQuantity, double price) {
        this.partId        = partId;
        this.partName      = partName;
        this.stockQuantity = stockQuantity;
        this.price         = price;
    }

    public boolean updateStock(int quantityDelta) {
        if (stockQuantity + quantityDelta < 0) {
            System.out.println("[ERROR] Insufficient stock for: " + partName +
                    " (Available: " + stockQuantity + ", Requested: " + Math.abs(quantityDelta) + ")");
            return false;
        }
        stockQuantity += quantityDelta;
        System.out.println("[INFO] Stock updated for '" + partName + "'. New quantity: " + stockQuantity);
        if (checkLowStock()) {
            System.out.println("[ALERT] Low stock warning: '" + partName +
                    "' has only " + stockQuantity + " unit(s) remaining!");
        }
        return true;
    }

    public boolean checkLowStock() {
        return stockQuantity <= LOW_STOCK_THRESHOLD;
    }

    public String toDisplayString() {
        String alert = checkLowStock() ? " [!LOW STOCK]" : "";
        return String.format("| ID: %-4d | Part: %-25s | Stock: %-5d | Price: $%-8.2f |%s",
                partId, partName, stockQuantity, price, alert);
    }

    public int getPartId() { return partId; }
    public void setPartId(int partId) { this.partId = partId; }

    public String getPartName() { return partName; }
    public void setPartName(String partName) { this.partName = partName; }

    public int getStockQuantity() { return stockQuantity; }
    public void setStockQuantity(int stockQuantity) { this.stockQuantity = stockQuantity; }

    public double getPrice() { return price; }
    public void setPrice(double price) { this.price = price; }

    @Override
    public String toString() {
        return "Part{id=" + partId + ", name='" + partName + "', stock=" + stockQuantity +
                ", price=" + price + "}";
    }
}
