package ggbackend.model;

import ggbackend.enums.SubscriptionType;
import java.util.Date;

public class Subscription {
    private int subId;
    private SubscriptionType type;
    private boolean isActive;
    private Date expiryDate;

    public Subscription() {}

    public Subscription(int subId, SubscriptionType type) {
        this.subId = subId;
        this.type = type;
        this.isActive = (type == SubscriptionType.FREE);
        this.expiryDate = null;
    }

    public Subscription(int subId, SubscriptionType type, boolean isActive, Date expiryDate) {
        this.subId = subId;
        this.type = type;
        this.isActive = isActive;
        this.expiryDate = expiryDate;
    }

    public void processPayment() {
        this.type = SubscriptionType.PREMIUM;
        this.isActive = true;
        long thirtyDaysMs = 30L * 24 * 60 * 60 * 1000;
        this.expiryDate = new Date(System.currentTimeMillis() + thirtyDaysMs);
        System.out.println("Payment processed! Upgraded to PREMIUM until: " + expiryDate);
    }

    public void toggleFeatureLock() {
        this.isActive = !this.isActive;
        System.out.println("Subscription #" + subId + " active status: " + isActive);
    }

    public int getSubId() { return subId; }
    public void setSubId(int subId) { this.subId = subId; }

    public SubscriptionType getType() { return type; }
    public void setType(SubscriptionType type) { this.type = type; }

    public boolean isActive() { return isActive; }
    public void setActive(boolean active) { isActive = active; }

    public Date getExpiryDate() { return expiryDate; }
    public void setExpiryDate(Date expiryDate) { this.expiryDate = expiryDate; }
}