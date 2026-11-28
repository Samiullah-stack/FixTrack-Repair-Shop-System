package dao;

import database.DatabaseManager;
import model.Technician;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Provides all SQLite persistence operations for the technicians table.
 * The activeJobsCount field is derived live from job_cards via LEFT JOIN.
 */
public class TechnicianDAO {

    private static final String SELECT_WITH_COUNT =
            "SELECT t.tech_id, t.name, t.specialty, " +
            "COUNT(CASE WHEN j.status NOT IN ('COMPLETED','CANCELLED') THEN 1 END) AS active_count " +
            "FROM technicians t " +
            "LEFT JOIN job_cards j ON t.tech_id = j.tech_id ";

    public void addTechnician(Technician technician) {
        String sql = "INSERT INTO technicians (name, specialty) VALUES (?, ?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setString(1, technician.getName());
            pstmt.setString(2, technician.getSpecialty());
            pstmt.executeUpdate();
            ResultSet rs = pstmt.getGeneratedKeys();
            if (rs.next()) {
                technician.setTechId(rs.getInt(1));
            }
        } catch (SQLException e) {
            System.out.println("  [!] Error saving technician to database: " + e.getMessage());
        }
    }

    public List<Technician> getAllTechnicians() {
        List<Technician> list = new ArrayList<>();
        String sql = SELECT_WITH_COUNT + "GROUP BY t.tech_id ORDER BY t.tech_id";
        try (Connection conn = DatabaseManager.getConnection();
             Statement stmt  = conn.createStatement();
             ResultSet rs    = stmt.executeQuery(sql)) {
            while (rs.next()) {
                list.add(buildTechnician(rs));
            }
        } catch (SQLException e) {
            System.out.println("  [!] Error fetching technicians from database: " + e.getMessage());
        }
        return list;
    }

    public Technician getTechnicianById(int id) {
        String sql = SELECT_WITH_COUNT + "WHERE t.tech_id = ? GROUP BY t.tech_id";
        try (Connection conn  = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                return buildTechnician(rs);
            }
        } catch (SQLException e) {
            System.out.println("  [!] Error fetching technician by ID: " + e.getMessage());
        }
        return null;
    }

    private Technician buildTechnician(ResultSet rs) throws SQLException {
        Technician t = new Technician(
                rs.getInt   ("tech_id"),
                rs.getString("name"),
                rs.getString("specialty")
        );
        t.setActiveJobsCount(rs.getInt("active_count"));
        return t;
    }
}
