package ggbackend.model;

public class Checklist {

    private int checklistId;
    private int progress;
    private boolean bikeCompleted;
    private boolean riderCompleted;
    private boolean legalCompleted;

    public Checklist() {}

    public Checklist(
        int checklistId,
        int progress,
        boolean bikeCompleted,
        boolean riderCompleted,
        boolean legalCompleted
    ) {
        this.checklistId = checklistId;
        this.progress = progress;
        this.bikeCompleted = bikeCompleted;
        this.riderCompleted = riderCompleted;
        this.legalCompleted = legalCompleted;
    }

    public boolean isSafeToTravel() {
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
