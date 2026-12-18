package com.mna.vehicle.auction.service;

import com.mna.vehicle.auction.domain.Auction;
import com.mna.vehicle.auction.domain.Bid;
import com.mna.vehicle.auction.repository.AuctionRepository;
import com.mna.vehicle.auction.repository.BidRepository;
import org.springframework.scheduling.annotation.Scheduled;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.time.Instant;
import java.util.Comparator;
import java.util.List;
import java.util.Optional;

@Service
public class AuctionService {
    private final AuctionRepository auctionRepository;
    private final BidRepository bidRepository;

    public AuctionService(AuctionRepository auctionRepository, BidRepository bidRepository) {
        this.auctionRepository = auctionRepository;
        this.bidRepository = bidRepository;
    }

    @Transactional
    public Auction createAuction(Auction auction) {
        return auctionRepository.save(auction);
    }

    @Transactional
    public synchronized Bid placeBid(Long auctionId, Bid bid) {
        Auction auction = auctionRepository.findById(auctionId).orElseThrow(() -> new IllegalArgumentException("Auction not found"));
        if (auction.isClosed() || Instant.now().isAfter(auction.getEndTime())) {
            throw new IllegalStateException("Auction is closed");
        }

        BigDecimal highest = auction.getBids().stream()
                .map(Bid::getAmount)
                .max(Comparator.naturalOrder())
                .orElse(auction.getStartingPrice());

        if (bid.getAmount().compareTo(highest) <= 0) {
            throw new IllegalArgumentException("Bid must be higher than current highest bid");
        }

        bid.setTimestamp(Instant.now());
        bid.setAuction(auction);
        auction.addBid(bid);
        auctionRepository.save(auction);
        return bidRepository.save(bid);
    }

    @Transactional(readOnly = true)
    public List<Auction> listOpenAuctions() {
        return auctionRepository.findByClosedFalse();
    }

    @Transactional
    @Scheduled(fixedDelayString = "60000")
    public void closeDueAuctions() {
        List<Auction> due = auctionRepository.findByClosedFalseAndEndTimeBefore(Instant.now());
        for (Auction a : due) {
            a.setClosed(true);
            auctionRepository.save(a);
        }
    }

    @Transactional(readOnly = true)
    public Optional<Bid> getHighestBid(Long auctionId) {
        List<Bid> bids = bidRepository.findByAuctionIdOrderByAmountDesc(auctionId);
        if (bids.isEmpty()) return Optional.empty();
        return Optional.of(bids.get(0));
    }
}
