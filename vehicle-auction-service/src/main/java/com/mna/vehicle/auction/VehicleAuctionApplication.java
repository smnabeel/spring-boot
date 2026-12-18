package com.mna.vehicle.auction;

import org.springframework.boot.SpringApplication;
import org.springframework.boot.autoconfigure.SpringBootApplication;
import org.springframework.scheduling.annotation.EnableScheduling;

@SpringBootApplication
@EnableScheduling
public class VehicleAuctionApplication {
    public static void main(String[] args) {
        SpringApplication.run(VehicleAuctionApplication.class, args);
    }
}
