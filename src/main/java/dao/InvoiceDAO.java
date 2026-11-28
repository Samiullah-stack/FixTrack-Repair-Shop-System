package dao;

import business.Invoice;
import business.JobCard;
import database.DatabaseManager;

import java.sql.*;
import java.util.ArrayList;
import java.util.List;

/**
 * Provides all SQLite persistence operations for the invoices table.
 * Re-hydrates Invoice objects including their linked JobCard via JobCardDAO.
 */
public class InvoiceDAO {

    private final JobCardDAO jobCardDAO;

    public InvoiceDAO(JobCardDAO jobCardDAO) {
        this.jobCardDAO = jobCardDAO;
    }

    public void addInvoice(Invoice invoice) {
        String sql = "INSERT INTO invoices (job_id, discount, grand_total, payment_status) VALUES (?, ?, ?, ?)";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql, Statement.RETURN_GENERATED_KEYS)) {
            pstmt.setInt   (1, invoice.getJobCard().getJobId());
            pstmt.setDouble(2, invoice.getDiscount());
            pstmt.setDouble(3, invoice.getGrandTotal());
            pstmt.setString(4, invoice.getPaymentStatus().name());
            pstmt.executeUpdate();
            ResultSet rs = pstmt.getGeneratedKeys();
            if (rs.next()) {
                invoice.setInvoiceId(rs.getInt(1));
            }
        } catch (SQLException e) {
            System.out.println("  [!] Error saving invoice to database: " + e.getMessage());
        }
    }

    public void updateInvoice(Invoice invoice) {
        String sql = "UPDATE invoices SET payment_status = ?, grand_total = ? WHERE invoice_id = ?";
        try (Connection conn = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setString(1, invoice.getPaymentStatus().name());
            pstmt.setDouble(2, invoice.getGrandTotal());
            pstmt.setInt   (3, invoice.getInvoiceId());
            pstmt.executeUpdate();
        } catch (SQLException e) {
            System.out.println("  [!] Error updating invoice in database: " + e.getMessage());
        }
    }

    public List<Invoice> getAllInvoices() {
        List<Invoice> invoices = new ArrayList<>();
        String sql = "SELECT * FROM invoices ORDER BY invoice_id";
        try (Connection conn = DatabaseManager.getConnection();
             Statement stmt  = conn.createStatement();
             ResultSet rs    = stmt.executeQuery(sql)) {
            while (rs.next()) {
                Invoice inv = buildInvoice(rs);
                if (inv != null) invoices.add(inv);
            }
        } catch (SQLException e) {
            System.out.println("  [!] Error fetching invoices from database: " + e.getMessage());
        }
        return invoices;
    }

    public Invoice getInvoiceById(int id) {
        String sql = "SELECT * FROM invoices WHERE invoice_id = ?";
        return queryInvoice(sql, id);
    }

    public Invoice getInvoiceByJobId(int jobId) {
        String sql = "SELECT * FROM invoices WHERE job_id = ?";
        return queryInvoice(sql, jobId);
    }

    public boolean existsForJob(int jobId) {
        String sql = "SELECT COUNT(*) FROM invoices WHERE job_id = ?";
        try (Connection conn  = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, jobId);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) return rs.getInt(1) > 0;
        } catch (SQLException e) {
            System.out.println("  [!] Error checking invoice existence: " + e.getMessage());
        }
        return false;
    }

    private Invoice queryInvoice(String sql, int param) {
        try (Connection conn  = DatabaseManager.getConnection();
             PreparedStatement pstmt = conn.prepareStatement(sql)) {
            pstmt.setInt(1, param);
            ResultSet rs = pstmt.executeQuery();
            if (rs.next()) return buildInvoice(rs);
        } catch (SQLException e) {
            System.out.println("  [!] Error fetching invoice: " + e.getMessage());
        }
        return null;
    }

    private Invoice buildInvoice(ResultSet rs) throws SQLException {
        int    invoiceId  = rs.getInt   ("invoice_id");
        int    jobId      = rs.getInt   ("job_id");
        double discount   = rs.getDouble("discount");
        String statusStr  = rs.getString("payment_status");

        JobCard jc = jobCardDAO.getJobCardById(jobId);
        if (jc == null) {
            System.out.println("  [!] Data integrity warning: no job card found for invoice #" + invoiceId);
            return null;
        }

        Invoice invoice = new Invoice(invoiceId, jc, discount);
        invoice.setPaymentStatus(Invoice.PaymentStatus.valueOf(statusStr));
        return invoice;
    }
}
