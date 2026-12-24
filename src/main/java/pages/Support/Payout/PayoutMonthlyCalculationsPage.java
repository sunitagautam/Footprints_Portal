package pages.Support.Payout;

import org.openqa.selenium.WebDriver;
import pages.Support.FinancialReports.FinancialReportPage;

import java.time.Duration;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

// ═══════════════════════════════════════════════════════════════
// FRANCHISE PAYOUT CALCULATION REPORT (Support → Payout → Franchise Monthly Calculations, /franchise_settlement_calculation)
// Confirmed live 2026-12-24: Month #month_filter (yyyy-MM-01, Jul 2023 → current month = default) submits by itself. Grid
// .datatable_settlement_calculation: Center Name | Center QB Code | Payout Completed | Action; users with Backend_Update
// also see Modified By, Modified On and the regenerate icon. Action: sheet link a.text-indigo (CSV), hidden link franchise_monthly_calculation,
// a.mark_completed "Make this Payout Done" only on Payout Completed = No. This class never clicks mark_completed.
// ═══════════════════════════════════════════════════════════════
public class PayoutMonthlyCalculationsPage extends FinancialReportPage {

    public static final String MONTH = "month_filter";

    public PayoutMonthlyCalculationsPage(WebDriver driver) {
        super(driver, ".datatable_settlement_calculation", "franchise_settlement_calculation");
    }

    // ✅ Selects a month (yyyy-MM-01); the page reloads by itself
    public void selectMonth(String month) {
        js().executeScript("window.qaOld=true; var m=document.getElementById('month_filter'); m.value=arguments[0]; setTimeout(function(){ m.dispatchEvent(new Event('change',{bubbles:true})); },20);", month);
        wait.until(d -> Boolean.TRUE.equals(js().executeScript("return window.qaOld!==true && document.readyState==='complete';")));
        if (!isPageLoaded() || !month.equals(getSelectedValue(MONTH))) throw new IllegalStateException("Month " + month + " did not open: " + getSelectedValue(MONTH));
    }

    // ✅ Rows (all pages) that have the "Make this Payout Done" icon / the regenerate icon
    public int countRowsWith(String css) {
        return num("var C=arguments[0]; return " + dt() + ".rows().nodes().toArray().filter(function(r){return r.querySelector(C);}).length;", css);
    }

    public String getSheetLink(String qbCode) {
        return str("var Q=arguments[0]; var r=" + dt() + ".rows().nodes().toArray().filter(function(x){return x.cells[1].textContent.trim()===Q;})[0]; var a=r&&r.querySelector('a.text-indigo'); return a?a.href:'';", qbCode);
    }

    public List<String> getAllSheetLinks() {
        return strings(js().executeScript("return " + dt() + ".rows().nodes().toArray().map(function(r){var a=r.querySelector('a.text-indigo');return a?a.href:'';});"));
    }

    // ✅ Content behind a sheet link, read in the logged-in browser (nothing is saved to disk)
    public String readSheet(String url) {
        driver.manage().timeouts().scriptTimeout(Duration.ofSeconds(40));
        return String.valueOf(((org.openqa.selenium.JavascriptExecutor) driver).executeAsyncScript(
                "var cb=arguments[1]; fetch(arguments[0],{credentials:'same-origin'}).then(function(r){return r.text();}).then(cb).catch(function(e){cb('ERROR '+e);});", url));
    }

    public static List<List<String>> parseCsv(String text) {
        List<List<String>> out = new ArrayList<>();
        for (String line : text.split("\\r?\\n")) {
            List<String> row = new ArrayList<>();
            StringBuilder c = new StringBuilder();
            boolean q = false;
            for (char ch : line.toCharArray()) {
                if (ch == '"') q = !q;
                else if (ch == ',' && !q) { row.add(c.toString().trim()); c.setLength(0); }
                else c.append(ch);
            }
            row.add(c.toString().trim());
            out.add(row);
        }
        return out;
    }

    public String openAndGetText(String url) {
        driver.get(url);
        return getContentText();
    }
}
