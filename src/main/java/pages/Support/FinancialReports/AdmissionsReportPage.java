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
}
