# SplitSettle

[![CI](https://github.com/atharvnikam187-source/splitsettle/actions/workflows/ci.yml/badge.svg)](https://github.com/atharvnikam187-source/splitsettle/actions/workflows/ci.yml)

A group expense splitter: record who paid for what, see who owes whom, and settle everything in the **fewest payments**.

**Live demo:** https://atharvnikam187-source.github.io/splitsettle/

- **Backend:** Java 17, Spring Boot 3, Spring Data JPA, H2
- **App:** Flutter (Android and web)
- **Core idea:** a greedy debt-simplification algorithm that settles a group of *n* people in at most *n − 1* payments

![Settle-up plan: 4 payments instead of 10](docs/screenshots/settle-up.png)

| Expenses | Mobile |
| --- | --- |
| ![Expenses screen](docs/screenshots/expenses.png) | ![Mobile layout](docs/screenshots/mobile.png) |

## Example

```
Goa trip: Asha paid Rs 3,000 for 3 people, Ravi paid Rs 900 for 2.

Without simplification (every pair settles directly): 3 payments
  Ravi -> Asha  Rs 1,000    Neha -> Asha  Rs 1,000    Neha -> Ravi  Rs 450

SplitSettle: 2 payments
  Neha -> Asha  Rs 1,450    Ravi -> Asha  Rs 550
```

## Features

- Create groups (trip, flat, dinner) with 2–20 members
- Add expenses split equally among any members; delete them
- See each member's net balance ("gets back" or "owes")
- Settle-up plan with the fewest practical payments, and how many it saves
- "Mark paid" records a payment, and balances update instantly

The web demo in `docs/` also has categories, dates, exact-amount splits, undo, and an animated "every pair vs simplified" view.

## Repository layout

```
.
├── src/                 Spring Boot backend (REST API + core algorithm)
├── flutter_app/         Flutter client (Android and web)
├── docs/                Live web demo, served by GitHub Pages
│   └── screenshots/
└── .github/workflows/   CI: backend and Flutter tests on every push
```

## Architecture

```mermaid
flowchart LR
    App["Flutter app<br/>(Android / Web)"] -- "REST + JSON" --> API["GroupController<br/>/api/groups/**"]
    API --> Service["GroupService<br/>(@Transactional)"]
    Service --> Core["core: Money, EqualSplitter,<br/>BalanceCalculator, SettlementCalculator"]
    Service --> Repo["Spring Data JPA"] --> DB[("H2 database")]
```

The `core` package is plain Java with no Spring dependency, so the money logic is easy to unit test and reuse.

## Design decisions

| Decision | Why |
| --- | --- |
| **Money as `long` paise**, never `double` | `0.1 + 0.2 != 0.3` in floating point. Rupee strings are parsed exactly with `BigDecimal` and stored as whole paise. |
| **Remainder-safe equal split** | Rs 100 / 3 becomes 33.34 + 33.33 + 33.33. The leftover paise go to the lowest member ids, so shares always add up to the exact amount and the result is deterministic. |
| **Balances derived from postings, never stored** | Each expense adds its amount to the payer and subtracts each share. Group balances therefore always sum to zero and can't drift out of sync. |
| **Payments stored as expenses** | "Neha paid Asha Rs 1,450" is an expense paid by Neha whose whole share is Asha's. Settling up needs no special-case maths. |
| **Greedy settlement** | Match the largest creditor with the largest debtor; each step clears at least one person, so at most *n − 1* payments, in O(n log n). The true minimum is NP-hard (it needs the largest number of zero-sum subgroups), so greedy is the standard practical choice. |
| **Consistent error JSON** | Every error returns `{status, error, message}`, so the app can show the message as it is. |

## API

| Method | Endpoint | Purpose |
| --- | --- | --- |
| POST | `/api/groups` | Create a group `{name, members: [..]}` |
| GET | `/api/groups` | List groups |
| GET | `/api/groups/{id}` | Group with members |
| DELETE | `/api/groups/{id}` | Delete a group |
| GET | `/api/groups/{id}/expenses` | List expenses and payments |
| POST | `/api/groups/{id}/expenses` | Add `{description, amount: "1250.50", paidBy, participants: [..]}` |
| DELETE | `/api/groups/{id}/expenses/{expenseId}` | Delete an expense |
| POST | `/api/groups/{id}/payments` | Record a payment `{from, to, amount}` |
| GET | `/api/groups/{id}/balances` | Net balance per member, in paise |
| GET | `/api/groups/{id}/settlements` | Simplified settle-up plan |

## Run it

### 1. Backend

Needs Java 17+ and Maven (or open the folder in IntelliJ IDEA and run `SplitSettleApplication`).

```bash
mvn spring-boot:run
```

The API runs at http://localhost:8080. Data is kept in `./data`; delete that folder to start fresh.

### 2. Flutter app

Needs the Flutter SDK. The repo contains `lib/` and `test/`; `flutter create` adds the platform folders once.

```bash
cd flutter_app
flutter create --platforms=android,web .
flutter pub get
flutter run -d chrome
```

**Android emulator:** the app calls `http://10.0.2.2:8080` (the emulator's address for your computer). Android blocks plain HTTP by default, so for local testing add `android:usesCleartextTraffic="true"` to the `<application>` tag in `android/app/src/main/AndroidManifest.xml`.

**Real phone on the same Wi-Fi:** also add `<uses-permission android:name="android.permission.INTERNET"/>` to that manifest, then run with your PC's IP address:

```bash
flutter run --dart-define=API_URL=http://192.168.1.5:8080
```

### 3. Web demo

Open `docs/index.html` in a browser. It is a standalone version of the app that runs the same settlement algorithm in JavaScript, with sample groups and data saved in the browser.

## Tests

```bash
mvn test                         # backend
cd flutter_app && flutter test   # app
```

- `SettlementCalculatorTest`: chains, edge cases, and 200 random groups that must always settle to exactly zero in at most n − 1 payments
- `MoneyAndSplitTest`: exact rupee parsing, no lost paise when splitting, balances summing to zero
- `GroupApiTest`: the full flow over HTTP (create group, add expenses, settle up, everyone at zero) plus validation errors
- Flutter: rupee formatting with Indian digit grouping, and widget tests with a mocked API

## Possible next steps

- Unequal splits (exact amounts, percentages, shares) in the backend and Flutter app
- User accounts with JWT and group invites
- PostgreSQL with Flyway migrations and Docker Compose
- Multi-currency support with exchange rates stored per expense

## License

MIT
