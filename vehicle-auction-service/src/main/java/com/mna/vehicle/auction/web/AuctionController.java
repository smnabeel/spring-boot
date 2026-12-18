package com.mna.vehicle.auction.web;

import com.mna.vehicle.auction.domain.Auction;
import com.mna.vehicle.auction.domain.Bid;
import com.mna.vehicle.auction.service.AuctionService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.net.URI;
import java.util.List;

@RestController
@RequestMapping("/api/auctions")
public class AuctionController {
    private final AuctionService auctionService;

    public AuctionController(AuctionService auctionService) {
        this.auctionService = auctionService;
    }

    @PostMapping
    public ResponseEntity<Auction> create(@RequestBody Auction auction) {
        Auction created = auctionService.createAuction(auction);
        return ResponseEntity.created(URI.create("/api/auctions/" + created.getId())).body(created);
    }

    @GetMapping
    public List<Auction> list() { return auctionService.listOpenAuctions(); }

    @GetMapping("/{id}")
    public ResponseEntity<Auction> get(@PathVariable Long id) {
        return auctionService.listOpenAuctions().stream().filter(a->a.getId().equals(id)).findFirst()
                .map(ResponseEntity::ok).orElse(ResponseEntity.notFound().build());
    }

    @PostMapping("/{id}/bids")
    public ResponseEntity<Bid> bid(@PathVariable Long id, @RequestBody Bid bid) {
        Bid placed = auctionService.placeBid(id, bid);
        return ResponseEntity.ok(placed);
    }

    @GetMapping("/{id}/winner")
    public ResponseEntity<Bid> winner(@PathVariable Long id) {
        return auctionService.getHighestBid(id).map(ResponseEntity::ok).orElse(ResponseEntity.noContent().build());
    }
}
