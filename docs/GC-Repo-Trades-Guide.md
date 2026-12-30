# User Guide: GC Repo Trades

This guide explains how to book, manage, price, allocate collateral, and handle lifecycle actions for **GC Repo Trades** in Eclipse Tradista (Web dashboard).

![GC Repo Trade Screen](images/gc_repo_trade_screen.jpg)

---

## 1. Overview & Trade Structure

A **General Collateral (GC) Repo Trade** is a repurchase agreement secured by any eligible security belonging to a configured **GC Basket**, rather than a single pre-agreed security.

### Main Fields
* **Book & Counterparty**: The accounting book and counterparty for the repo.
* **GC Basket**: The basket of eligible securities that can be used as collateral.
* **Currency**: The currency of the cash leg.
* **Direction (`BUY` / `SELL`)**:
  * **`BUY`**: Reverse repo (lend cash, receive collateral).
  * **`SELL`**: Repo (borrow cash, post collateral).
* **Cash Amount**: Principal cash amount of the opening leg (integer precision).
* **Fixed / Floating Rate**:
  * **Fixed**: Uses **Repo Rate** (%).
  * **Floating**: Uses **Index Name**, **Index Tenor**, and **Index Offset** (bps/points).
* **Margin Rate**: Haircut/margin percentage applied to collateral valuation.
* **Trade Date**, **Start Date**, and **End Date**: Booking date, opening leg settlement date, and closing leg maturity date.
* **Contractual Flags**:
  * **Right of Substitution**: Allows replacing posted collateral during the life of the repo.
  * **Right of Reuse**: Allows the collateral receiver to reuse/rehypothecate the collateral.
  * **Cross Currency Collateral**: Allows posting collateral in a currency different from the cash leg.
  * **Terminable on Demand** & **Notice Period**: Enables open/callable repos with a required notice period (in days).

---

## 2. Workflow

Each GC Repo Trade follows the **`GCRepo`** workflow:

```mermaid
stateDiagram-v2
    [*] --> DRAFT
    DRAFT --> TO_BE_ALLOCATED : CREATE
    TO_BE_ALLOCATED --> TO_BE_ALLOCATED : UPDATE
    TO_BE_ALLOCATED --> IsAllocated : PRICE
    state IsAllocated <<choice>>
    IsAllocated --> ALLOCATED : Allocated
    IsAllocated --> UNDER_ALLOCATED : Under-allocated
    UNDER_ALLOCATED --> IsAllocated : ALLOCATE
    UNDER_ALLOCATED --> IsAllocated : REPRICE
    ALLOCATED --> IsAllocated : REPRICE
    ALLOCATED --> IsAllocated : PARTIALLY_TERMINATE
    ALLOCATED --> IsAllocated : SUBSTITUTE
    ALLOCATED --> TERMINATED : TERMINATE
    TERMINATED --> [*]
```

* When creating a new trade, clicking **Create** applies **`CREATE`** and moves the trade from **`DRAFT`** to **`TO_BE_ALLOCATED`**.
* While in **`TO_BE_ALLOCATED`**, the trade can be edited and saved using **`UPDATE`** (circular transition). For full details on how `UPDATE` works across Tradista, see the [Special Role of the `UPDATE` Action](Trades-User-Guide#special-role-of-the-update-action).
* Actions **`PRICE`**, **`REPRICE`**, and **`TERMINATE`** are pure workflow transitions: they operate strictly on the persisted trade and do not persist unsaved form modifications.
* Actions **`ALLOCATE`**, **`SUBSTITUTE`**, and **`PARTIALLY_TERMINATE`** are targeted lifecycle operations executed through dedicated backend methods:
  * **`ALLOCATE`**: Adds eligible collateral securities from the GC Basket to cover the repo.
  * **`SUBSTITUTE`**: Replaces currently allocated collateral securities with other eligible securities.
  * **`PARTIALLY_TERMINATE`**: Reduces the cash amount by the specified partial termination amount.
* When the trade is in a status where neither `CREATE` nor `UPDATE` is available (e.g., `UNDER_ALLOCATED`, `ALLOCATED`, `TERMINATED`), booking fields are displayed as **read-only labels** (preserving numeric and date formatting).

> [!NOTE]
> If you modify a trade field while in an editable status (`TO_BE_ALLOCATED`) and then try to apply another action (such as **Price**), the UI warns you to click **Update** first so unsaved changes are never silently discarded.

---

## 3. Collateral Management & Transfers

The **Collateral** tab allows you to view currently allocated collateral, add eligible securities from the GC Basket, remove securities during substitution, and trigger collateral optimization.

* **Cash Settlement & Returned Cash + Interest**: Generated and updated based on opening/closing leg terms and partial terminations.
* **Collateral Settlement & Returned Collateral**: Created or updated when the repo is allocated, substituted, or updated.

---

## 4. Pricing, Pricer Measures & Analysis

Pricing uses the **`Default GCRepo Pricer`** and evaluates the trade as of the selected **Pricing Date** and **Pricing Currency** using the configured **Pricing Parameter** set.

### Available Pricer Measures

#### 1. `COLLATERAL_MARK_TO_MARKET` (Method: `mtm`)
Calculates the total Mark-to-Market (MTM) value of all currently allocated collateral securities as of the **Pricing Date**.
* **Calculation**: Sums `price × quantity` across all allocated securities using the **Collateral Quote Set** configured in the Processing Org's `CollateralManagement` defaults (`CLOSE` price, falling back to `LAST` price; `BOND_PRICE` for bonds, `EQUITY_PRICE` for equities).
* **Currency conversion**: Security contributions in another currency are converted to the trade currency using the Collateral Quote Set; if the **Pricing Currency** differs from the trade currency, the total MTM is converted using the FX curve from the Pricing Parameter set (or quotes from its Quote Set).

#### 2. `EXPOSURE` (Method: `exposure`)
Measures the credit/collateralization exposure between the collateral value and the accrued borrowed cash value as of the **Pricing Date**.
* **Cash value**:
  $$\text{Cash Value} = \text{Amount} + \text{Accrued Interest}(\text{ACT/360})$$
  * For a **fixed** repo rate, uses `repoRate / 100`.
  * For a **floating** repo rate, uses the index closing quote from the Collateral Quote Set on or before today, or the forward rate from the Pricing Parameter's **Index Curve** for future dates.
* **Collateral value (margin-adjusted)**:
  $$\text{Collateral Value} = \frac{\text{Collateral MTM}}{\text{Margin Rate} / 100}$$
  *(By convention, a 5% margin is stored as `105`.)*
* **Direction sign**:
  * **`BUY`**: `Collateral Value − Cash Value`
  * **`SELL`**: `Cash Value − Collateral Value`
* **Currency conversion**: Converted from the trade currency to the **Pricing Currency** if they differ.

#### 3. `DELTA` (Method: `delta`)
Approximates the sensitivity of the repo trade value to changes in the value of its allocated collateral.
* **Calculation**:
  $$\text{Delta} = \frac{\text{Repo Value}(\text{pricingDate}) - \text{Repo Value}(\text{settlementDate})}{\Delta \text{Collateral Value}}$$
  where repo values use `discountedPayments` (in the Pricing Currency) and collateral price variations compare each security's price as of the Pricing Date (`CLOSE` for past dates, `LAST` for today, model price for future dates: Bond clean price via DCF / Equity price) against its `CLOSE` price on the settlement date.
* **Constraints**:
  * **Pricing Date** must be strictly after the **Settlement Date**.
  * Requires a discount curve for the trade currency in the Pricing Parameter set.
  * Requires allocated collateral and a non-zero total collateral price variation.

#### 4. `CONVEXITY` (Method: `approximated`)
Computes an approximated convexity measure for the repo trade.
* **Calculation**:
  $$\text{Convexity} = \frac{T^2 + T}{(1 + r)^2}$$
  where `T` is the trade duration in years (`settlementDate` to `endDate`), and `r` is the interest rate estimated from the trade currency's **Discount Curve** (discount factor / 100 on or before today, or forward rate / 100 between `pricingDate` and `endDate` for future dates).
* **Constraints**:
  * **Pricing Date** must be strictly after the **Settlement Date** and cannot be before the current date.
  * Requires a discount curve for the trade currency in the Pricing Parameter set.

#### 5. `REALIZED_PNL` (Method: `realizedPayments`) — *Default Realized PnL*
Sums cash flows that have already occurred on or before the **Pricing Date**, converted to the **Pricing Currency**.
* **Before Settlement Date**: Returns `0`.
* **On or after Settlement Date**: Includes the opening leg cash amount (rebuilt with any partial terminations so it reflects the initial nominal; positive for `BUY`, negative for `SELL`).
* **On or after End Date** (for term repos): Adds the closing leg payment (`principal + interest`, `ACT/360`; negative for `BUY`, positive for `SELL`).
* **Partial terminations**: Adjusts the realized PnL for recorded partial terminations.

#### 6. `UNREALIZED_PNL` (Method: `discountedPayments`) — *Default Unrealized PnL*
Sums the present value (discounted using the trade currency's **Discount Curve**, `ACT/360`) of future opening and closing leg cash flows, converted to the **Pricing Currency**.
* **On or after End Date** (for term repos): Returns `0` (all PnL is already realized).
* **Opening leg**: Discounted if both today and the **Pricing Date** are before the **Settlement Date** (positive for `BUY`, negative for `SELL`).
* **Closing leg**: Discounted if the repo has an **End Date** in the future (negative for `BUY`, positive for `SELL`).
* **Constraints**: Requires a discount curve for the trade currency in the Pricing Parameter set.

#### 7. `PNL` (Method: `defaultPNL`) — *Default PnL*
Total profit and loss of the trade as of the **Pricing Date** in the **Pricing Currency**:
$$\text{PNL} = \text{REALIZED\_PNL} + \text{UNREALIZED\_PNL}$$

### Book Panel, Cashflows Forecast & AI Analysis
* **Cashflows Forecast**: Generates opening leg, partial termination, and closing leg cash flows (with optional discounting if a discount curve is configured). Not available for open repos (no End Date) or when the Pricing Date is on/after the End Date.
* **Book Panel**: Displays the current book composition (Cash / Product) and allows triggering AI-powered book analysis.
* Long-running analysis actions display loading indicators (skeletons or blocked panel overlays) and report errors via dedicated message areas without cluttering success flows.
