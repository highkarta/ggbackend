package ggbackend.dao;

import ggbackend.model.Rider;
import java.util.List;

public interface RiderDAO {
    void addRider(Rider rider);
    Rider getRiderById(int riderId);
    List<Rider> getAllRiders();
    boolean updateLicense(int riderId, String newLicenseNo);
    boolean deleteRider(int riderId);
}