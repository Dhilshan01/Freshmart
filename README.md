# FreshMart Grocery Delivery System (CI6115)

Java 17 console application for the FreshMart case study. Student ID: K2635751.

## Run
- NetBeans: File > Open Project > select this folder (Maven project), then Run (F6).
- Terminal: `mvn exec:java`, or `mvn package` then `java -jar target/FreshMart-1.0.jar`.

Demo logins: admin / admin123 (administrator); nimal@example.com / nimal123 and ayesha@example.com / ayesha123 (customers).

## Test
- NetBeans: right-click the project > Test, or run `src/test/java/com/freshmart/AllTests.java`.
- Terminal: `mvn test` (62 JUnit 4 tests, including DesignPatternTest).

## Layout
- `src/main/java/com/freshmart/` – model, billing, repository, service, ui, util, exception packages
- `src/test/java/com/freshmart/` – JUnit tests
- `uml/` – `freshmart.puml` (PlantUML source), rendered class diagrams (PNG and SVG) and the flow chart (`flowchart_part1/2`)

## Design patterns
- Builder: `model/OrderBuilder.java`
- Observer: `observer/OrderObserver.java`, `observer/OrderActivityLog.java`, `model/Customer.java`, `model/Order.java`
- Strategy: `billing/DiscountPolicy.java`, `DeliveryFeePolicy.java`, `TaxPolicy.java` and their implementations
- State: `state/` (OrderState and one class per stage), used by `model/Order.java`
- Decorator: `billing/decorator/` (Bill, ProductTotalBill, BillDecorator and the three decorators), assembled in `BillingService.buildBill()`
