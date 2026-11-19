package ggbackend.model;

public class Checklist {
    private int checklistId;
    private int progress;
    private boolean bikeCompleted;
    private boolean riderCompleted;
    private boolean legalCompleted;

    public Checklist(int checklistId) {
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