# User Guide: Trades

This section centralizes the user documentation for trading products in Eclipse Tradista, organized by product family and product type.

---

## 📋 Documentation by Product Type

### Commercial
| Product Type | Description |
| :--- | :--- |
| [📦 Commercial Trades](Commercial-Trades-Guide) | Booking, workflow, cash transfer generation, pricing, and cash flow forecasting for Commercial Trades. |

### Security (Repo)
| Product Type | Description |
| :--- | :--- |
| [🔁 GC Repo Trades](GC-Repo-Trades-Guide) | General Collateral Repo booking, workflow, collateral allocation/substitution, partial termination, and pricing. |
| [🔒 Specific Repo Trades](Specific-Repo-Trades-Guide) | Specific Repo booking, workflow, collateral allocation/substitution, partial termination, and pricing. |

---

## Special Role of the `UPDATE` Action

For workflow-managed trades (**Commercial Trades**, **GC Repo Trades**, and **Specific Repo Trades**), Tradista separates **saving business data** from **applying workflow transitions** using an explicit circular **`UPDATE`** action.

### 1. Why a Circular `UPDATE` Action?
* **Workflow-controlled editability**: A trade can only be modified when its current workflow status explicitly allows the **`UPDATE`** action (or **`CREATE`** when creating a new trade).
  * **Commercial Trades**: `UPDATE` is available on `PROFORMA` and `PURCHASE_ORDER` (not on `INVOICED` or `CANCELLED`).
  * **GC Repo & Specific Repo Trades**: `UPDATE` is available on `TO_BE_ALLOCATED` (not on `UNDER_ALLOCATED`, `ALLOCATED`, or `TERMINATED`).
* **Clean audit trail**: Modifying trade fields always produces an event with `appliedAction = "UPDATE"`, while lifecycle transitions (`CONFIRM_ORDER`, `INVOICE`, `CANCEL`, `PRICE`, `REPRICE`, `TERMINATE`) never silently persist unrelated field edits.

### 2. UI Behavior (Web & JavaFX)
* **Automatic read-only mode**: When neither `CREATE` nor `UPDATE` is available for the trade's current status, booking fields are rendered as **read-only labels** instead of editable inputs.
* **Unsaved modifications guard**: When a trade is in an editable status and you have unsaved edits in the form, attempting to apply any action other than `Create` or `Update` triggers a warning asking you to click **Update** first.
