# Food Delivery App: Microservices with Database per Service

The starter code was one Spring Boot class: a `Map` of menu prices, a `List` of orders, and one
controller with `GET /menu/price` and `POST /orders`. Menu data and order data sat in the same
process, so the Restaurant team and the Orders team could only ship together.

This repo splits that class into two independent Spring Boot services.

| Service | Team | Owns | Port |
| --- | --- | --- | --- |
| `menu-service` | Restaurant team | The menu and its prices | 8081 |
| `order-service` | Orders team | Placed orders | 8082 |

`order-service` does not keep a copy of the prices. When an order comes in it asks
`menu-service` for the price over HTTP, so a price change by the Restaurant team is picked up
immediately without the Orders team touching anything.

## Pattern

**Microservices**, with **Database per Service** for data ownership, and a simple synchronous
call (API composition) for the one place the two services need to talk.

- Two services, two deployables, two codebases inside one Maven reactor.
- Each service owns its data. There is no shared table, no shared model class, and no shared
  database. `menu-service` is the only code that can read or change a price. `order-service` is
  the only code that can read or change an order.
- The only contract between them is the HTTP endpoint `GET /menu/price?item=...`.
- They communicate by HTTP, not by method calls, because a method call would mean one process.

## Why this structure satisfies the team notes

**1. "Two separate teams work on this app. The Restaurant team edits menus and prices. The Orders team handles checkout."**

Each team has its own module, its own `main` class, its own `application.properties`, and its own
port. The boundary is physical, not a folder convention: the two teams can work in parallel
without editing the same files, and neither one can accidentally change the other's data because
it does not have that data.

**2. "Each team wants to release its own part on its own schedule, without waiting for the other team."**

Each service builds and runs on its own:

```
mvn -pl menu-service   package     # ships the Restaurant team's part
mvn -pl order-service  package     # ships the Orders team's part
```

A release of `menu-service` is a new menu jar. A release of `order-service` is a new orders jar.
Nothing has to be released together, because they share no build output and no data store. The
HTTP contract is the only thing that must stay compatible, which is why it is one small endpoint.

**3. "On Friday evenings, only the ordering part needs 30x more capacity. Menus barely change."**

Because they are separate processes, you scale one of them. Run ten or thirty instances of
`order-service` behind a load balancer and leave `menu-service` at one instance:

```
java -jar order-service/target/order-service-1.0.0.jar --server.port=8083
java -jar order-service/target/order-service-1.0.0.jar --server.port=8084
```

In a single process you would have to copy the whole app, menu code included, to get more
ordering capacity. Here the extra capacity costs one small jar per instance.

**4. "Each team must own and control its own data."**

Database per Service. Today the data is in memory (`MenuService.prices`, `OrderService.orders`)
because the exercise is about the architecture, not about persistence. The ownership rule is
already real: the prices are reachable only through `menu-service`, the orders only through
`order-service`. Swapping the in-memory map for a real database later changes one class inside
one service and nothing else, and each service would get its own schema or its own database.

## Why not a modular monolith

A modular monolith (one deployable, separate packages and separate modules inside it) would give
clean code and clear ownership on paper, but it fails two of the notes:

- **Independent releases fail.** One deployable means one release. If the Restaurant team wants to
  ship a price change while the Orders team is halfway through a change, the Orders team has to
  either ship unfinished code or block the Restaurant team. That is exactly what the note says
  must not happen.
- **Independent scaling fails.** A single deployable scales as a unit. To handle Friday evening
  traffic you would run copies of the menu code too, and the menu would take 30x the resources for
  no reason. There is also no way to give the ordering part more capacity on its own.

A monolith would still be the better choice if the app were small and one team owned all of it.
It is the wrong choice for these four requirements.

## Trade-offs

Being honest about what this costs:

- **A network call on the order path.** Placing an order now depends on `menu-service` being up.
  If it is down, orders fail. A monolith would just read the map. This is the price of the split,
  and it is why the call is one small, well-defined endpoint.
- **Two things to deploy and monitor.** Two processes, two logs, two ports. That is more
  operational work than one jar, and it needs someone to own it.
- **No shared transaction.** There is no transaction that covers both an order and a menu price.
  Here that is fine: the price is read, then copied into the order as the amount charged, so the
  order stays correct even if the menu changes a second later. Anything that had to write to both
  services would need a saga or an event, which is real extra complexity.
- **In-memory data is per instance.** This is the exercise's simplification, not a design choice:
  two `order-service` instances each have their own `List<Order>`. In production the orders list
  would be a shared database that only `order-service` talks to, and `GET /orders` would return
  all orders no matter which instance served the request.
- **Latency.** One extra hop per order. At this size it is negligible; at a larger size caching
  prices in `order-service` would be the next step, and it would bring back a staleness problem.

## Project structure

```
food-delivery-microservices/
├── pom.xml                     parent POM: Java 17, Spring Boot 3.5.16, two modules
├── menu-service/               Restaurant team
│   ├── pom.xml
│   └── src/main/
│       ├── java/com/example/menu/
│       │   ├── MenuServiceApplication.java   starts the service
│       │   ├── MenuController.java           GET /menu/price
│       │   └── MenuService.java              the menu data (in memory)
│       └── resources/application.properties   server.port=8081
└── order-service/              Orders team
    ├── pom.xml
    └── src/main/
        ├── java/com/example/order/
        │   ├── OrderServiceApplication.java  starts the service, builds the HTTP client
        │   ├── OrderController.java          POST /orders, GET /orders
        │   ├── OrderService.java             the order data (in memory)
        │   ├── Order.java                    one order: customer, item, price
        │   └── MenuClient.java               calls menu-service for a price
        └── resources/application.properties   server.port=8082, menu-service.url
```

There is no shared module on purpose. If both services used one shared `MenuItem` class, they
would be coupled through code, and a change to that class would force a release of both. The
only thing they share is the HTTP contract.

## Endpoints

`menu-service` (port 8081)

| Method | Path | Result |
| --- | --- | --- |
| `GET` | `/menu/price?item=pizza` | `200` and the price, or `404` when the item is not on the menu |

`order-service` (port 8082)

| Method | Path | Result |
| --- | --- | --- |
| `POST` | `/orders?customer=ahmed&item=pizza` | `200` with the charged price, or `400` `Error: not on the menu` |
| `GET` | `/orders` | `200` and the orders stored by this instance |

## How to run

Requirements: Java 17 or newer, Maven 3.9 or newer. No database, no Docker.

Build everything once, from the repo root:

```
mvn clean package
```

Start `menu-service` in the first terminal:

```
java -jar menu-service/target/menu-service-1.0.0.jar
```

It prints `Tomcat started on port 8081`.

Start `order-service` in the second terminal:

```
java -jar order-service/target/order-service-1.0.0.jar
```

It prints `Tomcat started on port 8082`.

Try it:

```
curl "http://localhost:8081/menu/price?item=pizza"
# 120.0

curl -X POST "http://localhost:8082/orders?customer=ahmed&item=pizza"
# Order for pizza costs 120.0 EGP

curl -X POST "http://localhost:8082/orders?customer=ahmed&item=sushi"
# Error: not on the menu

curl "http://localhost:8082/orders"
# [{"customer":"ahmed","item":"pizza","price":120.0}]
```

You can also run either service straight from Maven, from the repo root:

```
mvn -pl menu-service  spring-boot:run
mvn -pl order-service spring-boot:run
```

### Showing that the ordering part scales alone

With `menu-service` still running on 8081, start a second `order-service` on another port:

```
java -jar order-service/target/order-service-1.0.0.jar --server.port=8083
```

It serves the same ordering API on 8083, using the same single `menu-service`:

```
curl -X POST "http://localhost:8083/orders?customer=omar&item=burger"
# Order for burger costs 90.0 EGP
```

That second instance is the whole scaling story: extra ordering capacity without touching the
menu, because `menu-service` never needed to be copied. In a real deployment a load balancer
would sit in front of the `order-service` instances.

`menu-service.url` in `order-service/src/main/resources/application.properties` is where
`order-service` looks for the menu. Change it, or override it at start time with
`--menu-service.url=http://other-host:8081`, when the two services are not on the same machine.
