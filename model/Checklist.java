package ggbackend.model;

public class Checklist {

    private int checklistId;
    private int progress;
    private boolean bikeCompleted;
    private boolean riderCompleted;
    private boolean legalCompleted;

    public Checklist(int checklistId) {
    public Checklist() {}

    public Checklist(
        int checklistId,
        int progress,
        boolean bikeCompleted,
        boolean riderCompleted,
        boolean legalCompleted
    ) {
        this.checklistId = checklistId;
        this.progress = 0;
        this.bikeCompleted = false;
        this.riderCompleted = false;
        this.legalCompleted = false;
    }

    public boolean isSafeToTravel() {
        return bikeCompleted && riderCompleted && legalCompleted;
    }

    public void updateChecklistState(boolean bikeCompleted, boolean riderCompleted, boolean legalCompleted) {
        this.bikeCompleted = bikeCompleted;
        this.riderCompleted = riderCompleted;
        this.legalCompleted = legalCompleted;
        updateChecklistState();
    }

    public void updateChecklistState() {
        int completedCount = 0;
        if (bikeCompleted) completedCount++;
        if (riderCompleted) completedCount++;
        if (legalCompleted) completedCount++;
        this.progress = (completedCount * 100) / 3;
    }

    public int getChecklistId() { return checklistId; }
    public int getProgress() { return progress; }
    public boolean isBikeCompleted() { return bikeCompleted; }
    public boolean isRiderCompleted() { return riderCompleted; }
    public boolean isLegalCompleted() { return legalCompleted; }
}
        return false;
    }

    public void updateChecklistState() {
    }

    // Getters and Setters
    public int getChecklistId() {
        return checklistId;
    }

    public void setChecklistId(int checklistId) {
        this.checklistId = checklistId;
    }

    public int getProgress() {
        return progress;
    }

    public void setProgress(int progress) {
        this.progress = progress;
    }

    public boolean isBikeCompleted() {
        return bikeCompleted;
    }

    public void setBikeCompleted(boolean bikeCompleted) {
        this.bikeCompleted = bikeCompleted;
    }

    public boolean isRiderCompleted() {
        return riderCompleted;
    }

    public void setRiderCompleted(boolean riderCompleted) {
        this.riderCompleted = riderCompleted;
    }

    public boolean isLegalCompleted() {
        return legalCompleted;
    }

    public void setLegalCompleted(boolean legalCompleted) {
        this.legalCompleted = legalCompleted;
    }
}
