package ggbackend.model;

public class Checklist {
    private int checklistId; //[cite: 1]
    private int progress; //[cite: 1]
    private boolean bikeCompleted; //[cite: 1]
    private boolean riderCompleted; //[cite: 1]
    private boolean legalCompleted; //[cite: 1]

    public Checklist() {}

    public Checklist(int checklistId, int progress, boolean bikeCompleted, boolean riderCompleted, boolean legalCompleted) {
        this.checklistId = checklistId;
        this.progress = progress;
        this.bikeCompleted = bikeCompleted;
        this.riderCompleted = riderCompleted;
        this.legalCompleted = legalCompleted;
    }

    public boolean isSafeToTravel() {
        return false; //[cite: 1]
    }

    public void updateChecklistState() {
        // Implementation[cite: 1]
    }

    // Getters and Setters
    public int getChecklistId() { return checklistId; }
    public void setChecklistId(int checklistId) { this.checklistId = checklistId; }
    public int getProgress() { return progress; }
    public void setProgress(int progress) { this.progress = progress; }
    public boolean isBikeCompleted() { return bikeCompleted; }
    public void setBikeCompleted(boolean bikeCompleted) { this.bikeCompleted = bikeCompleted; }
    public boolean isRiderCompleted() { return riderCompleted; }
    public void setRiderCompleted(boolean riderCompleted) { this.riderCompleted = riderCompleted; }
    public boolean isLegalCompleted() { return legalCompleted; }
    public void setLegalCompleted(boolean legalCompleted) { this.legalCompleted = legalCompleted; }
}