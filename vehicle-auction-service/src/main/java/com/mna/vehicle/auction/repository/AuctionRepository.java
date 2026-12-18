package com.mna.vehicle.auction.repository;

import com.mna.vehicle.auction.domain.Auction;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.time.Instant;
import java.util.List;

@Repository
public interface AuctionRepository extends JpaRepository<Auction, Long> {
    List<Auction> findByClosedFalseAndEndTimeBefore(Instant time);
    List<Auction> findByClosedFalse();
}
