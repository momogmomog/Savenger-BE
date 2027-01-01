# Savanger Budget Permission System

This document describes the architecture, hierarchy, rules, database schema, and API contract of the budget-scoped permission system in **Savanger-BE**.

---

## 1. Overview

Savanger uses a **Hierarchical Permission-Based Access Control (PBAC)** model scoped per **Budget**, paired with optional **Transaction Category Restrictions** and built-in **Role Presets** for quick assignment in the UI.

- Every authenticated user can create a budget and automatically becomes its **Owner** (`budgets.owner_id`).
- Owners (and authorized delegated participants with `MANAGE_PARTICIPANTS`) can invite other users as **Participants** and configure their permissions and optional category restrictions.
- **Least privilege by default**: any newly added or migrated participant without explicitly chosen permissions receives `VIEW_BUDGET` (**Viewer / FYI** read-only access).
- **Write-restricted, full budget visibility**: restricted participants can always view the budget's balance, statistics, analytics, categories, tags, revisions, and ledger transactions; category and transaction-type restrictions govern **write/mutation** operations only.

---

## 2. Permission Hierarchy (`BudgetPermission`)

Each `BudgetPermission` optionally points to a superior `parent` permission. Holding any parent permission **automatically grants all of its descendants** (evaluated via `BudgetPermission#isContainedIn`). `OWNER` sits at the root of the tree, is implicitly held by `budget.ownerId`, and can **never** be assigned to a participant.

```mermaid
flowchart TD
    OWNER["OWNER (implicit, non-assignable)"]

    OWNER --> VIEW_BUDGET
    OWNER --> EDIT_BUDGET
    OWNER --> MANAGE_PARTICIPANTS
    OWNER --> PERFORM_REVISION
    OWNER --> MANAGE_CATEGORIES
    OWNER --> MANAGE_TAGS

    OWNER --> MANAGE_PREPAYMENTS
    MANAGE_PREPAYMENTS --> PAY_PREPAYMENTS

    OWNER --> MANAGE_RECURRING_TRANSACTIONS
    MANAGE_RECURRING_TRANSACTIONS --> EXECUTE_RECURRING_TRANSACTIONS

    OWNER --> MANAGE_DEBTS
    MANAGE_DEBTS --> PAY_DEBTS

    OWNER --> MANAGE_TRANSFERS
    MANAGE_TRANSFERS --> EXECUTE_TRANSFERS

    OWNER --> TRANSACTIONS_OG
    TRANSACTIONS_OG --> CREATE_TRANSACTION
    CREATE_TRANSACTION --> CREATE_EXPENSE_TRANSACTION
    CREATE_TRANSACTION --> CREATE_INCOME_TRANSACTION
    TRANSACTIONS_OG --> EDIT_ANY_TRANSACTIONS
    EDIT_ANY_TRANSACTIONS --> EDIT_OWN_TRANSACTIONS
    TRANSACTIONS_OG --> DELETE_ANY_TRANSACTIONS
    DELETE_ANY_TRANSACTIONS --> DELETE_OWN_TRANSACTIONS
```

### Permission Reference

| Permission | Parent | Group | Grants |
|---|---|---|---|
| `OWNER` | — | `OWNER` | Implicit for `budget.ownerId`; full unrestricted control (cannot be assigned). |
| `VIEW_BUDGET` | `OWNER` | `GENERAL` | Read-only access to budget, statistics, transactions, analytics, categories, tags, revisions, prepayments, recurring transactions, debts, and transfers. Always present for every participant. |
| `EDIT_BUDGET` | `OWNER` | `BUDGET` | Update budget settings (`PUT /budgets/{id}` — name, active flag, balance, cap, RRule, autoRevise). |
| `MANAGE_PARTICIPANTS` | `OWNER` | `BUDGET` | Add, edit, and remove budget participants (subject to strict anti-escalation rules for non-owners). |
| `PERFORM_REVISION` | `OWNER` | `BUDGET` | Create budget revisions (`POST /revisions`). |
| `MANAGE_CATEGORIES` | `OWNER` | `STRUCTURE` | Create and update categories (`POST /categories`, `PUT /categories/{id}`). |
| `MANAGE_TAGS` | `OWNER` | `STRUCTURE` | Create and update tags (`POST /tags`, `PUT /tags/{id}`). |
| `MANAGE_PREPAYMENTS` | `OWNER` | `AUTOMATION` | Create and update prepayments (`POST /prepayments`, `PUT /prepayments/{id}`), plus `PAY_PREPAYMENTS`. |
| `PAY_PREPAYMENTS` | `MANAGE_PREPAYMENTS` | `AUTOMATION` | Pay prepayment installments (`POST /prepayments/pay/{rTransactionId}` and prepayment-linked recurring executions). |
| `MANAGE_RECURRING_TRANSACTIONS` | `OWNER` | `AUTOMATION` | Create and update recurring transactions (`POST/PUT /recurring-transactions`), plus `EXECUTE_RECURRING_TRANSACTIONS`. |
| `EXECUTE_RECURRING_TRANSACTIONS` | `MANAGE_RECURRING_TRANSACTIONS` | `AUTOMATION` | Execute regular recurring transactions (`POST /recurring-transactions/{id}/execute`). |
| `MANAGE_DEBTS` | `OWNER` | `CROSS_BUDGET` | Create debts (`POST /debts`) on both budgets, plus `PAY_DEBTS`. |
| `PAY_DEBTS` | `MANAGE_DEBTS` | `CROSS_BUDGET` | Repay debts (`POST /debts/{id}/pay` and debt-linked recurring executions) on both budgets. |
| `MANAGE_TRANSFERS` | `OWNER` | `CROSS_BUDGET` | Create/disable transfer links (`PUT /transfers`, `DELETE /transfers/{id}`), revert transfers (`DELETE /transfers/transactions/{id}`), plus `EXECUTE_TRANSFERS`. |
| `EXECUTE_TRANSFERS` | `MANAGE_TRANSFERS` | `CROSS_BUDGET` | Execute transfer transactions (`POST /transfers/transactions`) on both budgets. |
| `TRANSACTIONS_OG` | `OWNER` | `TRANSACTIONS` | Full non-system transaction control (create, edit any, delete any). |
| `CREATE_TRANSACTION` | `TRANSACTIONS_OG` | `TRANSACTIONS` | Create both `EXPENSE` and `INCOME` transactions. |
| `CREATE_EXPENSE_TRANSACTION` | `CREATE_TRANSACTION` | `TRANSACTIONS` | Create `EXPENSE` transactions. |
| `CREATE_INCOME_TRANSACTION` | `CREATE_TRANSACTION` | `TRANSACTIONS` | Create `INCOME` transactions. |
| `EDIT_ANY_TRANSACTIONS` | `TRANSACTIONS_OG` | `TRANSACTIONS` | Edit any user's non-system transaction in the budget (implies `EDIT_OWN_TRANSACTIONS`). |
| `EDIT_OWN_TRANSACTIONS` | `EDIT_ANY_TRANSACTIONS` | `TRANSACTIONS` | Edit only transactions created by the current user (`transaction.userId == currentUser.id`). |
| `DELETE_ANY_TRANSACTIONS` | `TRANSACTIONS_OG` | `TRANSACTIONS` | Delete any user's non-system transaction in the budget (implies `DELETE_OWN_TRANSACTIONS`). |
| `DELETE_OWN_TRANSACTIONS` | `DELETE_ANY_TRANSACTIONS` | `TRANSACTIONS` | Delete only transactions created by the current user (`transaction.userId == currentUser.id`). |

---

## 3. Built-in Role Presets (`BudgetRolePreset`)

Presets provide convenient templates in the UI and API (`rolePreset` field). The backend resolves a participant's effective `rolePreset` dynamically by matching their expanded effective permissions (and returning `CUSTOM` whenever category restrictions are set or permissions do not match a preset).

| Preset | Assignable | Assigned Permissions |
|---|:---:|---|
| `OWNER` | No | `OWNER` (implicit for budget creator) |
| `VIEWER` | Yes | `VIEW_BUDGET` |
| `EXPENSE_CONTRIBUTOR` | Yes | `VIEW_BUDGET`, `CREATE_EXPENSE_TRANSACTION`, `EDIT_OWN_TRANSACTIONS`, `DELETE_OWN_TRANSACTIONS` |
| `CONTRIBUTOR` | Yes | `VIEW_BUDGET`, `CREATE_TRANSACTION`, `EDIT_OWN_TRANSACTIONS`, `DELETE_OWN_TRANSACTIONS`, `EXECUTE_RECURRING_TRANSACTIONS`, `PAY_PREPAYMENTS` |
| `MANAGER` | Yes | `VIEW_BUDGET`, `EDIT_BUDGET`, `MANAGE_PARTICIPANTS`, `PERFORM_REVISION`, `MANAGE_CATEGORIES`, `MANAGE_TAGS`, `MANAGE_PREPAYMENTS`, `MANAGE_RECURRING_TRANSACTIONS`, `MANAGE_DEBTS`, `MANAGE_TRANSFERS`, `TRANSACTIONS_OG` |
| `CUSTOM` | Display-only | Any custom permission combination or any participant with category restrictions |

---

## 4. Transaction Scoping & System Integrity Locks

### Category Scope (`allowedCategoryIds`)
Each participant can optionally have a set of `allowedCategoryIds` (all validated to belong to the target budget):
- **Empty set**: unrestricted across all categories of the budget.
- **Non-empty set**: applies to all transaction mutations (`POST /transactions`, `PUT /transactions/{id}`, `DELETE /transactions/{id}`, and regular `POST /recurring-transactions/{id}/execute`).
  - On **edit**, **both** the transaction's existing `categoryId` and the new `dto.categoryId` must be in `allowedCategoryIds`.

### Transaction Type Scope
- **Create**: `EXPENSE` requires `CREATE_EXPENSE_TRANSACTION`; `INCOME` requires `CREATE_INCOME_TRANSACTION`.
- **Edit / Delete / Execute Recurring**:
  - If the user holds `CREATE_EXPENSE_TRANSACTION` without `CREATE_INCOME_TRANSACTION`, they are restricted to `EXPENSE` transactions (cannot edit/delete an `INCOME` or flip `EXPENSE` → `INCOME`).
  - If the user holds `CREATE_INCOME_TRANSACTION` without `CREATE_EXPENSE_TRANSACTION`, they are restricted to `INCOME` transactions.
  - If the user holds both (or holds neither create permission, e.g., an audit/edit-only role), both `EXPENSE` and `INCOME` are permitted for edit/delete.

### Hard System Integrity Locks (Enforced Even for Owners)
To protect ledger consistency, the following rules are enforced regardless of permissions (returning **HTTP `400`** with `ERR_0026`):
1. `TransactionType.COMPENSATE` cannot be used in user-submitted create/edit transaction or recurring transaction payloads.
2. Transactions that are **revised** (`revisionId != null`), tied to a **debt** (`debtId != null`), tied to a **prepayment** (`prepaymentId != null`), tied to a **transfer** (`transferTransactionId != null`), or of type `COMPENSATE` cannot be directly edited or deleted via `/transactions/{id}`. Transfer transactions must be reverted via `DELETE /transfers/transactions/{id}`.
3. A transaction's `budgetId` is immutable on edit (`ERR_0024` if changed).

---

## 5. Cross-Budget Operations (Debts & Transfers)

Because Debts and Transfers link **two** budgets, two distinct rules apply:

### Mutations (Strict Two-Budget Enforcement)
- `POST /debts` → requires `MANAGE_DEBTS` on **both** `lenderBudgetId` and `receiverBudgetId`.
- `POST /debts/{id}/pay` (and debt-linked recurring execution) → requires `PAY_DEBTS` on **both** budgets.
- `PUT /transfers` and `DELETE /transfers/{id}` → require `MANAGE_TRANSFERS` on **both** `sourceBudgetId` and `receiverBudgetId`.
- `POST /transfers/transactions` → requires `EXECUTE_TRANSFERS` on **both** budgets.
- `DELETE /transfers/transactions/{id}` (revert) → requires `MANAGE_TRANSFERS` on **both** budgets.

### Reads (One-Sided Visibility with Counterparty Sanitization)
When a participant belongs to Budget A but **not** Budget B:
- `GET /debts/{id}` and `POST /debts/search` return the Debt if the user has `VIEW_BUDGET` on **at least one** of the two budgets.
- `POST /transfers/search` (given `sourceBudgetId` where user has `VIEW_BUDGET`) and `GET /transfers/transactions/{id}` (user has `VIEW_BUDGET` on at least one side) return the Transfer / TransferTransaction.
- For any budget the user is **not** a member of:
  - Its `BudgetSimpleDto` is sanitized down to `{ id, budgetName, accessible: false }`—all sensitive fields (`balance`, `budgetCap`, `recurringRule`, `dateStarted`, `dueDate`, `ownerId`, `active`, `autoRevise`) are stripped (`null`).
  - On `TransferTransactionDto`, the external side's transaction has private fields (`comment`, `categoryId`, `userId`) nulled out.
  - Action capability hints (`canPay` on `DebtDto`, `canExecute` / `canManage` on `TransferSimpleDto`, `canRevert` on `TransferTransactionDto`) are computed server-side so the UI can hide/disable unavailable actions cleanly.

---

## 6. Delegated Participant Management & Anti-Escalation Rules

When a **non-owner** participant holds `MANAGE_PARTICIPANTS`, the following strict anti-escalation rules are enforced (`403 ERR_0025` on violation):

1. **Owner is untouchable**: nobody can assign, modify, or remove `budget.ownerId`, and `OWNER` can never be assigned (`400 ERR_0027`).
2. **No self-modification**: a non-owner cannot modify or remove themselves.
3. **No `MANAGE_PARTICIPANTS` delegation chain**: only the budget Owner can grant or revoke `MANAGE_PARTICIPANTS`, and only the Owner can edit or remove a participant who holds `MANAGE_PARTICIPANTS`.
4. **Permission subset rule**: a delegated manager can only grant permissions they themselves hold (`requested.isContainedIn(actorPermissions)`), and cannot edit or remove a participant who currently holds any permission the actor lacks.
5. **Category subset rule**: if a delegated manager is restricted to `allowedCategoryIds`, they cannot grant unrestricted access (`[]`) or categories outside their own `allowedCategoryIds`, nor edit/remove a participant with broader category access than theirs.

---

## 7. Database Schema & Migration (`V19.0`)

Migration file: `src/main/resources/db/migration/V19.0__Add_Budget_Permissions.sql`

- **`budgets_participants`**: membership join table `(budget_id, user_id)` with `NOT NULL` and `UNIQUE (budget_id, user_id)`.
- **`budget_participant_permissions`**: `(id, budget_id, user_id, permission)` with `UNIQUE (budget_id, user_id, permission)` and cascading FKs to `budgets` and `users`.
- **`budget_participant_allowed_categories`**: `(id, budget_id, user_id, category_id)` with `UNIQUE (budget_id, user_id, category_id)` and cascading FKs to `budgets`, `users`, and `categories`.
- All pre-existing rows in `budgets_participants` are automatically migrated to `VIEW_BUDGET`.

---

## 8. API Contract & HTTP Error Codes

### New / Updated Endpoints
- `GET /budgets/permissions/metadata` — returns all `BudgetPermission` definitions (parent, group, label, description, assignable) and `BudgetRolePreset` templates.
- `POST /budgets/{id}/participants` — assigns a participant with optional `rolePreset`, `permissions`, and `allowedCategoryIds` (defaults to `VIEWER` / `VIEW_BUDGET`).
- `PUT /budgets/{id}/participants` — updates an existing participant's `rolePreset`, `permissions`, and `allowedCategoryIds`.
- `DELETE /budgets/{id}/participants` — removes a participant and deletes their stored permissions and category restrictions.
- `BudgetFullDto` now includes:
  - `participants`: `List<BudgetParticipantDto>` (`id`, `username`, `rolePreset`, `permissions`, `effectivePermissions`, `allowedCategoryIds`)
  - `currentUserAccess`: `BudgetAccessDto` (`owner`, `rolePreset`, `permissions`, `effectivePermissions`, `allowedCategoryIds`, `allowedTransactionTypes`)
- `BudgetSimpleDto` now includes `accessible` (default `true`, `false` when sanitized) and `currentUserAccess`.

### HTTP Error Codes
| Error Code | HTTP Status | Meaning |
|---|:---:|---|
| `ERR_0025` | `403 Forbidden` | Authenticated user lacks required budget permission, category/type scope, or violated anti-escalation rules. |
| `ERR_0026` | `400 Bad Request` | Attempted to use `COMPENSATE` type or directly edit/delete a revised, debt, prepayment, transfer, or compensate transaction. |
| `ERR_0027` | `400 Bad Request` | Invalid permission configuration (e.g., assigning `OWNER`, targeting owner, categories from another budget, non-participant target). |
| `ERR_0028` | `400 Bad Request` | Target budget is inactive (`active = false`) for an operation requiring an active budget. |
| `ERR_0004`–`ERR_0019` | `404 Not Found` | Requested entity (budget, category, tag, transaction, revision, debt, transfer, etc.) does not exist. |
