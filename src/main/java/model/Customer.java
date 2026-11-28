package model;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents a customer registered in the repair shop system.
 * Stores personal contact info and maintains a history of job card IDs.
 */
public class Customer {

    private int    customerId;
    private String name;
    private String phone;
    private int    totalJobs;

    private List<Integer> jobHistory;

    public Customer(int customerId, String name, String phone) {
        this.customerId = customerId;
        this.name       = name;
        this.phone      = phone;
        this.totalJobs  = 0;
        this.jobHistory = new ArrayList<>();
    }

    public void addJob(int jobId) {
        jobHistory.add(jobId);
        totalJobs++;
    }

    public String getHistory() {
        if (jobHistory.isEmpty()) {
            return "No repair history found for " + name + ".";
        }
        StringBuilder sb = new StringBuilder();
        sb.append("Repair History for ").append(name).append(":\n");
        for (int i = 0; i < jobHistory.size(); i++) {
            sb.append("  ").append(i + 1).append(". Job ID #").append(jobHistory.get(i)).append("\n");
        }
        return sb.toString();
    }

    public String toDisplayString() {
        return String.format("| ID: %-4d | Name: %-20s | Phone: %-15s | Total Jobs: %d |",
                customerId, name, phone, totalJobs);
    }

    public int getCustomerId() { return customerId; }
    public void setCustomerId(int customerId) { this.customerId = customerId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getPhone() { return phone; }
    public void setPhone(String phone) { this.phone = phone; }

    public int getTotalJobs() { return totalJobs; }
    public void setTotalJobs(int totalJobs) { this.totalJobs = totalJobs; }

    public List<Integer> getJobHistory() { return new ArrayList<>(jobHistory); }

    @Override
    public String toString() {
        return "Customer{id=" + customerId + ", name='" + name + "', phone='" + phone +
                "', totalJobs=" + totalJobs + "}";
    }
}
