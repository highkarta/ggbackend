package ggbackend.dao;

import ggbackend.model.Bike;
import java.util.List;

public interface CustomBikeDAO {
    void addBike(Bike bike);
    Bike getBikeById(int bikeId);
    List<Bike> getAllBikes();
    boolean updateCustomDetails(int bikeId, String newDetails);
    boolean deleteBike(int bikeId);
}