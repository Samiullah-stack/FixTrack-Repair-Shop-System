package model;

import java.util.ArrayList;
import java.util.List;

/**
 * Represents a repair technician on the shop's staff roster.
 * Tracks their specialty and manages a list of actively assigned job card IDs.
 */
public class Technician {

    private int    techId;
    private String name;
    private String specialty;
    private int    activeJobsCount;

    private List<Integer> activeJobs;

    public Technician(int techId, String name, String specialty) {
        this.techId          = techId;
        this.name            = name;
        this.specialty       = specialty;
        this.activeJobsCount = 0;
        this.activeJobs      = new ArrayList<>();
    }

    public void assignJob(int jobId) {
        activeJobs.add(jobId);
        activeJobsCount++;
        System.out.println("[INFO] Job #" + jobId + " assigned to Technician: " + name);
    }

    public void completeJob(int jobId) {
        if (activeJobs.remove(Integer.valueOf(jobId))) {
            activeJobsCount--;
            System.out.println("[INFO] Job #" + jobId + " completed by Technician: " + name);
        } else {
            System.out.println("[WARN] Job #" + jobId + " not found in active jobs for Technician: " + name);
        }
    }

    public String toDisplayString() {
        return String.format("| ID: %-4d | Name: %-20s | Specialty: %-20s | Active Jobs: %d |",
                techId, name, specialty, activeJobsCount);
    }

    public int getTechId() { return techId; }
    public void setTechId(int techId) { this.techId = techId; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getSpecialty() { return specialty; }
    public void setSpecialty(String specialty) { this.specialty = specialty; }

    public int getActiveJobsCount() { return activeJobsCount; }
    public void setActiveJobsCount(int activeJobsCount) { this.activeJobsCount = activeJobsCount; }

    public List<Integer> getActiveJobs() { return new ArrayList<>(activeJobs); }

    @Override
    public String toString() {
        return "Technician{id=" + techId + ", name='" + name + "', specialty='" + specialty +
                "', activeJobs=" + activeJobsCount + "}";
    }
}
