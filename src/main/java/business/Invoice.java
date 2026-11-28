package business;

/**
 * Generated at the end of a repair cycle (when a JobCard reaches READY status).
 * Calculates the grand total including discounts, handles payment processing,
 * and prints a formatted receipt.
 */
public class Invoice {

    public enum PaymentStatus {
        PENDING,
        PAID_CASH,
        PAID_CARD
    }

    private int           invoiceId;
    private JobCard       jobCard;
    private double        laborCharge;
    private double        partsTotal;
    private double        discount;
    private double        grandTotal;
    private PaymentStatus paymentStatus;

    public Invoice(int invoiceId, JobCard jobCard, double discount) {
        this.invoiceId     = invoiceId;
        this.jobCard       = jobCard;
        this.laborCharge   = jobCard.getLaborCharge();
        this.partsTotal    = jobCard.getPartsTotal();
        this.discount      = Math.max(0, discount);
        this.paymentStatus = PaymentStatus.PENDING;
        this.grandTotal    = generateInvoice();
    }

    public double generateInvoice() {
        double subtotal = laborCharge + partsTotal;
        double computed = subtotal - discount;
        this.grandTotal = Math.max(0, computed);
        return this.grandTotal;
    }

    public boolean processPayment(PaymentStatus method) {
        if (paymentStatus == PaymentStatus.PAID_CASH || paymentStatus == PaymentStatus.PAID_CARD) {
            System.out.println("[WARN] Invoice #" + invoiceId + " has already been paid.");
            return false;
        }
        if (method == PaymentStatus.PENDING) {
            System.out.println("[ERROR] Invalid payment method. Choose PAID_CASH or PAID_CARD.");
            return false;
        }
        this.paymentStatus = method;
        System.out.println("[INFO] Payment of $" + String.format("%.2f", grandTotal) +
                " received for Invoice #" + invoiceId + " via " + method);
        jobCard.updateStatus(JobCard.RepairStatus.COMPLETED);
        return true;
    }

    public void printInvoice() {
        String border = "═══════════════════════════════════════════════════";
        System.out.println("\n╔" + border + "╗");
        System.out.println("║          REPAIR SHOP — INVOICE RECEIPT           ║");
        System.out.println("╠" + border + "╣");
        System.out.printf ("║  Invoice #  : %-35d║%n", invoiceId);
        System.out.printf ("║  Job Card # : %-35d║%n", jobCard.getJobId());
        System.out.printf ("║  Customer   : %-35s║%n", jobCard.getCustomer().getName());
        System.out.printf ("║  Phone      : %-35s║%n", jobCard.getCustomer().getPhone());
        System.out.printf ("║  Device     : %-35s║%n", jobCard.getDeviceDetails());
        System.out.println("╠" + border + "╣");
        System.out.println("║                  BILLING SUMMARY                 ║");
        System.out.println("╠" + border + "╣");
        if (!jobCard.getPartsUsed().isEmpty()) {
            System.out.println("║  Parts Used:                                      ║");
            for (JobCard.PartLineItem item : jobCard.getPartsUsed()) {
                System.out.printf("║    %-46s║%n", item.toString().trim());
            }
        }
        System.out.printf ("║  Parts Total : %33s║%n", String.format("$%.2f", partsTotal));
        System.out.printf ("║  Labour      : %33s║%n", String.format("$%.2f", laborCharge));
        System.out.printf ("║  Subtotal    : %33s║%n", String.format("$%.2f", laborCharge + partsTotal));
        System.out.printf ("║  Discount    : %33s║%n", String.format("-$%.2f", discount));
        System.out.println("╠" + border + "╣");
        System.out.printf ("║  GRAND TOTAL : %33s║%n", String.format("$%.2f", grandTotal));
        System.out.printf ("║  Payment     : %-35s║%n", paymentStatus);
        System.out.println("╚" + border + "╝\n");
    }

    public int           getInvoiceId()     { return invoiceId; }
    public JobCard       getJobCard()       { return jobCard; }
    public double        getLaborCharge()   { return laborCharge; }
    public double        getPartsTotal()    { return partsTotal; }
    public double        getDiscount()      { return discount; }
    public void          setDiscount(double discount) {
        this.discount = Math.max(0, discount);
        generateInvoice();
    }
    public double        getGrandTotal()    { return grandTotal; }
    public PaymentStatus getPaymentStatus() { return paymentStatus; }

    // DAO re-hydration setters — do not call in normal business code
    public void setInvoiceId(int invoiceId) { this.invoiceId = invoiceId; }
    public void setPaymentStatus(PaymentStatus paymentStatus) { this.paymentStatus = paymentStatus; }

    @Override
    public String toString() {
        return "Invoice{id=" + invoiceId + ", jobId=" + jobCard.getJobId() +
                ", grandTotal=" + String.format("%.2f", grandTotal) +
                ", status=" + paymentStatus + "}";
    }
}
