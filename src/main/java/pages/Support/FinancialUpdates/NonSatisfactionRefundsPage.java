package pages.Support.FinancialUpdates;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.ui.WebDriverWait;
import utils.IAutoConstant;

import java.time.Duration;
import java.time.LocalDate;
import java.time.ZoneId;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// ═══════════════════════════════════════════════════════════════
// NON SATISFACTION REFUNDS (Support → Financial Updates → Non Satisfaction Refunds, /non_satisfaction_refund)
// All selectors confirmed live 2026-11-19 (after the "clx" redesign) — see CLAUDE.md
// "Requirements — Support → Financial Updates".
//
// "Issue Non Satisfaction Refund" form #frm_refund: Child (select2 #refund_child_id, active + paused children),
// Request Date (pickadate #refund_date, readonly), Comments (#refund_comments), Add Request (#add_refund).
// Choosing a child → POST api/financials/saveNonSatisfactionRefund/ {show_refund_amount:'yes'} → info / warning
// flash in .panel-top-header ("Monthly billing is Rs. …, An amount of Rs. … will be credit…").
// Add Request → jQuery-validate ("Please Select child!", "Refund request date Required!", "Refund Comment Required!")
// → native confirm "Are you sure want to add Non Satisfaction Refund request?" → same API → flash cookie + reload,
// or a warning flash in .panel-top-header.
// List form #non_satis_refund: Center (select2 #center_selection, onchange submits the form).
// Table .dt-refund-payment (#DataTables_Table_0), 20 per page, Download Data (CSV, columns 0–5):
// Child ID (hidden) | Child Name | Request Date | Refund Reason | Approve/Reject Comment | Refund Amount |
// Approved/rejectDate & User By | Action (pending rows: .btn-approve / .btn-reject with base64 request-data).
// Approve modal #modal_form_update (#refund_amount, #comments, Submit) / Reject modal #modal_form_reject
// (#reject_comments, Reject): validation in .alert-*, native confirm, then flash in .error-msg + reload.
// ═══════════════════════════════════════════════════════════════
public class NonSatisfactionRefundsPage {

    WebDriver driver;
    WebDriverWait wait;

    private static final String FORM = "#frm_refund";
    private static final String TABLE = ".dt-refund-payment";
    private static final String APPROVE = "#modal_form_update";
    private static final String REJECT = "#modal_form_reject";

    public NonSatisfactionRefundsPage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver, Duration.ofSeconds(IAutoConstant.EXPLICIT_WAIT));
    }

    private JavascriptExecutor js() {
        return (JavascriptExecutor) driver;
    }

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

    private boolean isShown(By by) {
        for (WebElement e : driver.findElements(by))
            try {
                if (e.isDisplayed()) return true;
            } catch (Exception ignored) {
            }
        return false;
    }

    public void hideApiDebugPanel() {
        js().executeScript("var p=document.getElementById('api-debug-panel'); if(p) p.style.display='none';");
    }

    public boolean isPageLoaded() {
        try {
            wait.until(d -> !d.findElements(By.cssSelector(FORM + " #add_refund")).isEmpty()
                    && Boolean.TRUE.equals(((JavascriptExecutor) d).executeScript(
                    "return !!(window.jQuery && jQuery.fn.dataTable && jQuery.fn.dataTable.isDataTable('" + TABLE + "'));")));
            hideApiDebugPanel();
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public String getMenuPath() {
        return str("var s=(window.menuData||[]).filter(function(x){return x.url==='non_satisfaction_refund';})[0];"
                + "return s ? s.topMenu+' > '+s.subMenu+' > '+s.title : '';");
    }

    // ✅ h3 headings: "Issue Non Satisfaction Refund", "Non Satisfaction Refunds"
    public List<String> getHeadings() {
        return strings(js().executeScript("return [].filter.call(document.querySelectorAll('h3'),function(h){return h.offsetWidth>0 && /Satisfaction/.test(h.textContent);})"
                + ".map(function(h){return h.textContent.replace(/\\s+/g,' ').trim();});"));
    }

    public List<String> getFormLabels() {
        return strings(js().executeScript("return [].filter.call(document.querySelectorAll('" + FORM + " label.clx-lbl'),function(l){return l.offsetWidth>0;})"
                + ".map(function(l){return l.textContent.replace(/\\s+/g,' ').trim();});"));
    }

    // ════════════════ Issue form ════════════════
    public String getChildSelectionText() {
        return str("var c=jQuery('#refund_child_id').next('.select2').find('.select2-selection__rendered'); return c.length?c.text().trim():'';");
    }

    public int getChildOptionCount() {
        return ((Number) js().executeScript("return jQuery('#refund_child_id option').filter(function(){return this.value!=='';}).length;")).intValue();
    }

    // ✅ Option text for a child id, e.g. "Viraj Tibrew- 50920: Raghav Gupta, Noopur Maheshwari Gupta"; '' if not listed
    public String getChildOptionText(String childId) {
        return str("var o=jQuery('#refund_child_id option[value=\"'+arguments[0]+'\"]'); return o.length?o.text().trim():'';", childId);
    }

    // ✅ Selects a child through select2 — the page then calculates the refund amount (AJAX + flash)
    public void selectChild(String childId) throws InterruptedException {
        Object ok = js().executeScript("var s=jQuery('#refund_child_id'); if(!s.find('option[value=\"'+arguments[0]+'\"]').length) return false;"
                + "s.val(arguments[0]).trigger('change'); return true;", childId);
        if (!Boolean.TRUE.equals(ok)) throw new IllegalArgumentException("Child " + childId + " not in the Child dropdown");
        System.out.println("▶ Child selected: " + childId);
        waitForAjax();
    }

    public void clearChild() throws InterruptedException {
        js().executeScript("jQuery('#refund_child_id').val('').trigger('change');");
        Thread.sleep(500);
    }

    public String getCalculatedRefundAmount() {
        return str("return jQuery('" + FORM + " #refund_amount').val()||'';");
    }

    private void waitForAjax() throws InterruptedException {
        Thread.sleep(600);
        for (int i = 0; i < 60; i++) {
            Boolean busy = (Boolean) js().executeScript("return (jQuery.active||0)>0 || jQuery('.blockUI').length>0;");
            if (!Boolean.TRUE.equals(busy)) break;
            Thread.sleep(500);
        }
        Thread.sleep(400);
    }

    // ✅ Sets the Request Date through pickadate's own API (the input is readonly)
    public void setRequestDate(LocalDate date) throws InterruptedException {
        long ms = date.atStartOfDay(ZoneId.of("Asia/Kolkata")).toInstant().toEpochMilli();
        js().executeScript("jQuery('#refund_date').pickadate('picker').set('select', arguments[0]);", ms);
        Thread.sleep(300);
    }

    public void clearRequestDate() throws InterruptedException {
        js().executeScript("jQuery('#refund_date').pickadate('picker').clear();");
        Thread.sleep(300);
    }

    public String getRequestDateText() {
        return str("return jQuery('#refund_date').val()||'';");
    }

    public String getRequestDateSubmitValue() {
        return str("return jQuery('" + FORM + " input[name=refund_date_submit]').val()||'';");
    }

    // ✅ Picker limits as dates (yyyy-MM-dd), "" if none
    public String getRequestDateMin() {
        return str("var p=jQuery('#refund_date').pickadate('picker'); var m=p.get('min'); return m&&m.obj?m.obj.getFullYear()+'-'+('0'+(m.obj.getMonth()+1)).slice(-2)+'-'+('0'+m.obj.getDate()).slice(-2):'';");
    }

    public String getRequestDateMax() {
        return str("var p=jQuery('#refund_date').pickadate('picker'); var m=p.get('max'); return m&&m.obj?m.obj.getFullYear()+'-'+('0'+(m.obj.getMonth()+1)).slice(-2)+'-'+('0'+m.obj.getDate()).slice(-2):'';");
    }

    public String getRequestDatePlaceholder() {
        return str("return jQuery('#refund_date').attr('placeholder')||'';");
    }

    public void enterComments(String text) {
        WebElement t = driver.findElement(By.cssSelector(FORM + " #refund_comments"));
        t.clear();
        if (!text.isEmpty()) t.sendKeys(text);
    }

    public String getCommentsPlaceholder() {
        return str("return jQuery('" + FORM + " #refund_comments').attr('placeholder')||'';");
    }

    public boolean isAddRequestVisible() {
        return isShown(By.cssSelector(FORM + " #add_refund"));
    }

    public void clickAddRequest() throws InterruptedException {
        hideApiDebugPanel();
        js().executeScript("document.getElementById('add_refund').click();");
        System.out.println("▶ Add Request clicked");
        Thread.sleep(800);
    }

    // ✅ jQuery-validate errors shown in the issue form (field id → message)
    @SuppressWarnings("unchecked")
    public Map<String, String> getFormErrors() {
        Object o = js().executeScript("var out={}; document.querySelectorAll('" + FORM + " label.text-danger').forEach(function(l){"
                + "if(l.offsetWidth>0 && l.textContent.trim()) out[l.getAttribute('for')||l.id]=l.textContent.trim();}); return out;");
        Map<String, String> m = new LinkedHashMap<>();
        if (o instanceof Map) ((Map<String, Object>) o).forEach((k, v) -> m.put(k, String.valueOf(v)));
        return m;
    }

    // ✅ Flash message(s) at the top of the page (.panel-top-header / .flash-msg)
    public String getTopMessage() {
        return str("var o=[]; document.querySelectorAll('.flash-msg .alert').forEach(function(e){"
                + "if(e.closest('.modal')) return; var t=e.textContent.replace(/\\s+/g,' ').replace(/^×\\s*(Close)?\\s*/,'').trim(); if(e.offsetWidth>0 && t && o.indexOf(t)<0) o.push(t);}); return o.join(' | ');");
    }

    public String waitForTopMessage() throws InterruptedException {
        for (int i = 0; i < 30; i++) {
            String m = getTopMessage();
            if (!m.isEmpty()) return m;
            Thread.sleep(500);
        }
        return "";
    }

    public void waitForReload() throws InterruptedException {
        Thread.sleep(3000);
        isPageLoaded();
        Thread.sleep(500);
    }

    // ════════════════ Confirm capture ════════════════
    public void startCapture(boolean acceptConfirm) {
        // Kept in sessionStorage too: an accepted save reloads the page and wipes window variables
        js().executeScript("window.__confirms=[]; try{sessionStorage.setItem('qaNsrConfirms','[]');}catch(e){}"
                + "window.confirm=function(m){ window.__confirms.push(m);"
                + " try{var a=JSON.parse(sessionStorage.getItem('qaNsrConfirms')||'[]'); a.push(m); sessionStorage.setItem('qaNsrConfirms', JSON.stringify(a));}catch(e){}"
                + " return " + acceptConfirm + "; };");
    }

    public List<String> getCapturedConfirms() {
        return strings(js().executeScript("if (window.__confirms && window.__confirms.length) return window.__confirms;"
                + " try{ return JSON.parse(sessionStorage.getItem('qaNsrConfirms')||'[]'); }catch(e){ return []; }"));
    }

    // ════════════════ Center filter ════════════════
    public String getCenterText() {
        return str("var s=document.getElementById('center_selection'); return s.options[s.selectedIndex].text.trim();");
    }

    public List<String> getCenterOptions() {
        return strings(js().executeScript("return [].map.call(document.getElementById('center_selection').options,function(o){return o.text.trim();});"));
    }

    // ✅ Picks a centre by name; its onchange submits the form (page reload)
    public void selectCenter(String name) throws InterruptedException {
        Object ok = js().executeScript("var s=document.getElementById('center_selection'), N=arguments[0];"
                + "var o=[].filter.call(s.options,function(x){return x.text.trim()===N;})[0]; if(!o) return false;"
                + "s.value=o.value; s.form.submit(); return true;", name);
        if (!Boolean.TRUE.equals(ok)) throw new IllegalArgumentException("Centre not found: " + name);
        System.out.println("▶ Centre selected: " + name);
        waitForReload();
    }

    // ════════════════ Table ════════════════
    public List<String> getAllColumnHeaders() {
        return strings(js().executeScript("return [].map.call(document.querySelectorAll('" + TABLE + " thead th'), function(h){return h.textContent.replace(/\\u00a0/g,' ').replace(/\\s+/g,' ').trim();});"));
    }

    public List<String> getVisibleColumnHeaders() {
        return strings(js().executeScript("return [].filter.call(document.querySelectorAll('" + TABLE + " thead th'), function(h){return h.offsetWidth>0;})"
                + ".map(function(h){return h.textContent.replace(/\\u00a0/g,' ').replace(/\\s+/g,' ').trim();});"));
    }

    private int colIndex(String header) {
        int i = getAllColumnHeaders().indexOf(header);
        if (i < 0) throw new IllegalArgumentException("No column " + header + " in " + getAllColumnHeaders());
        return i;
    }

    public List<String> getColumnValues(String header) {
        return strings(js().executeScript("return jQuery('" + TABLE + "').DataTable().column(arguments[0],{search:'applied'}).data().toArray().map(function(v){"
                + "return jQuery('<div>').html(v).text().replace(/\\u00a0/g,' ').replace(/\\s+/g,' ').trim();});", colIndex(header)));
    }

    public List<String> getOrderedColumnValues(String header) {
        return strings(js().executeScript("return jQuery('" + TABLE + "').DataTable().column(arguments[0],{search:'applied',order:'applied'}).data().toArray().map(function(v){"
                + "return jQuery('<div>').html(v).text().replace(/\\u00a0/g,' ').replace(/\\s+/g,' ').trim();});", colIndex(header)));
    }

    public List<String> getPageColumnValues(String header) {
        return strings(js().executeScript("return jQuery('" + TABLE + "').DataTable().column(arguments[0],{page:'current'}).data().toArray().map(function(v){"
                + "return jQuery('<div>').html(v).text().replace(/\\u00a0/g,' ').replace(/\\s+/g,' ').trim();});", colIndex(header)));
    }

    // ✅ Every row of a child (header → text, plus "request_id", "approve"/"reject" yes|no, full "Refund Reason" from the popover)
    @SuppressWarnings("unchecked")
    public List<Map<String, String>> getRowsForChild(String childId) {
        Object o = js().executeScript("var C=arguments[0], hs=[].map.call(document.querySelectorAll('" + TABLE + " thead th'),function(h){return h.textContent.replace(/\\u00a0/g,' ').replace(/\\s+/g,' ').trim();});"
                + "return jQuery('" + TABLE + "').DataTable().rows().nodes().toArray().filter(function(r){return r.children[0].textContent.trim()===C;}).map(function(r){"
                + " var out={request_id:r.getAttribute('data-id')}; [].forEach.call(r.children,function(td,i){ out[hs[i]||('col'+i)]=td.textContent.replace(/\\u00a0/g,' ').replace(/\\s+/g,' ').trim();});"
                + " var a=r.querySelector('[data-popup=popover]'); out['Refund Reason Full']=a?(a.getAttribute('data-content')||''):'';"
                + " out.approve=r.querySelector('.btn-approve')?'yes':'no'; out.reject=r.querySelector('.btn-reject')?'yes':'no'; return out;});", childId);
        List<Map<String, String>> out = new ArrayList<>();
        if (o instanceof List) for (Object x : (List<Object>) o) {
            Map<String, String> m = new LinkedHashMap<>();
            ((Map<String, Object>) x).forEach((k, v) -> m.put(k, String.valueOf(v)));
            out.add(m);
        }
        return out;
    }

    // ✅ Action-cell text → count over every row ("Approved", "Reject", "Approve+Reject" for pending rows)
    @SuppressWarnings("unchecked")
    public Map<String, Long> getActionSummary() {
        Object o = js().executeScript("var out={}; jQuery('" + TABLE + "').DataTable().rows().nodes().toArray().forEach(function(r){var c=r.lastElementChild;"
                + " var k=(c.querySelector('.btn-approve')||c.querySelector('.btn-reject')) ? ((c.querySelector('.btn-approve')?'Approve':'')+(c.querySelector('.btn-reject')?'+Reject':'')) : c.textContent.trim();"
                + " out[k]=(out[k]||0)+1;}); return out;");
        Map<String, Long> m = new java.util.TreeMap<>();
        if (o instanceof Map) ((Map<String, Object>) o).forEach((k, v) -> m.put(k, ((Number) v).longValue()));
        return m;
    }

    public int getRowCount() {
        return ((Number) js().executeScript("return jQuery('" + TABLE + "').DataTable().rows({search:'applied'}).count();")).intValue();
    }

    public int getTotalRowCount() {
        return ((Number) js().executeScript("return jQuery('" + TABLE + "').DataTable().rows().count();")).intValue();
    }

    public int getPageRowCount() {
        return ((Number) js().executeScript("return jQuery('" + TABLE + "').DataTable().rows({page:'current'}).count();")).intValue();
    }

    public int getPageLength() {
        return ((Number) js().executeScript("return jQuery('" + TABLE + "').DataTable().page.len();")).intValue();
    }

    public String getInfoText() {
        return str("var i=document.querySelector('#DataTables_Table_0_info');return i?i.textContent.replace(/\\s+/g,' ').trim():'';");
    }

    public String getEmptyTableMessage() {
        return str("var e=document.querySelector('" + TABLE + " td.dataTables_empty');return e?e.textContent.trim():'';");
    }

    public String getSearchValue() {
        return str("var e=document.querySelector('#DataTables_Table_0_filter input'); return e?e.value:'';");
    }

    public boolean isSearchVisible() { return isShown(By.cssSelector("#DataTables_Table_0_filter input")); }

    public boolean isPaginationVisible() { return isShown(By.cssSelector("#DataTables_Table_0_paginate")); }

    public String getDownloadButtonText() {
        return str("var b=document.querySelector('#DataTables_Table_0_wrapper .dt-buttons .dt-button');return b?b.textContent.replace(/\\s+/g,' ').trim():'';");
    }

    // ✅ CSV file title configured on the DataTables button (the file name without .csv)
    public String getDownloadFileTitle() {
        return str("var b=jQuery('" + TABLE + "').DataTable().settings()[0].oInit.buttons||[]; return b.length?(b[0].title||''):'';");
    }

    public void clickDownload() throws InterruptedException {
        hideApiDebugPanel();
        js().executeScript("document.querySelector('#DataTables_Table_0_wrapper .dt-buttons .dt-button').click();");
        System.out.println("▶ Download Data clicked");
        Thread.sleep(1500);
    }

    public void searchTable(String keyword) throws InterruptedException {
        WebElement box = driver.findElement(By.cssSelector("#DataTables_Table_0_filter input"));
        box.clear();
        if (!keyword.isEmpty()) box.sendKeys(keyword);
        else js().executeScript("jQuery('" + TABLE + "').DataTable().search('').draw();");
        Thread.sleep(1200);
    }

    public void clickNextPage() throws InterruptedException {
        js().executeScript("document.querySelector('#DataTables_Table_0_paginate .paginate_button.next').click();");
        Thread.sleep(800);
    }

    public void clickPreviousPage() throws InterruptedException {
        js().executeScript("document.querySelector('#DataTables_Table_0_paginate .paginate_button.previous').click();");
        Thread.sleep(800);
    }

    public int getCurrentPage() {
        return ((Number) js().executeScript("return jQuery('" + TABLE + "').DataTable().page.info().page;")).intValue() + 1;
    }

    public boolean isNextPageEnabled() {
        return !driver.findElements(By.cssSelector("#DataTables_Table_0_paginate .paginate_button.next:not(.disabled)")).isEmpty();
    }

    public void clickColumnHeader(String header) throws InterruptedException {
        js().executeScript("var A=arguments[0]; [].filter.call(document.querySelectorAll('" + TABLE + " thead th'), function(h){return h.textContent.replace(/\\s+/g,' ').trim()===A && h.offsetWidth>0;})[0].click();", header);
        Thread.sleep(800);
    }

    public String getHeaderSortClass(String header) {
        return str("var A=arguments[0]; var h=[].filter.call(document.querySelectorAll('" + TABLE + " thead th'), function(h){return h.textContent.replace(/\\s+/g,' ').trim()===A && h.offsetWidth>0;})[0];"
                + "return h?h.className:'';", header);
    }

    // ════════════════ Approve / Reject ════════════════
    private void goToRowPage(String requestId) throws InterruptedException {
        js().executeScript("var I=arguments[0], dt=jQuery('" + TABLE + "').DataTable(); dt.search('').draw();"
                + "var idx=dt.rows({search:'applied',order:'applied'}).nodes().toArray().findIndex(function(r){return r.getAttribute('data-id')===I;});"
                + "if(idx>=0){ dt.page(Math.floor(idx/dt.page.len())).draw('page'); }", requestId);
        Thread.sleep(600);
    }

    // ✅ Decoded request-data of a pending row's Approve button (child_id, child_name, request_id, refund_amount)
    public String getRequestData(String requestId) {
        return str("var I=arguments[0]; var r=jQuery('" + TABLE + "').DataTable().rows().nodes().toArray().filter(function(r){return r.getAttribute('data-id')===I;})[0];"
                + "var b=r && (r.querySelector('.btn-approve')||r.querySelector('.btn-reject')); return b?atob(b.getAttribute('request-data')):'';", requestId);
    }

    public void openApprove(String requestId) throws InterruptedException {
        goToRowPage(requestId);
        Object ok = js().executeScript("var I=arguments[0]; var r=[].filter.call(document.querySelectorAll('" + TABLE + " tbody tr'),function(r){return r.getAttribute('data-id')===I;})[0];"
                + "var b=r && r.querySelector('.btn-approve'); if(!b) return false; b.scrollIntoView({block:'center'}); b.click(); return true;", requestId);
        if (!Boolean.TRUE.equals(ok)) throw new IllegalArgumentException("No Approve button for request " + requestId);
        System.out.println("▶ Approve clicked (request " + requestId + ")");
        Thread.sleep(1200);
    }

    public void openReject(String requestId) throws InterruptedException {
        goToRowPage(requestId);
        Object ok = js().executeScript("var I=arguments[0]; var r=[].filter.call(document.querySelectorAll('" + TABLE + " tbody tr'),function(r){return r.getAttribute('data-id')===I;})[0];"
                + "var b=r && r.querySelector('.btn-reject'); if(!b) return false; b.scrollIntoView({block:'center'}); b.click(); return true;", requestId);
        if (!Boolean.TRUE.equals(ok)) throw new IllegalArgumentException("No Reject button for request " + requestId);
        System.out.println("▶ Reject clicked (request " + requestId + ")");
        Thread.sleep(1200);
    }

    public boolean isApproveModalVisible() { return isShown(By.cssSelector(APPROVE + " #refund_amount")); }

    public boolean isRejectModalVisible() { return isShown(By.cssSelector(REJECT + " #reject_comments")); }

    public String getApproveModalText() {
        return str("var m=document.querySelector('" + APPROVE + " .modal-content');return m?m.innerText.replace(/\\s+/g,' ').trim():'';");
    }

    public String getRejectModalText() {
        return str("var m=document.querySelector('" + REJECT + " .modal-content');return m?m.innerText.replace(/\\s+/g,' ').trim():'';");
    }

    public String getApproveField(String id) {
        return str("var e=document.querySelector('" + APPROVE + " #'+arguments[0]);return e?e.value:'';", id);
    }

    public String getRejectField(String id) {
        return str("var e=document.querySelector('" + REJECT + " #'+arguments[0]);return e?e.value:'';", id);
    }

    public void setApproveAmount(String amount) {
        js().executeScript("jQuery('" + APPROVE + " #refund_amount').val(arguments[0]);", amount);
    }

    public void enterApproveComments(String text) {
        js().executeScript("jQuery('" + APPROVE + " #comments').val(arguments[0]);", text);
    }

    public void enterRejectComments(String text) {
        js().executeScript("jQuery('" + REJECT + " #reject_comments').val(arguments[0]);", text);
    }

    // ✅ Types into the approve amount the way a user does (the field drops non-digits on keypress)
    public void typeApproveAmount(String text) {
        WebElement e = driver.findElement(By.cssSelector(APPROVE + " #refund_amount"));
        e.clear();
        e.sendKeys(text);
    }

    public void clickApproveSubmit() throws InterruptedException {
        js().executeScript("[].filter.call(document.querySelectorAll('" + APPROVE + " button'),function(b){return b.textContent.trim()==='Submit';})[0].click();");
        System.out.println("▶ Approve Submit clicked");
        Thread.sleep(900);
    }

    public void clickRejectSubmit() throws InterruptedException {
        js().executeScript("[].filter.call(document.querySelectorAll('" + REJECT + " button'),function(b){return b.textContent.trim()==='Reject';})[0].click();");
        System.out.println("▶ Reject Submit clicked");
        Thread.sleep(900);
    }

    // ✅ Visible validation text in the modal (.alert-refund_amount / .alert-comments / .alert-reject_comments)
    public String getModalError(String modalCss) {
        return str("var o=[]; document.querySelectorAll(arguments[0]+' .clx-ferr').forEach(function(e){ if(e.offsetWidth>0 && e.textContent.trim()) o.push(e.textContent.trim());}); return o.join(' | ');", modalCss);
    }

    public String getApproveError() { return getModalError(APPROVE); }

    public String getRejectError() { return getModalError(REJECT); }

    // ✅ Message in the modal's .error-msg (shown just before the reload)
    public String waitForModalMessage(String modalCss) throws InterruptedException {
        for (int i = 0; i < 30; i++) {
            String m = str("var o=[]; document.querySelectorAll(arguments[0]+' .error-msg .alert, '+arguments[0]+' .flash-msg .alert').forEach(function(e){"
                    + "var t=e.textContent.replace(/\\s+/g,' ').replace(/^×\\s*(Close)?\\s*/,'').trim(); if(t) o.push(t);}); return o.join(' | ');", modalCss);
            if (!m.isEmpty()) return m;
            Thread.sleep(300);
        }
        return "";
    }

    public String approveSelector() { return APPROVE; }

    public String rejectSelector() { return REJECT; }

    public void closeModals() throws InterruptedException {
        js().executeScript("jQuery('" + APPROVE + "," + REJECT + "').modal('hide');");
        Thread.sleep(700);
    }
}
