package pages.Support.FinancialReports;

import org.openqa.selenium.WebDriver;

// ═══════════════════════════════════════════════════════════════
// KITS DATA (GST FORMAT) (Support → Financial Reports → Kits Data(GST Format), /kit_finance_data) — read-only report
// Confirmed live 2026-12-16 (as Rakesh):
// Heading h2 "Kits Data (GST Format)" + "<N> line items for <Mon yyyy>". Form #frm_invoice_report (posts back):
// Month select[name=month_to] (--Select-- = "", then yyyy-MM-01 from the current month back to Jan 2025; default last
// month), Generate Report input[name=date-range]. --Select-- falls back to last month (QueryLogs Q20).
// Table #datatable-finance_kit_report: 20 per page (menu 10/25/50/100), order Sales Receipt No asc. Columns: Sales Receipt
// No | Sales Receipt Date (MM-dd-yyyy) | Customer (never) | Deposit To (never) | Memo (<child id>:<centre code>) |
// Global Tax Calculation (never) | Line Item | Line Item Description | Line Item Quantity (never) | Line Item Rate (never) |
// Line Item Amount | Line Item Tax Code | Line Item Tax Amount (blank for Exempt — Q34) | Line Item Class (never) |
// Place of Supply. Download Report = DataTables CSV "Kit_Finance_Report_<Mon>_<yyyy>.csv".
// ═══════════════════════════════════════════════════════════════
public class KitsDataPage extends FinancialReportPage {

    public static final String MONTH = "month_to";

    public KitsDataPage(WebDriver driver) {
        super(driver, "#datatable-finance_kit_report", "kit_finance_data");
    }

    // ✅ month = yyyy-MM-01, or "" for --Select--
    public void generate(String month) throws InterruptedException {
        selectValue(MONTH, month);
        submit("#frm_invoice_report input[name='date-range']");
    }

    public String getGenerateButtonText() {
        return str("var b=document.querySelector(\"#frm_invoice_report input[name='date-range']\"); return b && b.offsetWidth>0 ? b.value : '';");
    }

    // ✅ "1053 line items for Nov 2026"
    public String getCountLine() {
        return str("var h=document.querySelector('.content-wrapper h2'); var t=h?h.parentElement.innerText:''; var m=t.match(/[\\d,]+ line items? for [A-Za-z]{3} \\d{4}/); return m?m[0]:'';");
    }
}
