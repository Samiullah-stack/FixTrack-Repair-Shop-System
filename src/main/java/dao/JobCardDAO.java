package dao;

import business.JobCard;
import database.DatabaseManager;
import model.Customer;
import model.Part;
import model.Technician;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Provides all SQLite persistence operations for the job_cards and job_parts tables.
 * Re-hydrates JobCard objects including their linked Customer, Technician, and Parts.
 */
public class JobCardDAO {

    private final CustomerDAO   customerDAO;
    private final TechnicianDAO technicianDAO;
    private final InventoryDAO  inventoryDAO;

    public JobCardDAO(CustomerDAO customerDAO, TechnicianDAO technicianDAO, InventoryDAO inventoryDAO) {
        this.customerDAO   = customerDAO;
        this.technicianDAO = technicianDAO;
        this.inventoryDAO  = inventoryDAO;
    }

    public void addJobCard(JobCard jc) {
        String sql = "INSERT INTO job_cards " +
                     "(customer_id, tech_id, device_details, serial_no, complaint, " +
                     " diagnosis, status, labor_charge, date_created) " +
                     "VALUES (?, ?, ?, ?, ?, ?, ?, ?, ?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setInt   (1, jc.getCustomer().getCustomerId());
            if (jc.getAssignedTech() != null) pstmt.setInt(2, jc.getAssignedTech().getTechId());
            else pstmt.setNull(2, Types.INTEGER);
            pstmt.setString(3, jc.getDeviceDetails());
            pstmt.setString(4, jc.getSerialNo());
            pstmt.setString(5, jc.getComplaint());
            pstmt.setString(6, jc.getDiagnosis());
            pstmt.setString(7, jc.getStatus().name());
            pstmt.setDouble(8, jc.getLaborCharge());
            pstmt.setString(9, jc.getDateCreated());
            pstmt.executeUpdate();
            ResultSet rs = pstmt.getGeneratedKeys();
            if (rs.next()) {
                jc.setJobId(rs.getInt(1));
            }
        } catch (SQLException e) {
            System.out.println("  [!] Error saving job card to database: " + e.getMessage());
        }
    }

    public void updateJobCard(JobCard jc) {
        String sql = "UPDATE job_cards SET status = ?, diagnosis = ?, labor_charge = ?, tech_id = ? WHERE job_id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, jc.getStatus().name());
            pstmt.setString(2, jc.getDiagnosis());
            pstmt.setDouble(3, jc.getLaborCharge());
            if (jc.getAssignedTech() != null) pstmt.setInt(4, jc.getAssignedTech().getTechId());
            else pstmt.setNull(4, Types.INTEGER);
            pstmt.setInt   (5, jc.getJobId());
            pstmt.executeUpdate();
        } catch (SQLException e) {
            System.out.println("  [!] Error updating job card in database: " + e.getMessage());
        }
    }

    public void saveJobParts(JobCard jc) {
        String deleteSql = "DELETE FROM job_parts WHERE job_id = ?";
        String insertSql = "INSERT INTO job_parts (job_id, part_id, quantity) VALUES (?, ?, ?)";
        try (Connection conn = DatabaseManager.getConnection()) {
            conn.setAutoCommit(false);
            try {
                try (PreparedStatement del = conn.prepareStatement(deleteSql)) {
                    del.setInt(1, jc.getJobId());
                    del.executeUpdate();
                }
                try (PreparedStatement ins = conn.prepareStatement(insertSql)) {
                    for (JobCard.PartLineItem item : jc.getPartsUsed()) {
                        ins.setInt(1, jc.getJobId());
                        ins.setInt(2, item.getPart().getPartId());
                        ins.setInt(3, item.getQuantity());
                        ins.addBatch();
                    }
                    ins.executeBatch();
                }
                conn.commit();
            } catch (SQLException e) {
                conn.rollback();
                throw e;
            }
        } catch (SQLException e) {
            System.out.println("  [!] Error saving job parts to database: " + e.getMessage());
        }
    }

    public List<JobCard> getAllJobCards() {
        List<JobCard> jobs = new ArrayList<>();
        String sql = "SELECT * FROM job_cards ORDER BY job_id";
        try (Connection conn = DatabaseManager.getConnection();
             Statement stmt  = conn.createStatement();
             ResultSet rs    = stmt.executeQuery(sql)) {
            while (rs.next()) {
                JobCard jc = buildJobCard(rs);
                if (jc != null) jobs.add(jc);
            }
        } catch (SQLException e) {
            System.out.println("  [!] Error fetching job cards from database: " + e.getMessage());
        }
        return jobs;
    }

    public JobCard getJobCardById(int id) {
        String sql = "SELECT * FROM job_cards WHERE job_id = ?";
        try (Connection conn  = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, id);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) {
                return buildJobCard(rs);
            }
        } catch (SQLException e) {
            System.out.println("  [!] Error fetching job card by ID: " + e.getMessage());
        }
        return null;
    }

    private JobCard buildJobCard(ResultSet rs) throws SQLException {
        int    jobId       = rs.getInt   ("job_id");
        int    customerId  = rs.getInt   ("customer_id");
        int    techIdRaw   = rs.getInt   ("tech_id");
        boolean hasTech    = !rs.wasNull();
        String device      = rs.getString("device_details");
        String serial      = rs.getString("serial_no");
        String complaint   = rs.getString("complaint");
        String diagnosis   = rs.getString("diagnosis");
        String statusStr   = rs.getString("status");
        double laborCharge = rs.getDouble("labor_charge");

        Customer customer = customerDAO.getCustomerById(customerId);
        if (customer == null) {
            System.out.println("  [!] Data integrity warning: no customer found for job #" + jobId);
            return null;
        }

        JobCard jc = new JobCard(jobId, customer, device, serial, complaint);

        jc.setStatus     (JobCard.RepairStatus.valueOf(statusStr));
        jc.setDiagnosis  (diagnosis);
        jc.setLaborCharge(laborCharge);

        if (hasTech) {
            Technician tech = technicianDAO.getTechnicianById(techIdRaw);
            if (tech != null) jc.setAssignedTech(tech);
        }

        loadPartsForJob(jc, jobId);

        return jc;
    }

    private void loadPartsForJob(JobCard jc, int jobId) {
        String sql = "SELECT jp.quantity, i.part_id, i.part_name, i.stock_quantity, i.price " +
                     "FROM job_parts jp " +
                     "JOIN inventory i ON jp.part_id = i.part_id " +
                     "WHERE jp.job_id = ?";
        try (Connection conn  = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, jobId);
            ResultSet rs = pstmt.executeQuery();
            while (rs.next()) {
                Part part = new Part(
                        rs.getInt   ("part_id"),
                        rs.getString("part_name"),
                        rs.getInt   ("stock_quantity"),
                        rs.getDouble("price")
                );
                jc.addPartLineItem(new JobCard.PartLineItem(part, rs.getInt("quantity")));
            }
        } catch (SQLException e) {
            System.out.println("  [!] Error loading parts for job #" + jobId + ": " + e.getMessage());
        }
    }
}
