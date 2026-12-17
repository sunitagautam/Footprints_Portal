package pages.Support.FinancialReports;

import org.openqa.selenium.WebDriver;

// ═══════════════════════════════════════════════════════════════
// UPFRONT INVOICE (Support → Financial Reports → Upfront Invoice, /upfront_payment_invoice) — read-only report
// Confirmed live 2026-12-16 (as Rakesh):
// Heading h2 "Upfront Payment Invoice". Form #frm_submit (posts back): Month select[name=month] (--Select-- = "", then
// yyyy-MM-01 from the current month back to Apr 2015; default last month), Go #submit_info_btn. --Select-- falls back
// to last month with no message (QueryLogs Q35). Link "Download report for all records"
// (common/download.php?func=downloadUpfrontPaymentInvoice&month=<yyyy-MM-01>) + note "Maximum 500 records are displayed
// on screen." (both new since 03-Dec, Q22 closed).
// Table table.datatable-responsive-control-list: 10 per page (10/25/50/100), order Child Id asc, no export button.
// Columns: Child Id | Child Name | Child Status | Program | Enrollment Date | Center Name | Invoice Date | Invoice Amount |
// Online Payment | Credit Adjustment | Invoice Status | Next Upfront Billing Date | Upfront Discount | Upfront Frequency
// (the last ones folded by the responsive layout).
// ═══════════════════════════════════════════════════════════════
public class UpfrontInvoicePage extends FinancialReportPage {

    public static final String MONTH = "month";

    public UpfrontInvoicePage(WebDriver driver) {
        super(driver, "table.datatable-responsive-control-list", "upfront_payment_invoice");
    }

    // ✅ month = yyyy-MM-01, or "" for --Select--
    public void go(String month) throws InterruptedException {
        selectValue(MONTH, month);
        submit("#frm_submit #submit_info_btn");
    }

    public String getGoButtonText() {
        return str("var b=document.getElementById('submit_info_btn'); return b && b.offsetWidth>0 ? b.value : '';");
    }

    // ✅ The "Download report for all records" link: text|href ("" = none)
    public String getDownloadAllLink() {
        return str("var a=[].filter.call(document.querySelectorAll('.content-wrapper a'),function(a){return /download report for all records/i.test(a.textContent);})[0];"
                + " return a ? a.textContent.replace(/\\s+/g,' ').trim()+'|'+a.getAttribute('href') : '';");
    }

    public void clickDownloadAll() {
        hideApiDebugPanel();
        js().executeScript("var a=[].filter.call(document.querySelectorAll('.content-wrapper a'),function(a){return /download report for all records/i.test(a.textContent);})[0]; a.click();");
        System.out.println("▶ Download report for all records clicked");
    }
}
