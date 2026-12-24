# User Guide: Ratings Management (Ticket 321)

This document describes the concepts and management of **Ratings** (financial credit ratings) associated with financial products (Bonds, Equities, etc.) within Eclipse Tradista.

---

## 1. Key Concepts

### A. Rating Agency
A rating agency is an entity (e.g., Standard & Poor's, Moody's, Fitch) responsible for assigning risk assessment grades to financial assets or issuers. `RatingAgency` implements `Deactivatable` (`WorkflowObject`), meaning its lifecycle (`ACTIVE` / `INACTIVE`) is managed by the `Deactivatable` workflow.

### B. Rating
A rating is a code or score (e.g., AAA, AA+, B-) representing the risk level of a financial product. Each rating is linked to a specific rating agency.

### C. Ratable
The `Ratable` interface represents any financial product that can be evaluated and rated by a rating agency. Currently, the following securities implement this interface and can be assigned ratings:
* **Bonds**
* **Equities**

### D. Rating Assignment
This defines the relationship established between a financial product (`Ratable`), a specific `Rating` from an agency, and a validity period defined by:
* A mandatory start date (**Valid From**)
* An optional end date (**Valid To**)

---

## 2. User Interface & Features

### A. Managing Agencies and Ratings (Web & GUI)
Administrators can configure and manage the repository of agencies and their associated ratings via the dedicated Rating Agency management screen.
* **Creating an Agency**: Allows adding a new agency (e.g., "Fitch"), which transitions from `DRAFT` to `ACTIVE` via the `CREATE` workflow action.
* **Adding Ratings**: Allows entering valid rating codes for an active agency (e.g., "AAA", "AA", "A") along with an optional description.
* **Deactivation & Reactivation (Workflow)**:
  * An active agency can be deactivated (`DEACTIVATE` → `INACTIVE`) via the workflow action control.
  * Deactivating an agency prevents adding or editing its ratings, rejects new rating assignments for that agency, and hides it from new assignment dropdowns, while preserving all existing historical assignments unmodified.
  * Inactive agencies remain listed in the administration screen (e.g., `Fitch (INACTIVE)`) and can be reactivated (`ACTIVATE` → `ACTIVE`) at any time.
* **Deletion**:
  * Physical deletion of a rating if it is not currently used in any rating assignment.
  * Physical deletion of an agency only if none of its ratings are referenced by any rating assignment (unreferenced ratings are removed along with the agency). If assignments exist, deletion is refused and the administrator is prompted to deactivate the agency instead.

### B. Assigning Ratings to Securities (Bond / Equity)
When entering or editing a Bond or an Equity, a **Ratings** tab is available in the product definition screen:

1. **Associate a New Rating**:
   * Select the agency and the desired rating from the dropdown list.
   * Specify the mandatory start date (**Valid From**).
   * Optionally specify an end date (**Valid To**).
   * Click **Add** to save and link the rating to the security.

2. **View History**:
   * The tab displays a summary table of all ratings assigned to the product over time.

3. **Remove a Rating**:
   * Select the assignment in the table and click **Remove**.
