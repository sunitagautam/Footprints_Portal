package pages.Support.FinancialReports;

import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.WebDriverWait;
import utils.IAutoConstant;

import java.io.File;
import java.time.Duration;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// ═══════════════════════════════════════════════════════════════
// Shared helpers for the read-only Support → Financial Reports pages (Kits Data, Upfront Invoice, Plans & Pricing,
// Discount Usage Report, Admissions Report). Each page has one DataTables grid (client side) and a filter form that
// posts back to the same URL. Selectors confirmed live 2026-12-16 (as Rakesh) — see CLAUDE.md
// "Requirements — Support → Financial Reports".
// Rows are read from DataTables' own data (hidden "never" / responsive columns included), keyed by header text,
// HTML stripped.
// ═══════════════════════════════════════════════════════════════
public class FinancialReportPage {

    protected final WebDriver driver;
    protected final WebDriverWait wait;
    protected final String table;   // CSS selector of the report table
    protected final String url;     // page url without host, e.g. kit_finance_data
    public static final String POP = "#popdown-dialog";

    public FinancialReportPage(WebDriver driver, String table, String url) {
        this.driver = driver;
        this.table = table;
        this.url = url;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(IAutoConstant.EXPLICIT_WAIT));
    }

    protected JavascriptExecutor js() { return (JavascriptExecutor) driver; }

    protected String str(String script, Object... args) {
        Object o = js().executeScript(script, args);
        return o == null ? "" : String.valueOf(o);
    }

    @SuppressWarnings("unchecked")
    protected List<String> strings(Object o) {
        List<String> out = new ArrayList<>();
        if (o instanceof List) for (Object x : (List<Object>) o) out.add(String.valueOf(x));
        return out;
    }

    protected int num(String script, Object... args) {
        Object o = js().executeScript(script, args);
        return o instanceof Number ? ((Number) o).intValue() : -1;
    }

    protected String dt() { return "jQuery('" + table + "').DataTable()"; }

    public void hideApiDebugPanel() {
        js().executeScript("var p=document.getElementById('api-debug-panel'); if(p) p.style.display='none';");
    }

    // ✅ Waits until the report table is a DataTable
    public boolean isPageLoaded() {
        try {
            wait.until(d -> Boolean.TRUE.equals(((JavascriptExecutor) d).executeScript(
                    "return !!(window.jQuery && jQuery.fn.dataTable && document.querySelector(arguments[0]) && jQuery.fn.dataTable.isDataTable(arguments[0]));", table)));
            hideApiDebugPanel();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public List<String> getMenuPaths() {
        return strings(js().executeScript("var U=arguments[0]; return (window.menuData||[]).filter(function(x){return x.url===U;}).map(function(x){return x.topMenu+' > '+x.subMenu+' > '+x.title;});", url));
    }

    // ✅ Visible h2 / h5 heading of the content area
    public String getHeading() {
        return str("var h=[].filter.call(document.querySelectorAll('.content-wrapper h2, .content-wrapper h5, .page-content h2'),function(h){return h.offsetWidth>0 && h.textContent.trim();})[0];"
                + " return h?h.textContent.replace(/\\s+/g,' ').trim():'';");
    }

    // ✅ Text of the content area (for notes / counts)
    public String getContentText() {
        return str("var c=document.querySelector('.content-wrapper')||document.body; var p=document.getElementById('api-debug-panel');"
                + " var t=c.innerText; if(p) t=t.replace(p.innerText,''); return t.replace(/\\s+/g,' ').trim();");
    }

    // ════════════════ Form helpers (by name or id) ════════════════
    protected String field(String nameOrId) {
        return "(document.getElementById('" + nameOrId + "')||document.querySelector('[name=\"" + nameOrId + "\"]'))";
    }

    public String getSelectedText(String nameOrId) {
        return str("var e=" + field(nameOrId) + "; if(!e) return ''; return e.tagName==='SELECT'?[].filter.call(e.options,function(o){return o.selected;}).map(function(o){return o.text.trim();}).join(', '):e.value;");
    }

    public String getSelectedValue(String nameOrId) {
        return str("var e=" + field(nameOrId) + "; return e?e.value:'';");
    }

    public List<String> getOptions(String nameOrId) {
        return strings(js().executeScript("var e=" + field(nameOrId) + "; return e?[].map.call(e.options,function(o){return o.text.trim();}):[];"));
    }

    public List<String> getOptionValues(String nameOrId) {
        return strings(js().executeScript("var e=" + field(nameOrId) + "; return e?[].map.call(e.options,function(o){return o.value;}):[];"));
    }

    // ✅ Selects by option value (select2 / multiselect kept in step)
    public void selectValue(String nameOrId, String value) {
        js().executeScript("var e=" + field(nameOrId) + "; e.value=arguments[0]; if(window.jQuery){ jQuery(e).trigger('change'); try{ jQuery(e).multiselect('refresh'); }catch(x){} }", value);
        System.out.println("▶ " + nameOrId + " = " + value);
    }

    // ✅ Selects by option text
    public void selectText(String nameOrId, String text) {
        js().executeScript("var e=" + field(nameOrId) + ", T=arguments[0]; var o=[].filter.call(e.options,function(x){return x.text.trim()===T;})[0]; if(!o) throw new Error('No option '+T);"
                + " e.value=o.value; if(window.jQuery){ jQuery(e).trigger('change'); }", text);
        System.out.println("▶ " + nameOrId + " = " + text);
    }

    // ✅ Multi-select: ticks exactly the given option values (bootstrap-multiselect refreshed)
    public void selectMany(String nameOrId, List<String> values) {
        js().executeScript("var e=" + field(nameOrId) + ", V=arguments[0]; [].forEach.call(e.options,function(o){o.selected=V.indexOf(o.value)>=0;});"
                + " if(window.jQuery){ try{ jQuery(e).multiselect('refresh'); }catch(x){} }", values);
        System.out.println("▶ " + nameOrId + " = " + values);
    }

    // ✅ Clicks a submit control and waits for the reload
    protected void submit(String css) throws InterruptedException {
        hideApiDebugPanel();
        js().executeScript("document.querySelector(arguments[0]).click();", css);
        System.out.println("▶ Submit " + css);
        Thread.sleep(3000);
        isPageLoaded();
    }

    // ════════════════ Table ════════════════
    public List<String> getHeaders() {
        return strings(js().executeScript("return " + dt() + ".columns().header().toArray().map(function(h){return h.textContent.replace(/\\u00a0/g,' ').replace(/\\s+/g,' ').trim();});"));
    }

    // ✅ Headers that are not "never" (shown, or folded by the responsive layout)
    public List<String> getShownHeaders() {
        return strings(js().executeScript("return " + dt() + ".columns().header().toArray().filter(function(h){return !/\\bnever\\b/.test(h.className);}).map(function(h){return h.textContent.replace(/\\u00a0/g,' ').replace(/\\s+/g,' ').trim();});"));
    }

    public List<String> getNeverHeaders() {
        return strings(js().executeScript("return " + dt() + ".columns().header().toArray().filter(function(h){return /\\bnever\\b/.test(h.className);}).map(function(h){return h.textContent.replace(/\\u00a0/g,' ').replace(/\\s+/g,' ').trim();});"));
    }

    // ✅ Rows (search applied, DataTables order) keyed by header; text of each column's own cell (falls back to the row
    //    data when DataTables has no node), HTML stripped; max = 0 → all
    @SuppressWarnings("unchecked")
    public List<Map<String, String>> getRows(int max) {
        Object o = js().executeScript("var dt=" + dt() + ", M=arguments[0], H=dt.columns().header().toArray().map(function(h){return h.textContent.replace(/\\u00a0/g,' ').replace(/\\s+/g,' ').trim();});"
                + " var d=document.createElement('div'), out=[], idx=dt.rows({search:'applied',order:'applied'}).indexes().toArray(); if(M>0) idx=idx.slice(0,M);"
                + " idx.forEach(function(ri){ var data=dt.row(ri).data(), m={};"
                + "  for(var i=0;i<H.length;i++){ var nd=dt.cell(ri,i).node(); var t;"
                + "   if(nd){ t=nd.textContent; } else { var v=Array.isArray(data)?data[i]:''; d.innerHTML=(v==null?'':String(v)); t=d.textContent||''; }"
                + "   m[H[i]]=t.replace(/\\u00a0/g,' ').replace(/\\s+/g,' ').trim(); } out.push(m); }); return out;", max);
        List<Map<String, String>> out = new ArrayList<>();
        if (o instanceof List) for (Object x : (List<Object>) o) {
            Map<String, String> m = new LinkedHashMap<>();
            ((Map<String, Object>) x).forEach((k, v) -> m.put(k, String.valueOf(v)));
            out.add(m);
        }
        return out;
    }

    // ✅ Raw HTML of each cell of the first n rows (to check links / icons)
    public List<String> getRowHtml(int n) {
        return strings(js().executeScript("return " + dt() + ".rows({search:'applied',order:'applied'}).nodes().toArray().slice(0,arguments[0]).map(function(r){return r.outerHTML.replace(/\\s+/g,' ');});", n));
    }

    public int getRowCount() { return num("return " + dt() + ".rows({search:'applied'}).count();"); }

    public int getTotalCount() { return num("return " + dt() + ".rows().count();"); }

    public int getPageLength() { return num("return " + dt() + ".page.len();"); }

    public String getLengthMenu() { return str("return JSON.stringify(" + dt() + ".settings()[0].aLengthMenu);"); }

    public void setPageLength(int n) throws InterruptedException {
        js().executeScript(dt() + ".page.len(arguments[0]).draw();", n);
        Thread.sleep(800);
    }

    public int getRowsOnPage() { return num("return " + dt() + ".rows({page:'current'}).count();"); }

    public String getInfoText() {
        return str("var t=document.querySelector(arguments[0]); var w=t?t.closest('.dataTables_wrapper'):null; var i=(w||document).querySelector('.dataTables_info');"
                + " return i?i.textContent.replace(/\\u00a0/g,' ').replace(/\\s+/g,' ').trim():'';", table);
    }

    public String getEmptyMessage() {
        return str("var e=document.querySelector(arguments[0]+' td.dataTables_empty'); return e?e.textContent.trim():'';", table);
    }

    public String getOrder() { return str("return JSON.stringify(" + dt() + ".order());"); }

    public void search(String keyword) throws InterruptedException {
        js().executeScript(dt() + ".search(arguments[0]).draw();", keyword);
        Thread.sleep(1000);
    }

    public void nextPage() throws InterruptedException {
        js().executeScript(dt() + ".page('next').draw('page');");
        Thread.sleep(800);
    }

    public void previousPage() throws InterruptedException {
        js().executeScript(dt() + ".page('previous').draw('page');");
        Thread.sleep(800);
    }

    public int getCurrentPage() { return num("return " + dt() + ".page.info().page;") + 1; }

    // ✅ Clicks a header (real DataTables sort); returns the order after the click
    public String sortBy(String header) throws InterruptedException {
        js().executeScript("var dt=" + dt() + ", A=arguments[0]; var i=dt.columns().header().toArray().findIndex(function(h){return h.textContent.replace(/\\u00a0/g,' ').replace(/\\s+/g,' ').trim()===A;});"
                + " var cur=dt.order(); var dir=(cur.length&&cur[0][0]===i&&cur[0][1]==='asc')?'desc':'asc'; dt.order([i,dir]).draw();", header);
        Thread.sleep(800);
        return getOrder();
    }

    public int columnIndex(String header) {
        return getHeaders().indexOf(header);
    }

    // ✅ The DataTables export buttons: [text, title, filename, extension]
    public List<String> getExportButtons() {
        return strings(js().executeScript("try{ return " + dt() + ".settings()[0]._buttons[0].inst.s.buttons.map(function(b){var c=b.conf; return [c.text,c.title,c.filename,c.extension,JSON.stringify(c.exportOptions||{})].join(' | ');}); }catch(e){ return []; }"));
    }

    // ✅ Clicks the DataTables export button and returns the newest matching file in ~/Downloads (null = none in 30 s)
    public File downloadExport(String fileStartsWith) throws InterruptedException {
        hideApiDebugPanel();
        long start = System.currentTimeMillis();
        // The export button of THIS table (a page can have several DataTables, each with its own buttons)
        js().executeScript("var t=document.querySelector(arguments[0]); var w=t?t.closest('.dataTables_wrapper'):null;"
                + " var b=(w&&w.querySelector('.dt-buttons .dt-button, .dt-buttons a, .dt-buttons button'))||document.querySelector('.dt-buttons .dt-button, .dt-buttons a, .dt-buttons button'); b.click();", table);
        System.out.println("▶ Download clicked");
        return waitForDownload(fileStartsWith, start);
    }

    public static File waitForDownload(String fileStartsWith, long since) throws InterruptedException {
        File dir = new File(System.getProperty("user.home"), "Downloads");
        for (int i = 0; i < 30; i++) {
            File best = null;
            File[] f = dir.listFiles((d, nm) -> nm.startsWith(fileStartsWith) && !nm.startsWith(".") && !nm.endsWith(".crdownload"));
            if (f != null) for (File x : f) if (x.lastModified() >= since - 2000 && (best == null || x.lastModified() > best.lastModified())) best = x;
            if (best != null && best.length() > 0) return best;
            Thread.sleep(1000);
        }
        return null;
    }

    // ════════════════ Popups (popdown) ════════════════
    // ✅ Clicks the first link matching css in the table and returns the popup text ("" = none in 20 s)
    public String openPopup(String linkCss) throws InterruptedException {
        hideApiDebugPanel();
        js().executeScript("var a=document.querySelector(arguments[0]); if(!a) throw new Error('No '+arguments[0]); a.scrollIntoView({block:'center'}); a.click();", linkCss);
        for (int i = 0; i < 40; i++) {
            Thread.sleep(500);
            String t = getPopupText();
            if (t.length() > 30) return t;
        }
        return "";
    }

    public String getPopupText() {
        return str("var p=document.querySelector(arguments[0]); return p && p.offsetWidth>0 ? p.innerText.replace(/\\s+/g,' ').trim() : '';", POP);
    }

    public List<String> getPopupFields() {
        return strings(js().executeScript("var p=document.querySelector(arguments[0]); if(!p) return [];"
                + " return [].map.call(p.querySelectorAll('input:not([type=hidden]),select,textarea,button'),function(e){return e.tagName+'#'+e.id;});", POP));
    }

    public List<String> getPopupOptions(String selectId) {
        return strings(js().executeScript("var s=document.querySelector(arguments[0]+' #'+arguments[1]); return s?[].map.call(s.options,function(o){return o.text.trim();}):[];", POP, selectId));
    }

    public void closePopup() throws InterruptedException {
        js().executeScript("var P=arguments[0]; var b=document.querySelector(P+' .close-popdown'); if(b) b.click(); var o=document.getElementById('popdown-opacity'); if(o) o.style.display='none';"
                + " var p=document.querySelector(P); if(p) p.style.display='none'; [].forEach.call(document.querySelectorAll('.modal-backdrop'),function(x){x.remove();});", POP);
        Thread.sleep(700);
    }

    // ✅ "Sorry! You are not authorise…" style refusal on the page
    public boolean isAccessRefused() {
        return getContentText().matches("(?is).*(not authori[sz]e|access denied).*");
    }
}
