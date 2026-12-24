package pages.Support.Payout;

import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebDriverException;
import pages.Support.FinancialReports.FinancialReportPage;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// ═══════════════════════════════════════════════════════════════
// FINANCIAL CONFIGURATIONS (Support → Payout → Franchise Financial Configurations, /fp_shares_list)
// Confirmed live 2026-12-24: grid .datatable-responsive-control-franchises-list (client side, 10 per page; first column
// Center Id hidden). Popup update_fp_share?pop=yes&franchise_id=<id>, form #fp_share_form, Submit #btn_submit (no confirm).
// Error labels: #<field id>-error. First Submit sends duplicate=check: status "info" shows a message and saves nothing, the
// next Submit saves. Success "Center details has been updated successfully.", then the list reloads after 3 s.
// ═══════════════════════════════════════════════════════════════
public class FinancialConfigurationsPage extends FinancialReportPage {

    public static final String CHILDCARE = "footprints_share", PRESCHOOL = "footprints_share_2", GST = "gst_number",
            QB = "quickbooks_code", ADDRESS = "gst_address";
    private static final String FORM = "#fp_share_form";

    public FinancialConfigurationsPage(WebDriver driver) {
        super(driver, ".datatable-responsive-control-franchises-list", "fp_shares_list");
    }

    // ✅ Opens the Update popup of a center by id; stops when the popup shows another center
    public void openUpdate(String centerId, String centerName) throws InterruptedException {
        search(centerName);
        openPopup("a[href='update_fp_share?pop=yes&franchise_id=" + centerId + "']");
        wait.until(d -> Boolean.TRUE.equals(js().executeScript("var b=document.getElementById('btn_submit');"
                + " return !!(b && b.offsetWidth>0 && jQuery.fn.validate && (jQuery._data(b,'events')||{}).click);")));
        String shown = str("return document.querySelector('.clx-pop-head .clx-sub').textContent.trim();"), id = getValue("Center_Id");
        if (!centerName.equals(shown) || !centerId.equals(id)) throw new IllegalStateException("Popup shows " + shown + " #" + id + " instead of " + centerName + " #" + centerId);
    }

    public String getPopupTitle() {
        return str("return document.querySelector('.clx-pop-head h3').textContent.replace(/\\s+/g,' ').trim();");
    }

    public String getValue(String id) { return str("var e=document.querySelector(arguments[0]+' #'+arguments[1]); return e?e.value:'';", FORM, id); }

    public List<String> getLabels() {
        return strings(js().executeScript("return [].map.call(document.querySelectorAll(arguments[0]+' .clx-lbl'),function(l){return l.textContent.replace(/\\s+/g,' ').trim();});", FORM));
    }

    public List<String> getButtons() {
        return strings(js().executeScript("return [].map.call(document.querySelectorAll(arguments[0]+' button'),function(b){return b.textContent.trim();});", FORM));
    }

    public boolean hasCloseIcon() { return num("var a=document.querySelector('.clx-pop-head .close-popdown'); return a?a.offsetWidth:0;") > 0; }

    public void fill(String id, String value) {
        js().executeScript("var e=document.querySelector(arguments[0]+' #'+arguments[1]); e.value=arguments[2]; jQuery(e).trigger('change').trigger('keyup');", FORM, id, value);
        System.out.println("▶ " + id + " = " + value);
    }

    public Map<String, String> getErrors() {
        Map<String, String> out = new LinkedHashMap<>();
        for (String s : strings(js().executeScript("return [].filter.call(document.querySelectorAll(arguments[0]+' label.text-danger'),function(l){return l.offsetWidth>0&&l.textContent.trim();})"
                + ".map(function(l){return l.id.replace('-error','')+'='+l.textContent.trim();});", FORM))) out.put(s.split("=", 2)[0], s.split("=", 2)[1]);
        return out;
    }

    // ✅ Submit of values the page itself refuses. Safety: the save request is blocked, so nothing can reach the server
    //    even when the page accepts the values; "SENT" is returned as a key in that case.
    public Map<String, String> submitWithoutSaving() throws InterruptedException {
        js().executeScript("window.qaSent=0; if(!window.qaAjax){ window.qaAjax=jQuery.ajax; } jQuery.ajax=function(o){ if(/update_center_fp_share/.test((o&&o.url)||'')){ window.qaSent++; return {}; } return window.qaAjax.apply(jQuery,arguments); };"
                + " document.getElementById('btn_submit').click();");
        Thread.sleep(800);
        Map<String, String> e = getErrors();
        if (num("return window.qaSent;") > 0) e.put("SENT", "the page sent the values to the server");
        js().executeScript("jQuery.ajax=window.qaAjax; window.qaAjax=null;");
        return e;
    }

    // ✅ Submit that can save; returns the message shown in the popup ("" = none in 15 s)
    public String submit() throws InterruptedException {
        js().executeScript("document.querySelectorAll('.update-message, .flash-msg').forEach(function(x){x.innerHTML='';}); document.getElementById('btn_submit').click();");
        for (int i = 0; i < 60; i++) {
            Thread.sleep(250);
            try {
                String m = str("var a=[].filter.call(document.querySelectorAll('#popdown-dialog .flash-msg, #popdown-dialog .update-message, #popdown-dialog .alert'),function(x){return x.offsetWidth>0&&x.textContent.trim();})[0];"
                        + " return a?a.textContent.replace(/[×\\u00a0]/g,' ').replace(/\\s+/g,' ').trim():'';");
                if (!m.isEmpty()) { System.out.println("▶ Submit message: " + m); return m; }
                if (!getErrors().isEmpty()) return "";
            } catch (WebDriverException reloading) { /* the list is reloading */ }
        }
        return "";
    }

    public void cancel(boolean closeIcon) throws InterruptedException {
        js().executeScript("document.querySelector(arguments[0]).click();", closeIcon ? ".clx-pop-head .close-popdown" : FORM + " .close-popdown");
        Thread.sleep(1200);
    }

    public boolean isPopupOpen() { return num("var f=document.querySelector(arguments[0]); return f?f.offsetWidth:0;", FORM) > 0; }

    // ✅ true when copy / cut / paste are cancelled in the field
    public boolean isPasteBlocked(String id) {
        return Boolean.TRUE.equals(js().executeScript("var e=document.querySelector(arguments[0]+' #'+arguments[1]); return ['copy','cut','paste'].every(function(t){ var v=new Event(t,{bubbles:true,cancelable:true}); e.dispatchEvent(v); return v.defaultPrevented; });", FORM, id));
    }

    public Map<String, String> getCenter(String centerId) throws InterruptedException {
        search("");
        return getRows(0).stream().filter(r -> centerId.equals(r.get("Center Id"))).findFirst().orElse(null);
    }
}
