package pages.Support.FinancialReports;

import org.openqa.selenium.WebDriver;

import java.util.List;

// ═══════════════════════════════════════════════════════════════
// PLANS & PRICING (Support → Financial Reports → Plans & Pricing, /child_financial_info) — read-only report
// Confirmed live 2026-12-16 (as Rakesh):
// Heading h2 "Children Financial Information Report"; notes 1)–3) (red name / plan / transport). Center
// #user_center_filter (select2, "--Select Center--" = all; changing it reloads the page), "Only Doubtful Records"
// #doubtful_row: ticked on first load (all centres — server sends only doubtful children; clicking keeps it ticked and
// shows a message, by design); after a centre is chosen the page reloads with it UNticked (all children of the centre),
// and clicking toggles a client-side filter on Something_Wrong. Page load ~11 s (12,421 children).
// Table table.datatable_child_financial_info: 10 per page (10/25/50/100), order Something_Wrong desc. Columns: Child Id |
// Name (pop_child_info; red = plan not set) | Center | Program | Monthly Plan (never) | Monthly Plan Amt | Addons | Coupons
// (create_new_coupon "+" = Create Monthly Plan, .remove_my_coupon = Remove Coupon) | Yearly Plan (never) | Yearly Plan Amt |
// Transport | Net Amount | Payment Date | Joining Date | Next Monthly Billing | Next Yearly Billing | Actions (Notes
// pop_add_notes, Billing Setup Update backend_billing_update) | Payment Plan | Billing Frequency | Current Status |
// Monthly Payer | Annual Payer | Doubtful Reason | Something_Wrong. Export button "Download All Records including
// undoubted Records".
// ═══════════════════════════════════════════════════════════════
public class PlansPricingPage extends FinancialReportPage {

    public static final String CENTER = "user_center_filter";

    public PlansPricingPage(WebDriver driver) {
        super(driver, "table.datatable_child_financial_info", "child_financial_info");
    }

    // ✅ Selects a centre by name ("" = --Select Center--); the page reloads by itself
    public void selectCenter(String name) throws InterruptedException {
        hideApiDebugPanel();
        js().executeScript("var s=document.getElementById(arguments[0]), N=arguments[1];"
                + " var o=N===''?s.options[0]:[].filter.call(s.options,function(x){return x.text.trim()===N;})[0]; if(!o) throw new Error('No centre '+N);"
                + " s.value=o.value; if(s.onchange) s.onchange(); else if(s.form) s.form.submit();", CENTER, name);
        System.out.println("▶ Center = " + name);
        Thread.sleep(4000);
        isPageLoaded();
    }

    public boolean isDoubtfulTicked() {
        return Boolean.TRUE.equals(js().executeScript("var c=document.getElementById('doubtful_row'); return !!(c && c.checked);"));
    }

    // ✅ Clicks the "Only Doubtful Records" label as a user would (real click)
    public void clickDoubtfulLabel() throws InterruptedException {
        hideApiDebugPanel();
        driver.findElement(org.openqa.selenium.By.cssSelector("label.checkbox-inline")).click();
        System.out.println("▶ Only Doubtful Records clicked");
        Thread.sleep(3000);
    }

    // ✅ Visible message under the filters ("" = none). With all centres, clicking "Only Doubtful Records" keeps it ticked
    //    and shows "You can only see Doubtful Records for all centers. For other records, please choose a center from the
    //    list!" (msgHideShowMsg — by design)
    public String getUpdateMessage() {
        return str("var m=document.querySelector('.update-message'); return m && m.offsetWidth>0 ? m.textContent.replace(/\\s+/g,' ').trim() : '';");
    }

    public List<String> getNotes() {
        return strings(js().executeScript("var t=(document.querySelector('.content-wrapper')||document.body).innerText; return t.split('\\n').map(function(x){return x.trim();}).filter(function(x){return /^\\d\\)\\.\\s/.test(x);});"));
    }

    // ✅ Child names shown in red on the current page
    public List<String> getRedNamesOnPage() {
        return strings(js().executeScript("return " + dt() + ".rows({page:'current'}).nodes().toArray().map(function(r){var a=r.querySelector('a[href^=\"pop_child_info\"]'); return a && /text-danger/.test(a.className) ? a.textContent.trim() : null;}).filter(Boolean);"));
    }

    // ✅ Attribute of the first matching element in a row of the child (for links / icons)
    public String getRowLinkHref(String childId, String linkCss) {
        return str("var dt=" + dt() + ", C=arguments[0]; var n=dt.rows().nodes().toArray().filter(function(r){return r.children[0] && r.children[0].textContent.trim()===C;})[0];"
                + " var a=n?n.querySelector(arguments[1]):null; return a ? (a.getAttribute('href')||'')+'|'+(a.getAttribute('target')||'')+'|'+(a.getAttribute('title')||'') : '';", childId, linkCss);
    }

    public String getExportButtonText() {
        return str("var b=document.querySelector('.dt-buttons .dt-button, .dt-buttons a, .dt-buttons button'); return b?b.textContent.replace(/\\s+/g,' ').trim():'';");
    }
}
