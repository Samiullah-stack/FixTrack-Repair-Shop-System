package business;

import model.Customer;
import model.Part;
import model.Technician;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/**
 * The core business entity of the system. A JobCard tracks the
 * full lifecycle of a single repair — from intake to completion.
 *
 * State Machine:
 *   INTAKE → DIAGNOSIS → AWAITING_APPROVAL → REPAIRING
 *          → QUALITY_CHECK → READY → COMPLETED
 *          (or) → CANCELLED  (from AWAITING_APPROVAL on reject)
 */
public class JobCard {

    public enum RepairStatus {
        INTAKE,
        DIAGNOSIS,
        AWAITING_APPROVAL,
        REPAIRING,
        QUALITY_CHECK,
        READY,
        COMPLETED,
        CANCELLED
    }

    private int           jobId;
    private Customer      customer;
    private String        deviceDetails;
    private String        serialNo;
    private String        complaint;
    private String        diagnosis;
    private Technician    assignedTech;
    private RepairStatus  status;
    private double        laborCharge;
    private String        dateCreated;

    private List<PartLineItem> partsUsed;

    public static class PartLineItem {
        private final Part   part;
        private final int    quantity;
        private final double lineTotal;

        public PartLineItem(Part part, int quantity) {
            this.part      = part;
            this.quantity  = quantity;
            this.lineTotal = part.getPrice() * quantity;
        }

        public Part   getPart()      { return part; }
        public int    getQuantity()  { return quantity; }
        public double getLineTotal() { return lineTotal; }

        @Override
        public String toString() {
            return String.format("  %-25s x%-3d @ $%.2f = $%.2f",
                    part.getPartName(), quantity, part.getPrice(), lineTotal);
        }
    }

    public JobCard(int jobId, Customer customer, String deviceDetails,
                   String serialNo, String complaint) {
        this.jobId         = jobId;
        this.customer      = customer;
        this.deviceDetails = deviceDetails;
        this.serialNo      = serialNo;
        this.complaint     = complaint;
        this.diagnosis     = "Pending";
        this.assignedTech  = null;
        this.status        = RepairStatus.INTAKE;
        this.laborCharge   = 0.0;
        this.partsUsed     = new ArrayList<>();
        this.dateCreated   = LocalDateTime.now()
                .format(DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm"));
        customer.addJob(jobId);
    }

    public boolean updateStatus(RepairStatus newStatus) {
        RepairStatus oldStatus = this.status;
        this.status = newStatus;
        System.out.println("[INFO] Job #" + jobId + " status changed: " + oldStatus + " → " + newStatus);
        if (newStatus == RepairStatus.COMPLETED && assignedTech != null) {
            assignedTech.completeJob(jobId);
        }
        return true;
    }

    public void assignTechnician(Technician tech) {
        this.assignedTech = tech;
        tech.assignJob(jobId);
        if (this.status == RepairStatus.INTAKE) {
            updateStatus(RepairStatus.DIAGNOSIS);
        }
        System.out.println("[INFO] Technician '" + tech.getName() + "' assigned to Job #" + jobId);
    }

    public boolean addPart(Part part, int quantity) {
        if (!part.updateStock(-quantity)) {
            return false;
        }
        partsUsed.add(new PartLineItem(part, quantity));
        System.out.println("[INFO] Added to Job #" + jobId + ": " + quantity + "x " + part.getPartName());
        return true;
    }

    public double calculateTotal() {
        double partsTotal = partsUsed.stream()
                .mapToDouble(PartLineItem::getLineTotal)
                .sum();
        return partsTotal + laborCharge;
    }

    public double getPartsTotal() {
        return partsUsed.stream()
                .mapToDouble(PartLineItem::getLineTotal)
                .sum();
    }

    public String toDisplayString() {
        String techName = (assignedTech != null) ? assignedTech.getName() : "Unassigned";
        StringBuilder sb = new StringBuilder();
        sb.append("\n╔══════════════════════════════════════════════╗\n");
        sb.append(String.format("║  JOB CARD #%-35d║\n", jobId));
        sb.append("╠══════════════════════════════════════════════╣\n");
        sb.append(String.format("║  Date     : %-32s║\n", dateCreated));
        sb.append(String.format("║  Status   : %-32s║\n", status));
        sb.append(String.format("║  Customer : %-32s║\n", customer.getName()));
        sb.append(String.format("║  Phone    : %-32s║\n", customer.getPhone()));
        sb.append(String.format("║  Device   : %-32s║\n", deviceDetails));
        sb.append(String.format("║  S/N      : %-32s║\n", serialNo));
        sb.append(String.format("║  Complaint: %-32s║\n", complaint));
        sb.append(String.format("║  Diagnosis: %-32s║\n", diagnosis));
        sb.append(String.format("║  Tech     : %-32s║\n", techName));
        sb.append(String.format("║  Labour   : $%-31.2f║\n", laborCharge));
        if (!partsUsed.isEmpty()) {
            sb.append("║  Parts Used:                                 ║\n");
            for (PartLineItem item : partsUsed) {
                sb.append(String.format("║    %-42s║\n", item.toString().trim()));
            }
        }
        sb.append(String.format("║  TOTAL    : $%-31.2f║\n", calculateTotal()));
        sb.append("╚══════════════════════════════════════════════╝\n");
        return sb.toString();
    }

    public int          getJobId()         { return jobId; }
    public Customer     getCustomer()      { return customer; }
    public String       getDeviceDetails() { return deviceDetails; }
    public void         setDeviceDetails(String deviceDetails) { this.deviceDetails = deviceDetails; }
    public String       getSerialNo()      { return serialNo; }
    public void         setSerialNo(String serialNo) { this.serialNo = serialNo; }
    public String       getComplaint()     { return complaint; }
    public void         setComplaint(String complaint) { this.complaint = complaint; }
    public String       getDiagnosis()     { return diagnosis; }
    public void         setDiagnosis(String diagnosis) { this.diagnosis = diagnosis; }
    public Technician   getAssignedTech()  { return assignedTech; }
    public RepairStatus getStatus()        { return status; }
    public double       getLaborCharge()   { return laborCharge; }
    public void         setLaborCharge(double laborCharge) { this.laborCharge = laborCharge; }
    public String       getDateCreated()   { return dateCreated; }

    public List<PartLineItem> getPartsUsed() { return new ArrayList<>(partsUsed); }

    // DAO re-hydration setters — do not call in normal business code
    public void setJobId(int jobId) { this.jobId = jobId; }
    public void setStatus(RepairStatus status) { this.status = status; }
    public void setAssignedTech(Technician tech) { this.assignedTech = tech; }
    public void addPartLineItem(PartLineItem item) { this.partsUsed.add(item); }

    @Override
    public String toString() {
        return "JobCard{id=" + jobId + ", customer=" + customer.getName() +
                ", device='" + deviceDetails + "', status=" + status + "}";
    }
}
