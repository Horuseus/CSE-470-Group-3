package com.bunon.service;

import com.bunon.model.Courier;
import com.bunon.repository.CourierRepository;
import org.springframework.stereotype.Component;

/**
 * Demo data for F18: the couriers named in the SRS plus one more. The fees, speeds and on-time rates are
 * made-up demo numbers, not real quotes. Real delivery history replaces the on-time rate as parcels arrive.
 */
@Component
public class DeliveryDemoData {

    private final CourierRepository courierRepository;

    public DeliveryDemoData(CourierRepository courierRepository) {
        this.courierRepository = courierRepository;
    }

    public void seed() {
        if (courierRepository.count() > 0) {
            return;
        }
        courierRepository.save(new Courier("Sundarban Courier Service",
                "Dhaka,Chattogram,Rajshahi,Khulna,Sylhet,Rangpur,Barishal,Mymensingh,Tangail,Sirajganj,Bogura,Cumilla,Gazipur,Narayanganj",
                140, 3, 88));
        courierRepository.save(new Courier("SA Paribahan", "ALL", 160, 3, 82));
        courierRepository.save(new Courier("RedX", "Dhaka,Gazipur,Narayanganj,Chattogram,Tangail,Cumilla",
                110, 2, 74));
    }
}