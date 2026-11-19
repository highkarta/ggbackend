package ggbackend.model;

import java.util.Date;

public class Subscription {

    private int subId;
    private SubscriptionType type;
    private boolean isActive;
    private Date expiryDate;

    public Subscription() {}

    public Subscription(
        int subId,
        SubscriptionType type,
        boolean isActive,
        Date expiryDate
    ) {
        this.subId = subId;
        this.type = type;
        this.isActive = isActive;
        this.expiryDate = expiryDate;
    }

    public void processPayment() {}

    public void toggleFeatureLock() {}

    // Getters and Setters
    public int getSubId() {
        return subId;
    }

    public void setSubId(int subId) {
        this.subId = subId;
    }

    public SubscriptionType getType() {
        return type;
    }

    public void setType(SubscriptionType type) {
        this.type = type;
    }

    public boolean isActive() {
        return isActive;
    }

    public void setActive(boolean active) {
        isActive = active;
    }

    public Date getExpiryDate() {
        return expiryDate;
    }

    public void setExpiryDate(Date expiryDate) {
        this.expiryDate = expiryDate;
    }
}
