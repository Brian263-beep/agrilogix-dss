# Stage 11: 25-Day Predictions, Login Security and Audit Trail

## 1. What Stage 11 adds

The DSS can now accept exactly 25 daily operational records from one completed month and produce guidance for the following month.

It also adds:

- Authenticated login.
- PBKDF2-SHA256 password hashing with a unique salt.
- Mandatory replacement of the bootstrap password.
- Temporary account lockout after five failed attempts.
- Role-aware sessions.
- An append-only, SHA-256 hash-chained audit trail.
- An administrator Audit Trail tab.
- Validation of every daily table entry.
- An Executive Overview tab with KPI cards, a management narrative, and a priority action.

## 2. Important modelling rule

The demand LSTM was trained using 12 monthly observations. It must not receive only one month directly.

The DSS therefore:

1. Validates the 25 daily records.
2. Aggregates them into one monthly observation.
3. Loads the preceding 11 months for the same depot and product.
4. Creates the required 12-month LSTM sequence.
5. Predicts demand for the following month.

Stage 12 adds dedicated lagged Random Forest models for storage and efficiency, so the 25-day workflow now uses next-month targets when those saved lagged model files are available.

## 3. Daily aggregation rules

| Daily value | Monthly value supplied to the DSS |
|---|---|
| Demand units | Sum of 25 days |
| Rainfall | Sum of 25 days |
| Selling price | Average |
| Temperature | Average |
| Opening stock | First captured day's available stock |
| Stock for next-month planning | Last captured day's available stock |
| Planned delivery days | Average |
| Truck capacity | Average |
| Trips planned | Sum |
| Fuel price | Average |

## 4. Validation rules

- Exactly 25 rows are required.
- Every row requires all ten values.
- Dates must be valid `YYYY-MM-DD` dates.
- Dates must be unique and belong to one calendar month.
- Quantities, stock, rainfall, delivery days, trips, and prices cannot be negative.
- Temperature must be between -10 C and 55 C.
- Truck capacity must be between 0.1 and 200 tonnes.
- Fuel price must be between USD 0.01 and USD 20 per litre.
- Depot ID and Product ID are mandatory.
- The DSS must find 11 earlier consecutive monthly records for the selected depot and product.

## 5. Run the secure GUI in IntelliJ

1. Open `src/main/java/zw/ac/msu/gmbdss/DecisionSupportGuiApp.java`.
2. Click the green triangle beside `main()`.
3. Select **Run 'DecisionSupportGuiApp.main()'**.
4. Sign in using the first-run account below.
5. Replace the temporary password when prompted.
6. Wait until the status bar confirms that all three models loaded.
7. Open **25-Day Next Month**.
8. Select **Load 25-Day Sample**.
9. Review the 25 rows.
10. Select **Predict Next Month**.
11. Open **Executive Overview** to see the result in management language.

First-run credentials:

```text
Username: admin
Temporary password: ChangeMe@2026
```

The temporary password is stored only as a salted PBKDF2 hash and must be changed before entering the DSS.

## 6. Executive interpretation

The **Executive Overview** presents forecast demand, storage risk, expected distribution efficiency, and data quality. It also provides a short management narrative, the most urgent recommended action, and a methodological note explaining whether dedicated lagged models or fallback scenario models were used.

The overview is module-aware:

- Running **Demand Forecast** updates the demand insight card.
- Running **Storage Hotspot** updates the storage insight card.
- Running **Distribution Efficiency** updates the distribution insight card.
- Running **25-Day Next Month** updates the combined executive outlook card and refreshes the main narrative.

## 7. Audit trail

Administrators can open the **Audit Trail** tab and select **Refresh and Verify Integrity**.

The trail records:

- Login successes and failures.
- Password changes.
- Demand forecasts.
- Hotspot predictions.
- Efficiency predictions.
- Combined 25-day predictions.
- Failures and logout.

Each audit entry includes the previous entry's hash. Changing an older row causes the integrity check to fail.

Runtime security files are stored under:

```text
runtime/security/users.properties
runtime/audit/audit-trail.csv
```

The `runtime` folder is excluded from Git to prevent credentials and operational audit records from being committed.

## 8. Production security limitations

This is an academic desktop prototype. A production GMB deployment should additionally use:

- Active Directory or another central identity provider.
- A managed database instead of local files.
- File-system access controls and encrypted disks.
- Encrypted backups and retention rules.
- Multi-factor authentication.
- Signed application packages.
- Central security monitoring.
- Formal user provisioning and account removal procedures.
