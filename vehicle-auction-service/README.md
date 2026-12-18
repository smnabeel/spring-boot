# Vehicle Auction Service

Simple Spring Boot 4 service implementing an auction system for vehicle plates.

Run locally (Postgres required):

```
mvn -f vehicle-auction-service/pom.xml spring-boot:run
```

Default Postgres settings (edit `application.properties`):

- url: `jdbc:postgresql://localhost:5432/vehicle_auction`
- username/password: `postgres`/`postgres`

API examples:

- Create auction: `POST /api/auctions` JSON body with `title`, `plateNumber`, `startTime`, `endTime`, `startingPrice` (ISO-8601 timestamps)
- Place bid: `POST /api/auctions/{id}/bids` JSON body with `bidder`, `amount`
- Get winner: `GET /api/auctions/{id}/winner`
