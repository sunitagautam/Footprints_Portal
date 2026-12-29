package pages.Support.ParentSupportQuality;

import org.openqa.selenium.Alert;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.WebDriverWait;
import pages.Support.FinancialReports.FinancialReportPage;
import utils.IAutoConstant;

import java.time.Duration;
import java.util.List;
import java.util.Map;

// ═══════════════════════════════════════════════════════════════
// PARENT SUPPORT CALL AUDITS (Support → Parent Support Quality, /parent_support_audit_listing, heading "Call Audits Listing")
// Confirmed live 2026-12-28 as Jaydeep Kar: the filter form posts back; the applied filters are in window.pageDownloadFilters.
// Row actions: Ticket Details + Feedback (popups), View Audit Form, Comparative View, and Initiate Re-Audit (new tab).
// Initiate Re-Audit is shown to Rakesh but not to Jaydeep Kar. Share Feedback With Auditees opens the Audit Feedback Summary.
// ═══════════════════════════════════════════════════════════════
public class CallAuditsPage extends FinancialReportPage {

    public static final String AUDITEE = "filter_auditee", AUDITOR = "filter_auditor", AUDIT_TYPE = "filter_audit_type", STAGE = "filter_ticket_stage",
            CALL_DURATION = "call_duration", AUDIT_DURATION = "audit_duration", CALL_FROM = "call_from_date", CALL_TO = "call_to_date",
            AUDIT_FROM = "audit_from_date", AUDIT_TO = "audit_to_date", RE_AUDIT = "re_audit";

    public CallAuditsPage(WebDriver driver) {
        super(driver, "#datatable_call_audit_listing", "parent_support_audit_listing");
    }

    // For the Transaction Audits listing, which has the same filters
    protected CallAuditsPage(WebDriver driver, String table, String url) { super(driver, table, url); }

    @Override public String getHeading() {
        return str("var h=[].filter.call(document.querySelectorAll('.content-wrapper h2,.content-wrapper h4,.content-wrapper h5'),function(x){return x.offsetWidth>0;})[0]; return h?h.textContent.replace(/\\s+/g,' ').trim():'';");
    }

    // ════════════════ Filters ════════════════
    // ✅ Sets a date (yyyy-MM-dd) through the page's own calendar
    public void setDate(String id, String iso) {
        js().executeScript("var d=arguments[1].split('-'); jQuery('#'+arguments[0]).pickadate('picker').set('select',new Date(+d[0],d[1]-1,+d[2]));", id, iso);
        System.out.println("▶ " + id + " = " + iso);
    }

    public void setReAudit(boolean on) { js().executeScript("document.getElementById('re_audit').checked=arguments[0];", on); }
    public boolean isReAuditTicked() { return Boolean.TRUE.equals(js().executeScript("return document.getElementById('re_audit').checked;")); }

    // ✅ "min | max" (yyyy-MM-dd) the calendar allows
    public String getDateLimits(String id) {
        return str("var p=jQuery('#'+arguments[0]).pickadate('picker'), f=function(o){return o&&o.year?o.year+'-'+('0'+(o.month+1)).slice(-2)+'-'+('0'+o.date).slice(-2):'none';}; return f(p.get('min'))+' | '+f(p.get('max'));", id);
    }

    // ✅ Search and wait for the reload
    // ✅ A value that is not in the list would leave the filter blank without an error, so check it
    @Override public void selectValue(String name, String value) {
        super.selectValue(name, value);
        Object now = js().executeScript("var e=document.getElementById(arguments[0])||document.getElementsByName(arguments[0])[0]; return e.selectedIndex<0?null:e.value;", name);
        if (!value.equals(now)) throw new IllegalArgumentException("\"" + value + "\" is not in the list " + name);
    }

    public void search() { submitAndWait("#filter_submit_btn"); if (!isPageLoaded()) throw new IllegalStateException("The listing did not load"); }

    protected void submitAndWait(String css) {
        hideApiDebugPanel();
        wait.until(d -> Boolean.TRUE.equals(js().executeScript("return !!window.__cfRLUnblockHandlers;")));
        js().executeScript("window.qaOld=true; document.querySelector(arguments[0]).click();", css);
        wait.until(d -> { try { return Boolean.TRUE.equals(js().executeScript("return window.qaOld!==true && document.readyState==='complete' && !!window.jQuery;")); } catch (Exception e) { return false; } });
        hideApiDebugPanel();
    }

    // ✅ Value of a filter as the page sent it to the API ("null" = not sent)
    public String getAppliedFilter(String key) { return str("var f=window.pageDownloadFilters||{}; return String(f[arguments[0]]);", key); }

    // ✅ Options of the Auditee list as "name | group | id"
    public List<String> getAuditees() {
        return strings(js().executeScript("return [].filter.call(document.getElementById('filter_auditee').options,function(o){return o.value;}).map(function(o){return o.text.trim()+' | '+(o.parentNode.label||'')+' | '+o.value;});"));
    }

    // ✅ Total Call Duration / Total Audit Duration / Total Audits / Average Quality Score
    public String getFooter() { return str("return document.querySelector('.panel-footer').textContent.replace(/\\s+/g,' ').trim();"); }

    // ✅ Clicks Download Report and returns the new file name or the message on the page ("" = nothing in 12 s)
    public String downloadOrMessage() throws InterruptedException {
        long start = System.currentTimeMillis();
        java.io.File dir = new java.io.File(System.getProperty("user.home"), "Downloads");
        js().executeScript("document.querySelector('.dt-buttons .dt-button').click();");
        for (int i = 0; i < 48; i++) {
            Thread.sleep(250);
            java.io.File[] f = dir.listFiles((d, n) -> n.startsWith("Parent_Suport_Call_Audit_Listing_") && n.endsWith(".csv"));
            if (f != null) for (java.io.File x : f) if (x.lastModified() >= start - 1000) return "FILE " + x.getName() + " " + x.length() + " bytes";
            String m = str("return [].map.call(document.querySelectorAll('.flash-msg'),function(x){return x.innerText.trim();}).filter(Boolean)[0]||'';");
            if (!m.isEmpty()) return "MESSAGE " + m;
        }
        return "";
    }

    // ✅ Support Quality Dashboard - Calls: agent → [quality score, number of audits] for a month (yyyy-MM-01)
    public Map<String, double[]> getDashboardScores(String month) {
        driver.get(IAutoConstant.CALLS_QUALITY_DASHBOARD_URL);
        wait.until(d -> Boolean.TRUE.equals(js().executeScript("return !!(window.jQuery && document.getElementById('month_filter'));")));
        js().executeScript("document.getElementById('month_filter').value=arguments[0];", month);
        submitAndWait("#btn_submit");
        Map<String, double[]> out = new java.util.TreeMap<>();
        for (String r : strings(js().executeScript("return [].map.call(document.querySelectorAll('#datatable_agent_quality_score_list tr'),function(x){return [].map.call(x.cells,function(c){return c.textContent.trim();}).join('|');});"))) {
            String[] c = r.split("\\|");
            if (c.length > 3 && c[3].matches("\\d+")) out.put(c[0], new double[]{Double.parseDouble(c[2].replace("%", "")), Double.parseDouble(c[3])});
        }
        return out;
    }

    // ════════════════ Row actions ════════════════
    // ✅ Icon titles found in the rows, with the number of rows
    @SuppressWarnings("unchecked")
    public Map<String, Object> getRowActions() {
        return (Map<String, Object>) js().executeScript("var o={}; " + dt() + ".rows().nodes().toArray().forEach(function(r){[].forEach.call(r.querySelectorAll('a[title],a i[title]'),function(e){o[e.title]=(o[e.title]||0)+1;});}); return o;");
    }

    // ✅ Link of a row action of a call id ("" call id = first row): part of the href, e.g. "parent_support_call_reaudit"
    public String getRowLink(String callId, String hrefPart) {
        return str("var C=arguments[0],H=arguments[1]; var r=" + dt() + ".rows({order:'applied'}).nodes().toArray().filter(function(x){return !C||x.querySelector('[data-call_id=\"'+C+'\"]');})[0];"
                + " var a=r&&[].filter.call(r.querySelectorAll('a'),function(x){return x.href.indexOf(H)>=0;})[0]; return a?a.href:'';", callId, hrefPart);
    }

    // ✅ Call id of the first row that has a ticket number behind its Ticket Reference ("" = none)
    public String getCallIdWithTicket() {
        return str("var r=" + dt() + ".rows({order:'applied'}).nodes().toArray().filter(function(x){return /ticket_id=\\d+/.test(x.querySelector('a[href*=pop_ticket_details]').getAttribute('href'));})[0]; return r?r.querySelector('[data-call_id]').getAttribute('data-call_id'):'';");
    }

    // ✅ Opens a popup of a row (Ticket Details / Feedback)
    public String openRowPopup(String callId, String hrefPart) throws InterruptedException {
        js().executeScript("var C=arguments[0]; var t=" + dt() + ", i=t.rows().nodes().toArray().findIndex(function(x){return x.querySelector('[data-call_id=\"'+C+'\"]');}); t.search('').draw();"
                + " var pos=t.rows({order:'applied'}).indexes().toArray().indexOf(t.rows().indexes().toArray()[i]); t.page(Math.floor(pos/t.page.len())).draw('page');", callId);
        Thread.sleep(500);
        return openPopup("td[data-call_id='" + callId + "'] ~ td a[href*='" + hrefPart + "'], td[data-call_id='" + callId + "'] a[href*='" + hrefPart + "']");
    }

    // ✅ The four feedback texts in the row's Feedback link (Base64) — what the popup should show
    public List<String> getFeedbackOfRow(String callId) {
        return strings(js().executeScript("var u=new URL(arguments[0]); return ['remarks','highlights','lowlights','aoi'].map(function(k){var v=(u.searchParams.get(k)||'').replace(/ /g,'+'); try{ return decodeURIComponent(escape(atob(v))).replace(/\\s+/g,' ').trim(); }catch(e){ return atob(v).replace(/\\s+/g,' ').trim(); }});", getRowLink(callId, "pop_call_audit_feedback")));
    }

    // ✅ Clicks Initiate Re-Audit, answers the confirm; returns its text. Accept opens a new tab.
    public String clickReAudit(String callId, boolean accept) {
        wait.until(d -> Boolean.TRUE.equals(js().executeScript("return !!window.__cfRLUnblockHandlers;")));
        js().executeScript("var C=arguments[0]; var r=" + dt() + ".rows().nodes().toArray().filter(function(x){return x.querySelector('[data-call_id=\"'+C+'\"]');})[0]; var a=r.querySelector('a[href*=\"q_data\"]'); setTimeout(function(){a.click();},100);", callId);
        return answer(accept);
    }

    private String answer(boolean accept) {
        Alert a = new WebDriverWait(driver, Duration.ofSeconds(10)).until(ExpectedConditions.alertIsPresent());
        String t = a.getText().trim();
        if (accept) a.accept(); else a.dismiss();
        System.out.println("▶ Confirm \"" + t + "\" → " + (accept ? "OK" : "Cancel"));
        return t;
    }

    // ════════════════ Call Audit Details (audit form) ════════════════
    // ✅ Value of the field beside a label
    public String getFormValue(String label) {
        return str("var L=arguments[0]; var l=[].filter.call(document.querySelectorAll('#call_audit_form_step_1 label'),function(x){return x.textContent.replace(/[*\\s]+/g,' ').trim()===L;})[0]; if(!l) return 'NO FIELD';"
                + " var b=l.parentElement, i=null; while(b&&!i){ i=b.querySelector('input:not([type=hidden]),select'); if(!i) b=b.parentElement; } return i?i.value.trim():'NO FIELD';", label);
    }

    // ✅ Number of audit questions (Yes / No / NA lists) on the page
    public int getQuestionCount() { return num("return document.querySelectorAll('select[name^=\"options\"], select[id^=\"options\"]').length;"); }

    // ✅ Clicks Next and returns the message
    public String clickNext() throws InterruptedException {
        hideApiDebugPanel();
        wait.until(d -> Boolean.TRUE.equals(js().executeScript("return !!(window.__cfRLUnblockHandlers && window.jQuery && jQuery('#call_audit_form_step_1').data('validator'));")));
        js().executeScript("document.querySelector('#call_audit_form_step_1 button[type=submit]').click();");
        String msg = "";
        for (int i = 0; i < 40 && msg.isEmpty(); i++) {
            Thread.sleep(100);
            msg = str("return [].map.call(document.querySelectorAll('.lead-update-message, .flash-msg, #call_audit_form_step_1 label.text-danger'),function(x){return x.innerText.trim();}).filter(Boolean)[0]||'';");
        }
        Thread.sleep(3000);
        System.out.println("▶ Next → " + msg);
        return msg;
    }

    // ✅ The page reloads some seconds after Next: waits up to 30 s for the parameters; returns their number
    public int waitForQuestions() throws InterruptedException {
        for (int i = 0; i < 60; i++) {
            try { if (getQuestionCount() > 0) { hideApiDebugPanel(); return getQuestionCount(); } } catch (org.openqa.selenium.WebDriverException reloading) { /* page is reloading */ }
            Thread.sleep(500);
        }
        return 0;
    }

    // ════════════════ Call Re-Audit Details (Comparative View) ════════════════
    public String getComparison() { return str("return document.querySelector('.comparative_view table').innerText.replace(/\\s+/g,' ').trim();"); }
    public int getComparisonQuestionCount() { return num("return document.querySelectorAll('.comparative_view table .call_audit_ques_option, .comparative_view table td[class*=\"td_\"]').length;"); }
    public void clickDownloadVarianceReport() {
        hideApiDebugPanel();
        wait.until(d -> Boolean.TRUE.equals(js().executeScript("return !!(window.__cfRLUnblockHandlers && window.DownloadVarianceReport);")));
        js().executeScript("document.querySelector('.download_variance_report').click();");
    }
    public boolean isScriptExecuted() { return Boolean.TRUE.equals(js().executeScript("return window.qaXss===1;")); }
    public String getManagerFeedback() { return getSelectedValue("reaudit_feedback"); }

    // ✅ Quality Manager Feedback → Submit Feedback; returns the message
    public String submitManagerFeedback(String text) throws InterruptedException {
        // Before the page's own validator is attached, the button would post the form natively
        wait.until(d -> Boolean.TRUE.equals(js().executeScript("return !!(window.__cfRLUnblockHandlers && window.jQuery && jQuery('#re_audit_feedback').data('validator'));")));
        js().executeScript("document.getElementById('reaudit_feedback').value=arguments[0]; document.querySelector('#re_audit_feedback #btn_submit').click();", text);
        String msg = "";
        for (int i = 0; i < 40 && msg.isEmpty(); i++) {
            Thread.sleep(250);
            msg = str("return [].map.call(document.querySelectorAll('#re_audit_feedback label.text-danger, .ui-pnotify'),function(x){return x.innerText.replace(/\\s+/g,' ').trim();}).filter(Boolean)[0]||'';");
        }
        System.out.println("▶ Submit Feedback → " + msg);
        return msg;
    }

    // ════════════════ Audit Feedback Summary ════════════════
    public void openFeedbackSummary() {
        driver.get(IAutoConstant.CALL_AUDIT_FEEDBACK_SUMMARY_URL);
        wait.until(d -> Boolean.TRUE.equals(js().executeScript("return !!(window.jQuery && document.getElementById('feedback_status') && window.__cfRLUnblockHandlers && jQuery.fn.pickadate && jQuery('#audit_from_date').pickadate('picker'));")));
        hideApiDebugPanel();
    }

    // ✅ status: Pending / Shared
    public void searchFeedback(String fromIso, String status) {
        setDate(AUDIT_FROM, fromIso);
        selectText("feedback_status", status);
        submitAndWait("#filter_form button[type=submit], #filter_form input[type=submit]");
    }

    public List<String> getFeedbackAuditees() { return strings(js().executeScript("return (document.querySelector('.content-wrapper').innerText.match(/Auditee\\s*:.*/g)||[]).map(function(x){return x.split(':')[1].trim();});")); }
    public List<String> getShareableAuditees() { return strings(js().executeScript("return [].map.call(document.querySelectorAll('.sendMail'),function(b){return b.getAttribute('data-name').trim();});")); }

    // ✅ Clicks Share Feedback Email of an auditee, answers the confirm; returns its text
    public String clickShareEmail(String auditee, boolean accept) {
        wait.until(d -> Boolean.TRUE.equals(js().executeScript("return !!window.__cfRLUnblockHandlers;")));
        js().executeScript("var N=arguments[0]; var b=[].filter.call(document.querySelectorAll('.sendMail'),function(x){return x.getAttribute('data-name').trim()===N;})[0]; setTimeout(function(){b.click();},100);", auditee);
        return answer(accept);
    }

    // ✅ Message after sharing (waits up to 20 s)
    public String waitForShareMessage() throws InterruptedException {
        for (int i = 0; i < 100; i++) {
            Thread.sleep(200);
            String m = str("return [].map.call(document.querySelectorAll('.flash-msg'),function(x){return x.innerText.replace(/\\s+/g,' ').trim();}).filter(Boolean)[0]||'';");
            if (!m.isEmpty()) return m;
        }
        return "";
    }
}
