package pages.Support.ParentSupportQuality;

import org.openqa.selenium.WebDriver;

// ═══════════════════════════════════════════════════════════════
// SUPPORT QUALITY DASHBOARD - TRANSACTIONS (Support → Parent Support Quality, /support_transaction_quality_dashboard)
// Confirmed live 2026-12-28: same page as the Calls dashboard, without Inbound/Outbound Audit (8 tables, 6 charts). Parameters S1–S18.
// Transactional Quality Metrics: Month | Targeted Audits | Total Audits | Target / Achieved Quality Score | Target / Critical % | Target / Non-Critical %.
// ═══════════════════════════════════════════════════════════════
public class TransactionsDashboardPage extends CallsDashboardPage {

    public TransactionsDashboardPage(WebDriver driver) { super(driver, "support_transaction_quality_dashboard"); }
}
