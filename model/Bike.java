package ggbackend.model;

public class Bike {

    private int bikeId;
    private String brand;
    private String model;
    private int displacement;
    private String customDetails;
    private String CustomDetails;

    public Bike() {}

    public Bike(
        int bikeId,
        String brand,
        String model,
        int displacement,
        String customDetails
    ) {
        this.bikeId = bikeId;
        this.brand = brand;
        this.model = model;
        this.displacement = displacement;
        this.customDetails = customDetails;
    }

    public String getSpecSheet() {
        return brand + " " + model + " (" + displacement + "cc) | Mods: " + customDetails;
    }

    public int getBikeId() { return bikeId; }
    public String getBrand() { return brand; }
    public String getModel() { return model; }
    public int getDisplacement() { return displacement; }
    public String getCustomDetails() { return customDetails; }
}
    // Getters and Setters
    public int getBikeId() {
        return bikeId;
    }

    public void setBikeId(int bikeId) {
        this.bikeId = bikeId;
    }

    public String getBrand() {
        return brand;
    }

    public void setBrand(String brand) {
        this.brand = brand;
    }

    public String getModel() {
        return model;
    }

    public void setModel(String model) {
        this.model = model;
    }

    public int getDisplacement() {
        return displacement;
    }

    public void setDisplacement(int displacement) {
        this.displacement = displacement;
    }

    public String getCustomDetails() {
        return CustomDetails;
    }

    public void setCustomDetails(String customDetails) {
        CustomDetails = customDetails;
    }
}
