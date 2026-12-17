package pages.Support.FinancialReports;

import org.openqa.selenium.WebDriver;

import java.util.List;

// ═══════════════════════════════════════════════════════════════
// DISCOUNT USAGE REPORT (Support → Financial Reports → Discount Usage Report, /discount_usage) — read-only report
// Confirmed live 2026-12-16 (as Rakesh):
// Heading "Discount Usage Report"; button "Apply Management Discount" (popup management_coupon?pop=yes&center=<id>).
// Form #frm-search (posts back): Billing Type #sr_billing [All="", Monthly, Annual], Discount Type #sr_data_type[]
// multiselect [Single Parent, Sibling, Staff, MGMT = Management Quota New, Management Quota = Management Quota Old],
// Center #center_selection (select2, ALL=""), Filter #filter_submit_btn. Totals ("Total admissions : N", "Total
// discounted admissions : N (x%)", "Total discount : N") only when a centre is chosen.
// Table table.discount_child_table: 20 per page (10/25/50/100), order Child ID desc. Child Name → account_statement
// (new tab) + "Sync from ChargeBee" icon (.chargebee_update_button — not clicked, QueryLogs Q17); sibling / staff
// reference → pop_child_info. Highlighted rows: tr.alert-danger with a title. Export "Download Data".
// ═══════════════════════════════════════════════════════════════
public class DiscountUsagePage extends FinancialReportPage {

    public static final String BILLING = "sr_billing";
    public static final String TYPE = "sr_data_type";
    public static final String CENTER = "center_selection";

    public DiscountUsagePage(WebDriver driver) {
        super(driver, "table.discount_child_table", "discount_usage");
    }

    // ✅ billing "" / Monthly / Annual; types = option values; center = name ("" = ALL)
    public void filter(String billing, List<String> types, String center) throws InterruptedException {
        selectValue(BILLING, billing);
        selectMany(TYPE, types);
        if (center.isEmpty()) selectValue(CENTER, "");
        else selectText(CENTER, center);
        submit("#frm-search #filter_submit_btn");
    }

    // ✅ "Total admissions : 107 | Total discounted admissions : 54 (50.47%) | Total discount : 29,645.00" — each total is a
    //    <lable> ("lable" sic) element; also shown for ALL centres since 16-Dec
    public String getTotals() {
        return str("return [].filter.call(document.querySelectorAll('lable, label'),function(l){return /^\\s*Total /.test(l.textContent);})"
                + ".map(function(l){return l.textContent.replace(/\\s+/g,' ').replace(/\\( /g,'(').replace(/ \\)/g,')').replace(/ %/g,'%').trim();}).join(' | ');");
    }

    public List<String> getNotes() {
        return strings(js().executeScript("var t=(document.querySelector('.content-wrapper')||document.body).innerText; return t.split('\\n').map(function(x){return x.trim();}).filter(function(x){return /^\\d\\)\\.?\\s/.test(x);});"));
    }

    // ✅ Highlighted rows (all pages): "<child name>|<title>"
    public List<String> getHighlightedRows() {
        return strings(js().executeScript("return " + dt() + ".rows({search:'applied'}).nodes().toArray().filter(function(r){return /alert-danger/.test(r.className);})"
                + ".map(function(r){return r.children[0].textContent.replace(/\\s+/g,' ').trim()+'|'+(r.getAttribute('title')||r.getAttribute('data-original-title')||'');});"));
    }

    // ✅ Opens the Apply Management Discount popup; returns its text
    public String openManagementPopup() throws InterruptedException {
        hideApiDebugPanel();
        js().executeScript("var b=[].filter.call(document.querySelectorAll('.content-wrapper a, .content-wrapper button'),function(x){return /Apply Management Discount/i.test(x.textContent);})[0]; b.click();");
        for (int i = 0; i < 40; i++) {
            Thread.sleep(500);
            String t = getPopupText();
            if (t.length() > 30) return t;
        }
        return "";
    }

    // ✅ "disabled|<title>" or "enabled|<title>"
    public String getManagementButtonState() {
        return str("var b=[].filter.call(document.querySelectorAll('.content-wrapper a, .content-wrapper button'),function(x){return /Apply Management Discount/i.test(x.textContent);})[0];"
                + " return b?((b.disabled||b.hasAttribute('disabled'))?'disabled':'enabled')+'|'+(b.getAttribute('title')||''):'';");
    }

    public String getManagementButtonHref() {
        return str("var b=[].filter.call(document.querySelectorAll('.content-wrapper a, .content-wrapper button'),function(x){return /Apply Management Discount/i.test(x.textContent);})[0]; return b?(b.getAttribute('href')||b.getAttribute('data-href')||b.getAttribute('onclick')||''):'';");
    }

    // ✅ Clicks Submit in the popup with nothing filled; returns the visible error texts
    public List<String> submitEmptyManagementPopup() throws InterruptedException {
        js().executeScript("document.querySelector(arguments[0]+' #btn_mgmt_coupon').click();", POP);
        Thread.sleep(1500);
        return strings(js().executeScript("var p=document.querySelector(arguments[0]); return [].filter.call(p.querySelectorAll('label.error, .error, .text-danger, .validation-error'),function(e){return e.offsetWidth>0 && e.textContent.trim();})"
                + ".map(function(e){return e.textContent.replace(/\\s+/g,' ').trim();});", POP));
    }

    public String getRowLink(int row, String css) {
        return str("var n=" + dt() + ".rows({search:'applied',order:'applied'}).nodes()[arguments[0]]; var a=n?n.querySelector(arguments[1]):null;"
                + " return a?(a.getAttribute('href')||'')+'|'+(a.getAttribute('target')||'')+'|'+(a.getAttribute('title')||'').trim():'';", row, css);
    }

    // ✅ Index of the first row (search applied) containing an element matching css (-1 = none)
    public int firstRowWith(String css) {
        return num("var ns=" + dt() + ".rows({search:'applied',order:'applied'}).nodes().toArray(); for(var i=0;i<ns.length;i++) if(ns[i].querySelector(arguments[0])) return i; return -1;", css);
    }
}
