package pages.Support.FinancialReports;

import org.openqa.selenium.WebDriver;

import java.util.List;

// ═══════════════════════════════════════════════════════════════
// ADMISSIONS REPORT (Support → Financial Reports → Admissions Report, /recent_admissions_report; the same page is
// Sales & Marketing → Admission Sales Reports → Recent Admissions Report) — read-only report
// Confirmed live 2026-12-16 (as Rakesh):
// Heading "Recent Admissions Details Report" + "<N> admissions". Filter form (posts back): Admission Status
// #filter_admission_status ["" -- Select --, Due, Paid*], Transfer Status #filter_transfer_status ["" -- All --,
// excluding_transfer*, transfer_case], Center Type #filter_center_type[] multiselect [COCO*, FOFO*, FOCO*, Corporate],
// Date #month_filter (pickadate month picker, hidden #month_filter_hidden = yyyy-MM-01; min Jan 2017, max today),
// Admission Type #fileter_tieup_admission (sic) ["" -- ALL --, Corporate, Regular], Search #filter_submit_btn.
// "-- Select --" status falls back to Paid (QueryLogs Q30). List API analysisreports/getRecentAdmissionDetails (V2).
// Table table.datatable_recent_admissions: 10 per page (10/25/50/100). Columns: Child Id | Name (pop_child_info) | Center |
// Joining Date | Payment Date (yyyy-mm-dd) | Program | PRT Owner (+ "Set PRT Owner" admission_prt_owner_update popup) |
// Admission Source | Lead Reference | [Transfer Reference — only for Transfer Case, pop_child_info of the old child] |
// Action ("Set Lead Mapping" admission_crm_lead_mapping popup, "Lead Details" /prt_lead_detail?eid= new tab).
// A hidden first column "Child Name" (plain name) is exported instead of the linked Name column.
// Export "Download Report" = Recent_Admissions_Report_<dd_MM_yyyy>.csv (columns 0, 1, 3–9: all data, no Action).
// ═══════════════════════════════════════════════════════════════
public class AdmissionsReportPage extends FinancialReportPage {

    public static final String STATUS = "filter_admission_status";
    public static final String TRANSFER = "filter_transfer_status";
    public static final String CENTER_TYPE = "filter_center_type";
    public static final String ADM_TYPE = "fileter_tieup_admission";
    public static final String MONTH = "month_filter_hidden";

    public AdmissionsReportPage(WebDriver driver) {
        super(driver, "table.datatable_recent_admissions", "recent_admissions_report");
    }

    // ✅ month = yyyy-MM (null = keep); centerTypes null = keep
    public void filter(String status, String transfer, List<String> centerTypes, String month, String admissionType) throws InterruptedException {
        selectValue(STATUS, status);
        selectValue(TRANSFER, transfer);
        if (centerTypes != null) selectMany(CENTER_TYPE, centerTypes);
        selectValue(ADM_TYPE, admissionType);
        if (month != null) setMonth(month);
        submit("#filter_submit_btn");
    }

    public void setMonth(String yyyyMM) {
        String[] p = yyyyMM.split("-");
        js().executeScript("jQuery('#month_filter').pickadate('picker').set('select', new Date(arguments[0], arguments[1]-1, 1));", Integer.parseInt(p[0]), Integer.parseInt(p[1]));
        System.out.println("▶ Month = " + yyyyMM + " → " + getSelectedValue(MONTH));
    }

    // ✅ "min|max" of the month picker as yyyy-mm-dd
    public String getMonthLimits() {
        return str("var p=jQuery('#month_filter').pickadate('picker'); return p.get('min','yyyy-mm-dd')+'|'+p.get('max','yyyy-mm-dd');");
    }

    public String getMonthText() {
        return str("var e=document.getElementById('month_filter'); return e?e.value:'';");
    }

    // ✅ "171 admissions" ("" = none)
    public String getCountLine() {
        return str("var t=(document.querySelector('.content-wrapper')||document.body).innerText; var m=t.match(/([\\d,]+) admissions?/); return m?m[0]:'';");
    }

    public String getSearchButtonText() {
        return str("var b=document.getElementById('filter_submit_btn'); return b && b.offsetWidth>0 ? b.value : '';");
    }

    // ✅ Link of a row: href|target|title ("" = none)
    public String getRowLink(int row, String css) {
        return str("var n=" + dt() + ".rows({search:'applied',order:'applied'}).nodes()[arguments[0]]; var a=n?n.querySelector(arguments[1]):null;"
                + " return a?(a.getAttribute('href')||'')+'|'+(a.getAttribute('target')||'')+'|'+(a.getAttribute('title')||'').trim():'';", row, css);
    }

    // ✅ For each row (search applied): "<Lead Reference>|<has Lead Details link>"
    public List<String> getLeadReferenceAndLink() {
        return strings(js().executeScript("var dt=" + dt() + ", H=dt.columns().header().toArray().map(function(h){return h.textContent.trim();}), L=H.indexOf('Lead Reference');"
                + " return dt.rows({search:'applied'}).indexes().toArray().map(function(ri){ var c=dt.cell(ri,L).node(); var r=dt.row(ri).node();"
                + "  return (c?c.textContent.trim():'')+'|'+(r && r.querySelector(\"a[title='Lead Details']\") ? 'link' : 'none'); });"));
    }

    // ════════════════ Set PRT Owner (saves) ════════════════
    // Popup "Update Admission Parenting Partner": form #frm_lead_owner (hidden admission_id, user_id, notify_mail=yes),
    // select #owner_id (option value = user id), Submit #step2_form. jQuery validate: owner_id required → label.text-danger.
    // Save: POST CRM_SERVER_URL/api/sales_report/updateAdmissionOwner/ → flash_message in .lead-update-message, then
    // window.location.reload() after 0.5 s. A notification mail is sent (notify_mail=yes).

    // ✅ The current owner id from the row's Set PRT Owner link (…&owner=<id>; "0" = none)
    public String getPrtOwnerId(String childId) {
        return str("var dt=" + dt() + ", C=arguments[0]; var n=dt.rows().nodes().toArray().filter(function(r){var a=r.querySelector('a[href^=\"pop_child_info\"]'); return a && a.getAttribute('href').indexOf('child_id='+C)>0;})[0];"
                + " var a=n?n.querySelector(\"a[title='Set PRT Owner']\"):null; var m=a?a.getAttribute('href').match(/owner=(\\d+)/):null; return m?m[1]:'';", childId);
    }

    public String openPrtOwnerPopup(String childId) throws InterruptedException {
        search(childId);
        return openPopup("table.datatable_recent_admissions a[title='Set PRT Owner']");
    }

    // ✅ Popup: admission id in the hidden field (to check the right child before saving)
    public String getPopupAdmissionId() {
        return str("var e=document.querySelector(arguments[0]+' #admission_id'); return e?e.value:'';", POP);
    }

    // ✅ Popup: [value, text] of the options (placeholder excluded)
    public List<String> getPartnerOptions() {
        return strings(js().executeScript("var s=document.querySelector(arguments[0]+' #owner_id'); return s?[].filter.call(s.options,function(o){return o.value;}).map(function(o){return o.value+'|'+o.text.trim();}):[];", POP));
    }

    // ✅ Waits until the popup's jQuery validate is attached (clicking earlier posts the form natively and reloads the page)
    public void waitForPrtForm() throws InterruptedException {
        for (int i = 0; i < 40; i++) {
            if (Boolean.TRUE.equals(js().executeScript("return !!(window.jQuery && jQuery('#frm_lead_owner').data('validator'));"))) return;
            Thread.sleep(250);
        }
    }

    // ✅ The partner selected in the popup ("value|text") — the popup opens with the current owner selected
    public String getSelectedPartner() {
        return str("var s=document.querySelector(arguments[0]+' #owner_id'); if(!s||s.selectedIndex<0) return ''; var o=s.options[s.selectedIndex]; return o.value+'|'+o.text.trim();", POP);
    }

    // ✅ Picks a partner the way a user does (Select by value; "" = the placeholder), clicks Submit and returns the
    //    validation error or the success / error message shown before the page reloads ("" = nothing in 10 s)
    public String submitPrtOwner(String ownerId) throws InterruptedException {
        hideApiDebugPanel();
        waitForPrtForm();
        org.openqa.selenium.support.ui.Select sel = new org.openqa.selenium.support.ui.Select(driver.findElement(org.openqa.selenium.By.cssSelector(POP + " #owner_id")));
        if (ownerId.isEmpty()) sel.selectByIndex(0); else sel.selectByValue(ownerId);
        System.out.println("▶ PRT Owner = " + getSelectedPartner() + " → Submit");
        js().executeScript("window.__qaMsg=''; var t=setInterval(function(){ var f=document.querySelector('.lead-update-message .alert, .lead-update-message .flash-msg, .flash-msg .alert');"
                + " if(f && f.textContent.trim()){ window.__qaMsg=f.textContent.replace(/\\s+/g,' ').trim(); clearInterval(t);} },50);");
        driver.findElement(org.openqa.selenium.By.cssSelector(POP + " #step2_form")).click();
        for (int i = 0; i < 40; i++) {
            Thread.sleep(250);
            try {
                String err = str("var e=document.querySelector(arguments[0]+' label.text-danger'); return e && e.offsetWidth>0 ? e.textContent.trim() : '';", POP);
                if (!err.isEmpty()) return err;
                String m = str("return window.__qaMsg || '';");
                if (!m.isEmpty()) return m;
            } catch (Exception reloading) { return "(page reloaded before a message was read)"; }
        }
        return "";
    }

    // ════════════════ "Admissions by PRT Owner" section (below the table) ════════════════
    // h2 "Admissions by PRT Owner" + chips div.prt_ownerAdmissionCountDetails > span > b (agent) + span.clx-pill
    // .leadOwnerList_<ownerId> (count); table table.datatable_prt_admissions (Agent | Admissions) — use agentTable().
    public static final String AGENT_TABLE = "table.datatable_prt_admissions";

    public boolean isPrtSectionShown() {
        return Boolean.TRUE.equals(js().executeScript("var h=[].filter.call(document.querySelectorAll('h2'),function(e){return /Admissions by PRT Owner/.test(e.textContent);})[0]; return !!(h && h.offsetWidth>0);"));
    }

    // ✅ Chips in page order: "<agent>|<count>|<ownerId>"
    public List<String> getPrtChips() {
        return strings(js().executeScript("return [].map.call(document.querySelectorAll('.prt_ownerAdmissionCountDetails span.clx-pill'),function(p){var b=p.parentElement.querySelector('b');"
                + " return (b?b.textContent.trim():'')+'|'+p.textContent.trim()+'|'+((p.className.match(/leadOwnerList_(\\d+)/)||[])[1]||'');});"));
    }

    // ✅ True when a chip is (inside) a link / button or has a click handler
    public boolean isAnyChipClickable() {
        return Boolean.TRUE.equals(js().executeScript("return [].some.call(document.querySelectorAll('.prt_ownerAdmissionCountDetails span.clx-pill'),function(p){var s=p.parentElement;"
                + " return !!(s.closest('a,button') || (window.jQuery && (jQuery._data(s,'events')||jQuery._data(p,'events'))));});"));
    }

    // ✅ The Agent table as a FinancialReportPage (search, paging, sorting, rows, export of that table)
    public FinancialReportPage agentTable() {
        return new FinancialReportPage(driver, AGENT_TABLE, url);
    }
}
