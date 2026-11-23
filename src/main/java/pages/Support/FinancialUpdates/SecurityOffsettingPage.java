package pages.Support.FinancialUpdates;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.WebDriverWait;
import utils.IAutoConstant;

import java.time.Duration;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// ═══════════════════════════════════════════════════════════════
// SECURITY OFFSETTING (Support → Financial Updates → Security Offsetting, /security_offsetting) — read-only report
// Selectors confirmed live 2026-11-23 (as Rakesh) — see CLAUDE.md "Requirements — Support → Financial Updates".
//
// Heading h5 "Security Offsetting". Filter form #dateform (posts back): Center #center_id (select2, "--Select--" = all),
// Date From #date_from / Date To #date_to (pickadate, yyyy-mm-dd; default today − 3 months → today; To min = From,
// max today), Submit input[name=filter_list], Reset #btn_reset. List API financialsupport/listOffsettingSecurityFeeList.
// Table table.datatable-security-listing (client side, 10 per page, order Child Id desc, CSV "Download Report"
// Security_Offsetting_Report_dd_mm_yyyy). Each row = one invoice adjusted from a child's security deposit.
// DOM cells (15): 0 Child Id (never) | 1 Child Name (never) | 2 Child Id (account_statement link) | 3 Child Name
// (pop_child_info) | 4 Center | 5 Deposited | 6 Balance | 7 Refunded | 8 Total Adjusted | 9 Invoice Date |
// 10 Invoice Number | 11 Invoice Adjusted | 12 Invoice Net Amount | 13 Invoice CGST | 14 Invoice SGST.
// ═══════════════════════════════════════════════════════════════
public class SecurityOffsettingPage {

    WebDriver driver;
    WebDriverWait wait;

    public static final String TABLE = "table.datatable-security-listing";
    private static final String POP = "#popdown-dialog";
    public static final List<String> KEYS = Arrays.asList("Child Id", "Child Name", "Center", "Deposited", "Balance", "Refunded",
            "Total Adjusted", "Invoice Date", "Invoice Number", "Invoice Adjusted", "Invoice Net Amount", "Invoice CGST", "Invoice SGST");

    public SecurityOffsettingPage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(IAutoConstant.EXPLICIT_WAIT));
    }

    private JavascriptExecutor js() { return (JavascriptExecutor) driver; }

    private String str(String script, Object... args) {
        Object o = js().executeScript(script, args);
        return o == null ? "" : String.valueOf(o);
    }

    @SuppressWarnings("unchecked")
    private List<String> strings(Object o) {
        List<String> out = new ArrayList<>();
        if (o instanceof List) for (Object x : (List<Object>) o) out.add(String.valueOf(x));
        return out;
    }

    @SuppressWarnings("unchecked")
    private Map<String, String> map(Object o) {
        Map<String, String> m = new LinkedHashMap<>();
        if (o instanceof Map) ((Map<String, Object>) o).forEach((k, v) -> m.put(k, String.valueOf(v)));
        return m;
    }

    private boolean isShown(By by) {
        for (WebElement e : driver.findElements(by))
            try { if (e.isDisplayed()) return true; } catch (Exception ignored) { }
        return false;
    }

    public void hideApiDebugPanel() {
        js().executeScript("var p=document.getElementById('api-debug-panel'); if(p) p.style.display='none';");
    }

    public boolean isPageLoaded() {
        try {
            wait.until(d -> !d.findElements(By.cssSelector("#dateform #btn_reset")).isEmpty()
                    && Boolean.TRUE.equals(((JavascriptExecutor) d).executeScript(
                    "return !!(window.jQuery && jQuery.fn.dataTable && jQuery.fn.dataTable.isDataTable('" + TABLE + "'));")));
            hideApiDebugPanel();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public String getMenuPath() {
        return str("var s=(window.menuData||[]).filter(function(x){return x.url==='security_offsetting';})[0]; return s ? s.topMenu+' > '+s.subMenu+' > '+s.title : '';");
    }

    public String getHeading() {
        return str("var h=[].filter.call(document.querySelectorAll('h5'),function(h){return h.offsetWidth>0 && /Offsetting/.test(h.textContent);})[0]; return h?h.textContent.replace(/\\s+/g,' ').trim():'';");
    }

    public List<String> getFilterLabels() {
        return strings(js().executeScript("return [].filter.call(document.querySelectorAll('#dateform label'),function(l){return l.offsetWidth>0 && l.textContent.trim();})"
                + ".map(function(l){return l.textContent.replace(/\\s+/g,' ').trim();});"));
    }

    // ════════════════ Filters ════════════════
    public String getValue(String id) {
        return str("var e=document.querySelector('#dateform #'+arguments[0]); if(!e) return ''; return e.tagName==='SELECT'?(e.selectedIndex<0?'':e.options[e.selectedIndex].text.trim()):e.value;", id);
    }

    // ✅ Sets a date through pickadate; the page's own "set" handler for Date From throws
    // "ReferenceError: todayDate is not defined" (bug) — it is caught here and returned ("" when none)
    public String setDate(String id, String iso) {
        String err = str("var p=jQuery('#dateform #'+arguments[0]).pickadate('picker'); var d=arguments[1].split('-');"
                + "try { p.set('select',[+d[0],+d[1]-1,+d[2]]); return ''; } catch(e) { return e.name+': '+e.message; }", id, iso);
        System.out.println("▶ " + id + " = " + iso + " → " + getValue(id) + (err.isEmpty() ? "" : " (page error: " + err + ")"));
        return err;
    }

    // ✅ "min" / "max" of a date picker as yyyy-mm-dd ("" when unlimited)
    public String getDateLimit(String id, String which) {
        return str("var p=jQuery('#dateform #'+arguments[0]).pickadate('picker'); var d=p.get(arguments[1]); return d && d.obj && isFinite(d.year) ? p.get(arguments[1],'yyyy-mm-dd') : '';", id, which);
    }

    public List<String> getCenterOptions() {
        return strings(js().executeScript("return [].map.call(document.querySelectorAll('#center_id option'),function(o){return o.text.trim()+'='+o.value;});"));
    }

    public void setCenterByName(String name) {
        js().executeScript("var s=document.getElementById('center_id'), N=arguments[0]; var o=[].filter.call(s.options,function(x){return x.text.trim()===N;})[0]; if(o) jQuery(s).val(o.value).trigger('change');", name);
        System.out.println("▶ Center = " + name);
    }

    public void clickSubmit() throws InterruptedException {
        hideApiDebugPanel();
        js().executeScript("document.querySelector('#dateform input[name=filter_list]').click();");
        System.out.println("▶ Submit clicked");
        Thread.sleep(2500);
        isPageLoaded();
    }

    public void clickReset() throws InterruptedException {
        hideApiDebugPanel();
        js().executeScript("document.querySelector('#dateform #btn_reset').click();");
        System.out.println("▶ Reset clicked");
        Thread.sleep(2500);
        isPageLoaded();
    }

    // ════════════════ Table ════════════════
    public List<String> getDefinedHeaders() {
        return strings(js().executeScript("return [].filter.call(document.querySelectorAll('" + TABLE + " thead th'),function(h){return !/\\bnever\\b/.test(h.className);})"
                + ".map(function(h){return h.textContent.replace(/\\u00a0/g,' ').replace(/\\s+/g,' ').trim();});"));
    }

    // ✅ Rows (search applied): the 13 visible cells (last 13 of the row) + idHref / nameHref
    @SuppressWarnings("unchecked")
    public List<Map<String, String>> getRows() {
        Object o = js().executeScript("var K=arguments[0]; return jQuery('" + TABLE + "').DataTable().rows({search:'applied'}).nodes().toArray().map(function(r){"
                + " var c=[].slice.call(r.children); c=c.slice(c.length-K.length); var out={};"
                + " for(var i=0;i<K.length;i++) out[K[i]]=c[i].textContent.replace(/\\u00a0/g,' ').replace(/\\s+/g,' ').trim();"
                + " var a=c[0].querySelector('a'), b=c[1].querySelector('a'); out.idHref=a?a.getAttribute('href')+'|'+(a.getAttribute('target')||''):'';"
                + " out.nameHref=b?b.getAttribute('href')+'|'+b.className:''; return out;});", KEYS);
        List<Map<String, String>> out = new ArrayList<>();
        if (o instanceof List) for (Object x : (List<Object>) o) out.add(map(x));
        return out;
    }

    public int getRowCount() {
        return ((Number) js().executeScript("return jQuery('" + TABLE + "').DataTable().rows({search:'applied'}).count();")).intValue();
    }

    public int getPageLength() {
        return ((Number) js().executeScript("return jQuery('" + TABLE + "').DataTable().page.len();")).intValue();
    }

    public String getInfoText() {
        return str("var i=document.querySelector('.dataTables_info');return i?i.textContent.replace(/\\u00a0/g,' ').replace(/\\s+/g,' ').trim():'';");
    }

    public String getEmptyMessage() {
        return str("var e=document.querySelector('" + TABLE + " td.dataTables_empty');return e?e.textContent.trim():'';");
    }

    public String getOrder() {
        return str("return JSON.stringify(jQuery('" + TABLE + "').DataTable().order());");
    }

    public boolean isSearchBoxVisible() { return isShown(By.cssSelector(".dataTables_filter input")); }

    public boolean isPaginationVisible() { return isShown(By.cssSelector(".dataTables_paginate")); }

    public String getDownloadButtonText() {
        return str("var b=document.querySelector('.dt-buttons .dt-button');return b?b.textContent.replace(/\\s+/g,' ').trim():'';");
    }

    public void clickDownload() throws InterruptedException {
        hideApiDebugPanel();
        js().executeScript("document.querySelector('.dt-buttons .dt-button').click();");
        System.out.println("▶ Download Report clicked");
        Thread.sleep(1500);
    }

    public void searchTable(String keyword) throws InterruptedException {
        js().executeScript("jQuery('" + TABLE + "').DataTable().search(arguments[0]).draw(); var i=document.querySelector('.dataTables_filter input'); if(i) i.value=arguments[0];", keyword);
        Thread.sleep(1000);
    }

    public void clickNextPage() throws InterruptedException {
        js().executeScript("document.querySelector('.dataTables_paginate .paginate_button.next').click();");
        Thread.sleep(800);
    }

    public int getCurrentPage() {
        return ((Number) js().executeScript("return jQuery('" + TABLE + "').DataTable().page.info().page;")).intValue() + 1;
    }

    public void clickColumnHeader(String header) throws InterruptedException {
        js().executeScript("var A=arguments[0]; [].filter.call(document.querySelectorAll('" + TABLE + " thead th'), function(h){return h.textContent.replace(/\\s+/g,' ').trim()===A && h.offsetWidth>0;})[0].click();", header);
        Thread.sleep(800);
    }

    public String getHeaderSortClass(String header) {
        return str("var A=arguments[0]; var h=[].filter.call(document.querySelectorAll('" + TABLE + " thead th'), function(h){return h.textContent.replace(/\\s+/g,' ').trim()===A && !/never/.test(h.className);})[0]; return h?h.className:'';", header);
    }

    // ════════════════ Child Info popup ════════════════
    public String openChildInfo(String childId) throws InterruptedException {
        hideApiDebugPanel();
        js().executeScript("var a=document.querySelector('" + TABLE + " a[href=\"pop_child_info?pop=yes&child_id='+arguments[0]+'\"]'); if(a){a.scrollIntoView({block:'center'}); a.click();}", childId);
        for (int i = 0; i < 40; i++) {
            Thread.sleep(500);
            String t = str("var p=document.querySelector('" + POP + "'); return p && p.offsetWidth>0 ? p.innerText.replace(/\\s+/g,' ').trim() : '';");
            if (t.length() > 40) return t;
        }
        return "";
    }

    public void closePopup() throws InterruptedException {
        js().executeScript("var b=document.querySelector('" + POP + " .close-popdown'); if(b) b.click(); var o=document.getElementById('popdown-opacity'); if(o) o.style.display='none'; var p=document.querySelector('" + POP + "'); if(p) p.style.display='none';");
        Thread.sleep(700);
    }
}
