package pages.Support.FinancialReports;

import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import pages.Support.FinancialUpdates.UpdatePaymentsPage;

import java.util.ArrayList;
import java.util.List;

// ═══════════════════════════════════════════════════════════════
// INVOICES (Support → Financial Reports → Invoices, /invoices)
// Same filter form / DataTable as Update Payments (/invoices?type=due), so the shared parts come from
// UpdatePaymentsPage. Only what differs on this screen is here (heading, menu, max-rows note,
// Download All button, Revert Credit Adjustment). Confirmed live 2026-12-03 — see CLAUDE.md
// "Requirements — Support → Financial Reports".
// ═══════════════════════════════════════════════════════════════
public class InvoicesPage extends UpdatePaymentsPage {

    private static final String TABLE = "#dt_invoice_list";
    private final WebDriver drv;

    public InvoicesPage(WebDriver driver) {
        super(driver);
        this.drv = driver;
    }

    private JavascriptExecutor jsx() {
        return (JavascriptExecutor) drv;
    }

    private String text(String script, Object... args) {
        Object o = jsx().executeScript(script, args);
        return o == null ? "" : String.valueOf(o);
    }

    @SuppressWarnings("unchecked")
    private List<String> list(Object o) {
        List<String> out = new ArrayList<>();
        if (o instanceof List) for (Object x : (List<Object>) o) out.add(String.valueOf(x));
        return out;
    }

    // ✅ "Support > Financial Reports > Invoices" (Children > Billing > Invoices uses the same URL)
    @Override
    public String getMenuPath() {
        return text("var m=(window.menuData||[]).filter(function(x){return x.url==='invoices';});"
                + "var s=m.filter(function(x){return x.topMenu==='Support';})[0]||m[0];"
                + "return s ? s.topMenu+' > '+s.subMenu+' > '+s.title : '';");
    }

    @Override
    public List<String> getAllMenuPaths() {
        return list(jsx().executeScript("return (window.menuData||[]).filter(function(x){return x.url==='invoices';})"
                + ".map(function(s){return s.topMenu+' > '+s.subMenu+' > '+s.title;});"));
    }

    // ✅ h2 "Invoice Records Current Year (Jan 2026 - Dec 2026)"
    @Override
    public String getHeading() {
        return text("var h=[].filter.call(document.querySelectorAll('h2,h5'),function(e){return /^\\s*Invoice Records/.test(e.textContent) && e.offsetWidth>0;})[0];"
                + "return h?h.textContent.replace(/\\u00a0/g,' ').replace(/\\s+/g,' ').trim():'';");
    }

    @Override
    public String getInvoiceCountText() {
        return text("var m=document.body.innerText.match(/Invoice Records[^\\n]*\\n+\\s*(\\d[\\d,]* invoices?)/); return m?m[1]:'';");
    }

    // ✅ Orange note "Total 5514 invoices found but max 1000 invoices are shown. Please restrict your search criteria"
    @Override
    public String getMaxRowsNote() {
        return text("var b=[].filter.call(document.querySelectorAll('.clx-note-box.clx-note-warn'),function(e){return e.offsetWidth>0;})[0];"
                + "return b ? b.textContent.replace(/\\s+/g,' ').trim() : '';");
    }

    // ✅ DataTables buttons in order, e.g. [Download Report, Download All 5514 Records]
    public List<String> getTableButtons() {
        return list(jsx().executeScript("return [].map.call(document.querySelectorAll('#dt_invoice_list_wrapper .dt-buttons .dt-button'),function(b){return b.textContent.replace(/\\s+/g,' ').trim();});"));
    }

    // ✅ The export title the Download Report button uses (file name without .csv)
    public String getDownloadReportTitle() {
        return text("try{var o=[];(jQuery('" + TABLE + "').DataTable().settings()[0]._buttons||[]).forEach(function(g){(g.inst.s.buttons||[]).forEach(function(x){"
                + "var t=x.conf.title; o.push(typeof t==='function'?t():(t||''));});}); return o[0]||'';}catch(e){return '';}");
    }

    public void clickDownloadAll() throws InterruptedException {
        hideApiDebugPanel();
        Object ok = jsx().executeScript("var b=[].filter.call(document.querySelectorAll('#dt_invoice_list_wrapper .dt-buttons .dt-button'),function(b){return /^\\s*Download All/.test(b.textContent);})[0];"
                + "if(!b) return false; b.click(); return true;");
        if (!Boolean.TRUE.equals(ok)) throw new IllegalStateException("No Download All button");
        System.out.println("▶ Download All clicked");
        Thread.sleep(2000);
    }

    // ✅ Last column header (Action) of the visible table
    public String getLastColumnHeader() {
        return text("var h=[].filter.call(document.querySelectorAll('" + TABLE + " thead th'),function(h){return h.offsetWidth>0;}); return h.length?h[h.length-1].textContent.trim():'';");
    }

    // ════════════════ Revert Credit Adjustment ════════════════
    // ✅ Rows with the Revert icon: [invoiceId, childId, amount, paid, status]
    @SuppressWarnings("unchecked")
    public List<List<String>> getRevertRows() {
        Object o = jsx().executeScript("return jQuery('" + TABLE + "').DataTable().rows({search:'applied'}).nodes().toArray()"
                + ".filter(function(r){return r.lastElementChild.querySelector('.revert_credit_adjustment');}).map(function(r){var c=r.children;"
                + " function t(i){return c[i].textContent.replace(/\\s+/g,' ').trim();} return [t(1),t(3),t(8),t(9),t(10)];});");
        List<List<String>> out = new ArrayList<>();
        if (o instanceof List) for (Object r : (List<Object>) o) out.add(list(r));
        return out;
    }

    // ✅ Clicks Revert (the native confirm is answered by startCapture) and returns the message shown;
    //    the page may reload after success, so the message is also kept in sessionStorage
    public String clickRevert(String invoiceId) throws InterruptedException {
        goToRowPage(invoiceId);
        jsx().executeScript("try{sessionStorage.removeItem('qaInvMsg');}catch(e){}"
                + "var obs=new MutationObserver(function(){var o=[];document.querySelectorAll('.form-update-message,.flash-msg').forEach(function(e){"
                + " if(e.offsetWidth>0&&e.textContent.trim()) o.push(e.textContent.replace(/\\s+/g,' ').replace(/^×\\s*(Close)?\\s*/,'').trim());});"
                + " if(o.length){try{sessionStorage.setItem('qaInvMsg',o.join(' | '));}catch(e){}}});"
                + "obs.observe(document.body,{childList:true,subtree:true,characterData:true});");
        Object ok = jsx().executeScript("var I=arguments[0]; var b=[].filter.call(document.querySelectorAll('" + TABLE + " .invoice_id'),function(e){return e.textContent.trim()===I;})[0];"
                + "if(!b) return false; var a=b.closest('tr').querySelector('.revert_credit_adjustment'); if(!a) return false;"
                + "a.scrollIntoView({block:'center'}); a.click(); return true;", invoiceId);
        if (!Boolean.TRUE.equals(ok)) throw new IllegalArgumentException("No Revert icon for invoice " + invoiceId);
        System.out.println("▶ Revert Credit Adjustment clicked for invoice " + invoiceId);
        for (int i = 0; i < 40; i++) {
            Thread.sleep(500);
            String m = getSavedMessage();
            if (m.isEmpty()) m = getPageMessage();
            if (!m.isEmpty()) return m;
        }
        return "";
    }

    public String getSavedMessage() {
        try {
            return text("try{return sessionStorage.getItem('qaInvMsg')||'';}catch(e){return '';}");
        } catch (Exception e) {
            return "";
        }
    }

    // ✅ Column values as DataTables sorts them: HTML stripped but NOT trimmed (some names start with a space)
    public List<String> getOrderedRawColumnValues(String header) {
        int i = getAllColumnHeaders().indexOf(header);
        return list(jsx().executeScript("var dt=jQuery('" + TABLE + "').DataTable();"
                + "return dt.column(arguments[0],{search:'applied',order:'applied'}).data().toArray().map(function(v){return String(v).replace(/<.*?>/g,'');});", i));
    }

    // ✅ Count of filtered rows per Status label, e.g. {Voided=987, Void=13}
    @SuppressWarnings("unchecked")
    public java.util.Map<String, Long> getStatusCounts() {
        Object o = jsx().executeScript("var m={}, i=[].map.call(document.querySelectorAll('" + TABLE + " thead th'),function(h){return h.textContent.trim();}).indexOf('Status');"
                + "jQuery('" + TABLE + "').DataTable().rows({search:'applied'}).nodes().toArray().forEach(function(r){var s=r.children[i].textContent.trim(); m[s]=(m[s]||0)+1;}); return m;");
        java.util.Map<String, Long> out = new java.util.TreeMap<>();
        if (o instanceof java.util.Map) ((java.util.Map<String, Object>) o).forEach((k, v) -> out.put(k, ((Number) v).longValue()));
        return out;
    }
}
