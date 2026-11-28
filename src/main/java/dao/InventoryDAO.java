package dao;

import database.DatabaseManager;
import model.Part;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Provides all SQLite persistence operations for the Parts / Inventory catalogue.
 */
public class InventoryDAO {

    public void addPart(Part part) {
        String sql = "INSERT INTO inventory (part_name, stock_quantity, price) VALUES (?, ?, ?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setString(1, part.getPartName());
            pstmt.setInt   (2, part.getStockQuantity());
            pstmt.setDouble(3, part.getPrice());
            pstmt.executeUpdate();
            ResultSet rs = pstmt.getGeneratedKeys();
            if (rs.next()) {
                part.setPartId(rs.getInt(1));
            }
        } catch (SQLException e) {
            System.out.println("  [!] Error saving part to database: " + e.getMessage());
        }
    }

    public void updatePart(Part part) {
        String sql = "UPDATE inventory SET stock_quantity = ?, price = ? WHERE part_id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt   (1, part.getStockQuantity());
            pstmt.setDouble(2, part.getPrice());
            pstmt.setInt   (3, part.getPartId());
            pstmt.executeUpdate();
        } catch (SQLException e) {
            System.out.println("  [!] Error updating part in database: " + e.getMessage());
        }
    }

    public List<Part> getAllParts() {
        List<Part> parts = new ArrayList<>();
        String sql = "SELECT * FROM inventory ORDER BY part_id";
        try (Connection conn = DatabaseManager.getConnection();
             Statement stmt  = conn.createStatement();
             ResultSet rs    = stmt.executeQuery(sql)) {
            while (rs.next()) {
                parts.add(new Part(
                        rs.getInt   ("part_id"),
                        rs.getString("part_name"),
                        rs.getInt   ("stock_quantity"),
                        rs.getDouble("price")
                ));
            }
        } catch (SQLException e) {
            System.out.println("  [!] Error fetching inventory from database: " + e.getMessage());
        }
        return parts;
    }

    public Part getPartById(int id) {
        String sql = "SELECT * FROM inventory WHERE part_id = ?";
        try (Connection conn  = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                return new Part(
                        rs.getInt   ("part_id"),
                        rs.getString("part_name"),
                        rs.getInt   ("stock_quantity"),
                        rs.getDouble("price")
                );
            }
        } catch (SQLException e) {
            System.out.println("  [!] Error fetching part by ID: " + e.getMessage());
        }
        return null;
    }
}
