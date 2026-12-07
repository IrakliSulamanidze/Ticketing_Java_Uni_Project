# Event Ticketing System

Computer Programming 2 final project, IE University.

Team: Irakli Sulamanidze, Nikol Danyi-Sárdy, Owen Alderson, Bryan Van Gent

GitHub: https://github.com/IrakliSulamanidze/Ticketing_Java_Uni_Project

## What it is

A ticketing system for a small venue. Organizers create events with a seat map and standing places. Customers hold seats for 10 minutes, pay, and can cancel up to 48 hours before the event. Organizers can see who bought tickets for each event and how much each customer spent at all their events. After the event the venue admin pays the organizer, either with a commission or with a fixed fee, and can see every change in the audit log.

It is a Spring Boot app with a REST API and a small web page for each role. The data is in an H2 database in memory, so it starts empty and the sample data is loaded on every start.

## How to run

You need JDK 21 (Temurin). Newer versions like 24 or 26 do not work with the Mockito version that comes with Spring Boot 3.3 or with our JaCoCo 0.8.12, so the tests fail or print errors. In IntelliJ set the project SDK to 21 in File, Project Structure.

On a Mac you can see your JDKs and switch to 21 for the current terminal like this:

```
/usr/libexec/java_home -V
export JAVA_HOME=$(/usr/libexec/java_home -v 21)
```

Then build, run the tests and start the app:

```
./mvnw verify
java -jar target/IBON_EventTicketing.jar
```

On Windows use `mvnw.cmd verify` instead. The app runs at http://localhost:8080

The coverage report is in target/site/jacoco/index.html after `./mvnw verify`. GitHub Actions also runs `./mvnw verify` on every pull request, and the build fails if the service package has less than 70% line coverage.

## Sample logins

All passwords are pass123.

- anna@example.com and ben@example.com are customers
- laura@example.com and diego@example.com are organizers
- admin@example.com is the venue admin

Laura's Jazz Trio Live already happened and is completed, so the admin can pay her right away. If Laura clicks Buyers on it, she sees Ben with 100.00 for this event and 150.00 for all her events, and Anna with 50.00, which is the 65.00 she paid minus the 15.00 refund. Anna has a ticket for Open Mic, which is less than 48 hours away, so cancelling it shows the error. About a minute after the start Anna also gets the 24 hour reminder for it in notifications.log.

## Where to look

The Java code is in src/main/java/com/ticketing:

- model: the classes saved in the database. BaseEntity is the parent of all of them. User has Customer, Organizer and Admin. Ticket has SeatedTicket and StandingTicket. MoneyTransaction has Payment, Refund and Payout.
- rule: PayoutRule with CommissionPayoutRule and FixedFeePayoutRule
- service: the business rules. SeatHoldService (the seat lock), OrderService (checkout and the 10% group discount), TicketService (cancel and refunds), PayoutService (payouts and the finance summary), EventService (events and the buyers list for organizers), UserService, AuditService and the notification sender
- exception: our own exceptions and GlobalExceptionHandler
- controller and dto: the REST API and what it sends and receives
- config: SecurityConfig for the login and DataLoader for the sample data

The pages are in src/main/resources/static. index.html is the start page, and after sign in each role goes to its own page: customer.html, organizer.html or admin.html. The pages only call the API, so every rule is checked in Java. The tests are in src/test/java/com/ticketing. The diagrams from our report are in docs/diagrams.

## How we used inheritance

We only made a subclass when it really uses something from its parent.

- Every table needs an id, a creation time and equals(), so they are written once in BaseEntity.
- Every user signs in, so the name, email, password and toString() are in User. The subclasses matter because the rest of the code uses them as types. An Event belongs to an Organizer, and an Order and a SeatHold belong to a Customer. Only an Organizer has an IBAN to be paid into. The services check the role with instanceof and a cast.
- Every ticket has a code, a price and a status, and refund() is written once in Ticket. Refunding means "mark it refunded, then free the place", and only the subclass knows what the place is. So releasePlace() and basePrice() are abstract. SeatedTicket frees its seat and StandingTicket frees one standing place.
- A payment, a refund and a payout all have an event and an amount. Each subclass decides the sign in signedAmount(), so the balance of an event is just the sum.

We wrote two interfaces of our own. PayoutRule has two rules, and the admin picks one for each payout. NotificationSender has FileNotificationSender, which writes the messages to notifications.log with try-with-resources instead of sending real emails.

## Errors

All our exceptions extend TicketingException, which extends RuntimeException and keeps the HTTP status. We made them unchecked on purpose, because Spring only rolls back a transaction for unchecked exceptions. For example, if Anna holds 3 seats and the third one is taken, the first two are released too.

GlobalExceptionHandler turns every error from our API into the same JSON body with timestamp, status, error, message and path. A wrong login gets the same fields from Spring's error page. A validation error says which field is wrong, two people changing the same seat or getting the same new order code at the same time get a 409, and anything unexpected becomes a 500 with log.error and a short message. The pages show the message in red.

## Tests

65 unit tests with JUnit 5 and Mockito, written as arrange, act, assert, plus 4 Spring tests that start the whole app or its web layer. They cover the money (checkout totals, the 10% discount, the event balance), the payout rules, the conflicts (a seat held by someone else or sold, standing sold out), the lock (held, released, expired, the job that frees expired holds), who is allowed to do what, the buyers list, the validation and the error handler, and the 24 hour reminder. The service package has more than 90% line coverage.

## Problems we found

- On JDK 26 the Mockito tests failed with "Java 26 is not supported by Byte Buddy". The fix was to use JDK 21, which is also what the guide asks for.
- If the admin clicked Pay twice quickly, the organizer could be paid twice. Now the event has a paidOut flag and a @Version, so a second payout at the same moment fails with a 409 and a later one gets "was already paid out". The button is also disabled while it waits.
- Two customers could take over the same expired seat hold at the same moment. We added @Version to SeatHold, so only the first one wins.
- The 24 hour reminder job ran right at the start, before the sample data was loaded, so the reminder never showed up. It now starts one minute after the app starts.
- Every test run wrote the sample messages into the real notifications.log. The app test now uses a fake NotificationSender.
- Releasing an old hold from the page could free a seat that another customer held by then. Now releasing a hold that already ended gives an error.
- The API let an organizer change the prices of a completed event, only the page hid the button. Now the service checks that the event is still on sale.
- A double click on Pay could buy the standing tickets twice. The Pay and Create event buttons are now disabled while they wait.

## Who did what

- Irakli: project setup and the GitHub Actions build, seat holds, orders and tickets, the customer page, the buyers list for organizers, and he reviewed Owen's and Bryan's pull requests
- Bryan: users and login, the exceptions and the error handler, cancelling and refunds, notifications and reminders, and he reviewed and merged Nikol's last pull request
- Owen: events, seats and the audit log, the sample data, the start page and the organizer page, and he reviewed and merged most of the pull requests
- Nikol: payouts and the payout rules, the admin page and this README
