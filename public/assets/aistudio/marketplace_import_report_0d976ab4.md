# Marketplace import - reconciliation report

All amounts in EGP. "Source" = straight from the exported files; "ERP" = what is now in the database. A difference of 0.00 means it ties out exactly.

## Amazon Egypt (01 Dec 2024 - 30 Oct 2026)

| Check | Source | ERP | Difference |
|---|---:|---:|---:|
| Order lines -> order items | 3,450 | 3,450 | 0 |
| Non-order rows -> ledger rows | 3,443 | 3,443 | 0 |
| Units on order lines | 3,708 | 3,708 | 0 |
| Product sales on order lines | 5,281,349.49 | 5,281,349.49 | 0.00 |
| Refunded units -> units marked returned on an order line | 515 | 513 | -2 |
| Statement total (orders+refunds net + ledger) | 57,247.19 | 57,247.19 | 0.00 |

Orders imported: **3,422** (2,940 delivered, 5 partly returned, 477 fully returned). Ledger rows: **3,443**. Listings: **656**.

## Jumia (04 Dec 2024 - 26 Oct 2026)

| Check | Source | ERP | Difference |
|---|---:|---:|---:|
| Order items (unique) -> order items | 284 | 284 | 0 |
| Non-order transactions -> ledger rows | 497 | 497 | 0 |
| Item price credited | 394,348.98 | 394,348.98 | 0.00 |
| Items marked returned | 31 | 31 | 0 |
| Statement total (orders net + ledger) | 264,240.96 | 264,240.96 | 0.00 |

The five Jumia files overlap heavily: 2,532 rows collapse to 1,431 unique transactions (matched on Transaction Number, amounts identical). Orders imported: **262** (237 delivered, 2 partly returned, 23 fully returned). Ledger rows: **497**. Listings: **120**.

## Noon (31 Dec 2024 - 25 Oct 2026, by order date)

| Check | Source | ERP | Difference |
|---|---:|---:|---:|
| Item numbers with a sale row -> order items | 228 | 228 | 0 |
| Item price (sale rows) | 356,951.83 | 356,951.83 | 0.00 |
| Items fully refunded | 16 | 16 | 0 |
| Statement total (orders net + ledger) | 1,645.18 | 1,645.18 | 0.00 |

Orders imported: **216** (200 delivered, 2 partly returned, 14 fully returned). Ledger rows: **106** (bank transfers, statement fees and fee rows with no item). Listings: **98**.

## Items to look at
- AMAZON: "Refunded units -> units marked returned on an order line" does not tie out (515 vs 513)
- AMAZON: 2 refunded units could not be matched to an order line by SKU
- AMAZON: 9 SKUs are not in the Amazon product report, so they have no ASIN (title taken from the transaction row): QZ-UZ0M-X5VT, W8-HUWX-0XUU, 25-EF6D-SSHU, D2-ZKGV-MUYS, M7-BTJ2-MTKU, T4A001, 9E-21NR-QGZR, MC-A4VM-RPS8, 34-411T-7ENV
- JUMIA: 1 item(s) are marked RETURNED but the item price was never reversed in the statements (kept as returned, refunded amount 0)
- NOON: item NEGI70095206031-1 has no sale row (moved to the ledger, -17.1 EGP)


## Cross-check against Amazon's own product report (Amz 1 report.xlsx)
Amazon's product-level report shows 3,540 units and 5,043,787 EGP sales; the transaction file used for the import shows 3,708 units and 5,281,349 EGP (+168 units, +4.7%).
568 of 647 matching SKUs agree exactly; in the other 88 SKUs the transaction file is always the higher one, never the lower. The product report does not state its date range, so the cause could not be confirmed (most likely a different date window or date basis).
The transaction file was used because it ties to the account statement balance to the cent (57,247.19 EGP).
