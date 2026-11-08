# Copilot instructions for `auction-system`

## Project commands

- Use JDK 17 and Maven 3.9+.
- Run the full test suite: `mvn -B test`.
- Run one test method: `mvn -B -Dtest=SkeletonTest#testUserInheritanceAndPolymorphism test`.
- Run one test class: `mvn -B -Dtest=SkeletonTest test`.
- Run the JavaFX client: `mvn javafx:run`. The configured main class is `com.team.auction.gui.MainApp`.
- Run the configured Checkstyle goal: `mvn -B checkstyle:check`. Checkstyle is configured with `failOnViolation=false`, so inspect its output rather than treating a successful Maven exit as proof of clean style.

The GitHub Actions CI uses Temurin Java 17 and runs `mvn -B test`. At the current baseline, test compilation fails because `SkeletonTest` assigns `AuctionManager.getAuction(...)` (an `Optional<Auction>`) directly to `Auction`; resolve that API/test mismatch before treating the suite as a green gate.

## Architecture

This is a Maven Java 17 application combining a JavaFX client with a planned socket-based auction server:

- `com.team.auction.model` contains the serializable domain hierarchy. `Entity` is the base class; `User` has `Bidder`, `Seller`, and `Admin` subtypes; `Item` has `Electronics`, `Art`, and `Vehicle` subtypes; `Auction` owns the current price, winner, status, and bid history.
- `com.team.auction.factory.ItemFactory` is the construction boundary for concrete `Item` types.
- `com.team.auction.service.AuctionManager` is the server-side singleton service. It owns concurrent in-memory maps of users and auctions, validates users and auctions, and delegates bid invariants to `Auction.placeBid`.
- `com.team.auction.dao.FileDAO` is the persistence boundary and uses Java object serialization for binary files.
- `com.team.auction.network.protocol.Request` and `Response` are serializable protocol envelopes. The intended transport is Java `Socket` plus `ObjectInputStream`/`ObjectOutputStream`: `Server` accepts connections, `ClientHandler` serves one client per thread, and `ServerConnection` is the client-side wrapper.
- `com.team.auction.observer.Observer` and `Subject` define the intended realtime price-update broadcast mechanism between the server and connected clients.
- `com.team.auction.gui.MainApp` loads `src/main/resources/fxml/login.fxml`; the controllers under `gui/controller` switch scenes and currently provide the JavaFX login and sample auction-list interactions.

Keep the layers separated: GUI code should use the client/network boundary, request handling should call `AuctionManager`, and domain rules belong in the model/service rather than in FXML controllers.

## Current implementation status and ownership

`TIEN_DO.md` is the project status source:

- Domain/OOP (`model`, `factory`): in progress. The abstract base classes, concrete user/item types, `Auction`, `BidTransaction`, `AuctionStatus`, and `ItemFactory` are the Week 1 work area.
- Logic/data (`service`, `dao`, `exception`): custom exceptions and `AuctionManager` are marked complete; `FileDAO` and its tests remain unfinished.
- Server/network (`network`, `observer`): protocol envelopes and observer interfaces exist, while the socket server, client connection, client handler, broadcast flow, and protocol tests remain unfinished.
- JavaFX client (`gui`, `src/main/resources/fxml`): marked complete for the current milestone. It currently validates input and displays sample auction data; it is not yet wired to the socket client.

The planned integration order is socket request/response, observer broadcast, JavaFX-to-socket wiring, thread-safety/race-condition coverage, then broader JUnit 5 testing and packaging. Do not assume a `TODO` scaffold is production behavior simply because its surrounding package exists.

## Repository-specific conventions

- Before editing, read the relevant ownership section in `/home/leon/GitHub/auction-system/TIEN_DO.md`. Respect the assigned boundaries: domain/OOP work stays in `model` and `factory`; logic/data work stays in `service`, `dao`, and `exception`; networking work stays in `network` and `observer`; GUI work stays in `gui` and FXML resources.
- Default to guidance rather than direct edits. First explain the implementation approach, invariants, edge cases, and focused tests in the conversation, and include representative code snippets when useful. Only modify repository files after the user explicitly asks for implementation or editing.
- Keep changes inside the responsible member's package/file scope from `TIEN_DO.md`. If a cross-package change is unavoidable, identify the dependency and ask for confirmation before editing outside the assigned scope.
- Optimize for team learning and oral-exam readiness: explain why the implementation works, how it maps to the project's design patterns, and how the member can implement and defend it themselves.
- Preserve the established package names, class names, and public method signatures under `com.team.auction`; `AGENT.md` explicitly treats these as a stable API.
- Many classes are instructional scaffolds. An unimplemented method is expected to throw `UnsupportedOperationException("TODO: ...")` until its feature is implemented; do not replace missing behavior with a silent default or success-shaped fallback.
- Domain objects implement `Serializable` and declare `serialVersionUID`; preserve that convention when adding serializable model or protocol types.
- Bid rules are concurrency-sensitive: `Auction.placeBid` is synchronized, a bid is accepted only when the auction status is `RUNNING`, and the amount must be strictly greater than the current price. `AuctionManager` synchronizes multi-step service operations and uses `ConcurrentHashMap` for shared maps.
- `AuctionManager.placeBid` looks up the bidder by username even though its parameter is named `bidderId`; preserve this wire/API meaning unless the API is deliberately migrated.
- Use the existing custom exceptions (`InvalidBidException`, `AuctionClosedException`, `AuthenticationException`, `AuctionExisted`, `UserExisted`, and `UserNotFoundException`) for domain and authentication failures instead of introducing duplicate exception types.
- `ItemFactory` is the supported path for selecting an item subtype from the strings `ELECTRONICS`, `ART`, and `VEHICLE`; keep type handling case-insensitive.
- FXML resource paths are classpath-relative (`/fxml/login.fxml`, `/fxml/auction_list.fxml`). Keep JavaFX UI updates on the JavaFX application thread when wiring real network callbacks.
- Existing Javadoc and comments are written in concise Vietnamese. Follow that convention for new explanatory comments, and keep comments focused on non-obvious domain or concurrency behavior.
- Write Copilot-generated documentation, Javadoc, comments, commit/PR text, and user-facing messages in Vietnamese so the whole team can review them. Keep Java identifiers, package names, protocol action values, exception names, and other established API strings unchanged.
- The project follows Conventional Commits (`feat:`, `fix:`, `docs:`, `test:`); CI is required for changes targeting `main` or `dev`.
- The team documentation assigns work by package: domain/OOP to `model` and `factory`, logic/data to `service`, `dao`, and `exception`, networking to `network` and `observer`, and GUI work to `gui` plus FXML resources. Keep changes within the responsible boundary unless an integration change requires coordinated updates.
- The project roadmap is organized as six stages: core architecture/OOP and persistence, socket integration, realtime observer broadcast, JavaFX/network integration, concurrent bidding safety, and full test/package acceptance. Preserve these dependencies when planning cross-layer work.

The authoritative repository-specific background is in `/home/leon/GitHub/auction-system/README.md`, `/home/leon/GitHub/auction-system/PRD.md`, and `/home/leon/GitHub/auction-system/AGENT.md`.
