package pages.Support.ParentSupportQuality;

import org.openqa.selenium.WebDriver;
import utils.IAutoConstant;

import java.io.File;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

// ═══════════════════════════════════════════════════════════════
// PARENT SUPPORT TRANSACTION AUDITS (Support → Parent Support Quality, /support_transaction_audit_listing)
// Confirmed live 2026-12-28 as Jaydeep Kar: same filters as Call Audits without Audit Type, Call Date, Call Duration and Only ReAudit.
// The table id ends with a line break, so its class is used. The Audit Date filter works on Audit Completed Date.
// Initialize Transaction Audit → Ticket ID → Fetch → agent → confirm → audit form in a new tab. No ticket is found on UAT, so the form is
// opened with the link the popup builds (openAuditForm). Form: Next creates the audit; S1–S18 Yes / No / NA; Submit; bin icon = discard.
// ═══════════════════════════════════════════════════════════════
public class TransactionAuditsPage extends CallAuditsPage {

    public static final String TICKET = "Ticket Refence"; // spelling of the page

    public TransactionAuditsPage(WebDriver driver) {
        super(driver, ".datatable_support_transaction_audit_listing", "support_transaction_audit_listing");
    }

    private void waitForScripts() { wait.until(d -> Boolean.TRUE.equals(js().executeScript("return !!(window.__cfRLUnblockHandlers && window.jQuery);"))); }

    // ✅ Clicks Download Report and returns the new file name or the message on the page ("" = nothing in 12 s)
    @Override public String downloadOrMessage() throws InterruptedException {
        long start = System.currentTimeMillis();
        File dir = new File(System.getProperty("user.home"), "Downloads");
        js().executeScript("document.querySelector('.dt-buttons .dt-button').click();");
        for (int i = 0; i < 48; i++) {
            Thread.sleep(250);
            File[] f = dir.listFiles((d, n) -> n.startsWith("Support_Transaction_Audit_Listing_") && n.endsWith(".csv"));
            if (f != null) for (File x : f) if (x.lastModified() >= start - 1000) return "FILE " + x.getName() + " " + x.length() + " bytes";
            String m = flash();
            if (!m.isEmpty()) return "MESSAGE " + m;
        }
        return "";
    }

    private String flash() { return str("return [].map.call(document.querySelectorAll('.flash-msg'),function(x){return x.innerText.replace(/\\s+/g,' ').trim();}).filter(Boolean)[0]||'';"); }

    // ✅ Support Quality Dashboard - Transactions: agent → [quality score, number of audits] for a month (yyyy-MM-01)
    @Override public Map<String, double[]> getDashboardScores(String month) {
        driver.get(IAutoConstant.TRANSACTIONS_QUALITY_DASHBOARD_URL);
        wait.until(d -> Boolean.TRUE.equals(js().executeScript("return !!(window.jQuery && document.getElementById('month_filter'));")));
        js().executeScript("document.getElementById('month_filter').value=arguments[0];", month);
        submitAndWait("#btn_submit");
        Map<String, double[]> out = new TreeMap<>();
        for (String r : strings(js().executeScript("return [].map.call(document.querySelectorAll('#datatable_agent_quality_score_list tr'),function(x){return [].map.call(x.cells,function(c){return c.textContent.trim();}).join('|');});"))) {
            String[] c = r.split("\\|");
            if (c.length > 3 && c[3].matches("\\d+")) out.put(c[0], new double[]{Double.parseDouble(c[2].replace("%", "")), Double.parseDouble(c[3])});
        }
        return out;
    }

    // ════════════════ Row actions (by ticket) ════════════════
    private static final String ROW = "var T=arguments[0], r=%s.rows({order:'applied'}).nodes().toArray().filter(function(x){return !T||x.cells[2].textContent.trim()===T;})[0]; ";

    @Override public String getRowLink(String ticket, String hrefPart) {
        return str(String.format(ROW, dt()) + "var H=arguments[1], a=r&&[].filter.call(r.querySelectorAll('a'),function(x){return x.href.indexOf(H)>=0;})[0]; return a?a.href:'';", ticket, hrefPart);
    }

    @Override public String openRowPopup(String ticket, String hrefPart) throws InterruptedException {
        search(ticket);
        return openPopup(table + " tbody a[href*='" + hrefPart + "']");
    }

    @Override public List<String> getFeedbackOfRow(String ticket) {
        return strings(js().executeScript("var u=new URL(arguments[0]); return ['remarks','highlights','lowlights','aoi'].map(function(k){var v=(u.searchParams.get(k)||'').replace(/ /g,'+'); try{ return decodeURIComponent(escape(atob(v))).replace(/\\s+/g,' ').trim(); }catch(e){ return atob(v).replace(/\\s+/g,' ').trim(); }});", getRowLink(ticket, "pop_call_audit_feedback")));
    }

    // ════════════════ Initialize Transaction Audit popup ════════════════
    public String openInitialize() throws InterruptedException {
        waitForScripts();
        hideApiDebugPanel();
        js().executeScript("[].filter.call(document.querySelectorAll('a'),function(a){return /Initialize Transaction Audit/.test(a.textContent);})[0].click();");
        for (int i = 0; i < 40; i++) { Thread.sleep(250); if (getPopupText().contains("Fetch Ticket Details") && num("return window.performAuditCookieReset?1:0;") == 1) return getPopupText(); }
        return getPopupText();
    }

    // ✅ Fetch Ticket Details; returns the message ("" = details found)
    public String fetchTicket(String ticket) throws InterruptedException {
        js().executeScript("[].forEach.call(document.querySelectorAll('" + POP + " .flash-msg'),function(x){x.textContent='';}); document.getElementById('ticket_id').value=arguments[0]; document.getElementById('ticket_details').click();", ticket);
        String m = "";
        for (int i = 0; i < 40 && m.isEmpty() && !isInitializeButtonShown(); i++) {
            Thread.sleep(250);
            m = str("return [document.getElementById('ticket_id_error').innerText].concat([].map.call(document.querySelectorAll('" + POP + " .flash-msg'),function(x){return x.innerText;})).map(function(x){return x.trim();}).filter(Boolean)[0]||'';");
        }
        System.out.println("▶ Fetch [" + ticket + "] → " + m);
        return m;
    }

    public boolean isInitializeButtonShown() { return num("return document.querySelector('.form_container-initialize-audit').offsetWidth;") > 0; }

    // ════════════════ Audit form ════════════════
    // ✅ Opens the audit form with the link the popup builds (popup must be open). agent = text of the Agent Name list
    public void openAuditForm(String ticket, String agent, String stage) {
        String url = str("var A=arguments[1], c=String(performAuditCookieReset).match(/cookie_data\\s*=\\s*\"([^\"]+)\"/)[1], o=[].filter.call(document.getElementById('agent_id').options,function(x){return x.text.trim()===A;})[0];"
                + " return location.origin+'/support_transaction_audit_details?fplog='+jQuery('#fplog').val()+'&t_id='+btoa(arguments[0])+'&t_owner_id='+o.value+'&q_data='+c+'&ticket_stage='+arguments[2]+'&audit_type='+jQuery('#audit_type').val();", ticket, agent, stage);
        driver.get(url);
        waitForScripts();
        hideApiDebugPanel();
    }

    public int getAnsweredCount() { return num("return [].filter.call(document.querySelectorAll('.call_audit_ques_option'),function(e){return e.value;}).length;"); }
    public int getEditableCount() { return num("return [].filter.call(document.querySelectorAll('.call_audit_ques_option'),function(e){return !e.disabled;}).length;"); }

    // ✅ Answers one parameter (0 = S1 … 17 = S18) or all (-1): Yes / No / NA / -- Select --
    public void answer(int index, String option) {
        js().executeScript("var K=arguments[0],V=arguments[1]; [].forEach.call(document.querySelectorAll('.call_audit_ques_option'),function(e,i){ if(K>=0&&i!==K) return; e.value=[].filter.call(e.options,function(x){return x.text.trim()===V;})[0].value; jQuery(e).trigger('change'); });", index, option);
    }

    // ✅ "achieved/total = score", e.g. 49/50 = 98%
    public String getFormScore() { return str("var g=function(q){var e=document.querySelector(q);return e?e.value:'';}; return g('#achieved_weightage_total_sum')+'/'+g('#total_weightage_count')+' = '+g('#audit_quality_score');"); }

    public void setRemarks(String text) { js().executeScript("var e=document.querySelector('[name=audit_qa_remarks]'); e.value=arguments[0]; jQuery(e).trigger('change');", text); }

    // ✅ Agent Name of a saved audit (the text field before the hidden agent id)
    public String getSubmittedAgent() {
        return str("var l=[].filter.call(document.querySelectorAll('.content-wrapper label'),function(x){return x.textContent.replace(/[*\\s]+/g,' ').trim()==='Agent Name';})[0], b=l, i=null; while(b&&!i){ b=b.parentElement; i=b.querySelector('input:not([type=hidden])'); } return i?i.value.trim():'';");
    }

    // ✅ Submit; returns the validation message, or "SUBMITTED" when the completed audit is shown
    public String submitAudit() throws InterruptedException {
        hideApiDebugPanel();
        js().executeScript("window.qaOld=true; document.getElementById('audit_form_message').innerText=''; document.getElementById('audit_form_footer_btn').click();");
        for (int i = 0; i < 60; i++) {
            Thread.sleep(250);
            try {
                if (Boolean.TRUE.equals(js().executeScript("return window.qaOld!==true && document.readyState==='complete' && /Audit completed on/.test(document.body.innerText);"))) { waitForScripts(); return "SUBMITTED"; }
                String m = str("if(window.qaOld!==true) return ''; return [document.getElementById('audit_form_message').innerText].concat([].map.call(document.querySelectorAll('#call_audit_form_step_2 label.text-danger, .alert-msg .flash-msg'),function(x){return x.innerText;})).map(function(x){return x.trim();}).filter(Boolean)[0]||'';");
                if (!m.isEmpty()) return m;
            } catch (org.openqa.selenium.WebDriverException reloading) { System.out.println("   page is reloading"); }
        }
        return "";
    }

    // ✅ Bin icon → reason → Discard Audit; returns "message | confirm text"
    public String discardAudit(String reason, boolean accept) throws InterruptedException {
        if (!Boolean.TRUE.equals(js().executeScript("return jQuery('#audit-discard-modal').is(':visible');"))) { js().executeScript("document.querySelector('.removeAuditLog').click();"); Thread.sleep(1000); }
        js().executeScript("document.getElementById('discard_reason').value=arguments[0]; setTimeout(function(){document.querySelector('#discard_reason_frm [type=submit]').click();},100);", reason);
        if (reason.isEmpty()) { Thread.sleep(800); return str("return [].map.call(document.querySelectorAll('#discard_reason_frm label.text-danger'),function(x){return x.innerText;}).join();"); }
        org.openqa.selenium.Alert a = new org.openqa.selenium.support.ui.WebDriverWait(driver, java.time.Duration.ofSeconds(10)).until(org.openqa.selenium.support.ui.ExpectedConditions.alertIsPresent());
        String c = a.getText();
        if (accept) a.accept(); else a.dismiss();
        String m = "";
        for (int i = 0; accept && i < 40 && m.isEmpty(); i++) { Thread.sleep(50); try { m = flash(); } catch (org.openqa.selenium.WebDriverException e) { break; } }
        return m + " | " + c;
    }

    // ════════════════ Audit Feedback Summary ════════════════
    @Override public void openFeedbackSummary() {
        driver.get(IAutoConstant.TRANSACTION_AUDIT_FEEDBACK_SUMMARY_URL);
        wait.until(d -> Boolean.TRUE.equals(js().executeScript("return !!(window.jQuery && document.getElementById('feedback_status') && window.__cfRLUnblockHandlers && jQuery.fn.pickadate && jQuery('#audit_from_date').pickadate('picker'));")));
        hideApiDebugPanel();
    }

    // ✅ Auditee whose block lists the ticket ("" = none)
    public String getFeedbackAuditeeOfTicket(String ticket) {
        return str("var T=arguments[0], t=document.querySelector('.content-wrapper').innerText.split(/Auditee\\s*:/).slice(1).filter(function(x){return x.indexOf(T)>=0;})[0]; return t?t.trim().split('\\n')[0].trim():'';", ticket);
    }
}
