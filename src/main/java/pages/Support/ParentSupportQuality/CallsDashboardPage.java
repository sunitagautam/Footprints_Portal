package pages.Support.ParentSupportQuality;

import org.openqa.selenium.By;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.interactions.Actions;
import pages.Support.FinancialReports.FinancialReportPage;

import java.io.File;
import java.util.ArrayList;
import java.util.List;

// ═══════════════════════════════════════════════════════════════
// SUPPORT QUALITY DASHBOARD - CALLS (Support → Parent Support Quality, /support_calls_quality_dashboard)
// Confirmed live 2026-12-28: #month_filter (yyyy-MM-01, Nov 2024 to the current month) + Generate Report (page reloads); 9 tables
// (datatable_…) with Download Data; 6 charts drawn on canvas by ECharts 2 (read through require('echarts')).
// Defects → popup defect_ticket_details; Defect Pareto icon → page support_calls_agent_defect_pareto?agent=&month=May 2025.
// ═══════════════════════════════════════════════════════════════
public class CallsDashboardPage extends FinancialReportPage {

    public static final String AGENTS = "datatable_agent_quality_score_list", PARETO = "datatable_defect_pareto", NON_FATAL = "datatable_non_fatal_accuracy",
            FATAL = "datatable_fatal_accuracy", AUDITORS = "datatable_auditors_data", RATIO = "datatable_error_raised_ratio_auditor_wise",
            METRICS = "datatable_quality_metrics", IN_OUT = "datatable_inbound_outbound", WEEKS = "datatable_weekwise_quality_scores";

    public CallsDashboardPage(WebDriver driver) { this(driver, "support_calls_quality_dashboard"); }

    protected CallsDashboardPage(WebDriver driver, String url) { super(driver, "#" + AGENTS, url); }

    private void waitForPage() {
        wait.until(d -> { try { return Boolean.TRUE.equals(js().executeScript("return document.readyState==='complete' && !!(window.__cfRLUnblockHandlers && window.jQuery && jQuery.fn.DataTable && document.getElementById('month_filter') && jQuery('.dt-button').length);")); } catch (Exception e) { return false; } });
        hideApiDebugPanel();
    }

    @Override public boolean isPageLoaded() { try { waitForPage(); return true; } catch (org.openqa.selenium.TimeoutException e) { return false; } }

    @Override public String getHeading() { return str("var h=document.querySelector('.content-wrapper h2,.content-wrapper h3,.content-wrapper h4,.content-wrapper h5'); return h?h.textContent.replace(/\\s+/g,' ').trim():'';"); }

    // ✅ Selects a month (yyyy-MM-01, "" = Select Month) and generates the report; returns the message on the page ("" = none)
    public String generate(String month) {
        waitForPage();
        if (!Boolean.TRUE.equals(js().executeScript("var e=document.getElementById('month_filter'); e.value=arguments[0]; return e.selectedIndex>=0;", month))) throw new IllegalArgumentException("Month " + month + " is not in the list");
        js().executeScript("document.getElementById('month_filter').value=arguments[0]; window.qaOld=true; document.getElementById('btn_submit').click();", month);
        try { new org.openqa.selenium.support.ui.WebDriverWait(driver, java.time.Duration.ofSeconds(20)).until(d -> { try { return Boolean.TRUE.equals(js().executeScript("return window.qaOld!==true;")); } catch (Exception e) { return false; } }); }
        catch (org.openqa.selenium.TimeoutException e) { System.out.println("   the page was not reloaded"); }
        waitForPage();
        System.out.println("▶ Generate Report: " + (month.isEmpty() ? "Select Month" : month));
        return str("return [].map.call(document.querySelectorAll('.flash-msg,.alert,label.error,label.text-danger'),function(x){return x.offsetWidth?x.innerText.trim():'';}).filter(Boolean)[0]||'';");
    }

    // ════════════════ Tables ════════════════
    private static final String CELLS = "function(r){return [].map.call(r.cells,function(c){return c.textContent.replace(/\\s+/g,' ').trim();}).join('\\u0001');}";

    private List<List<String>> rows(String script, String id) {
        List<List<String>> out = new ArrayList<>();
        for (String r : strings(js().executeScript(script, id))) out.add(java.util.Arrays.asList(r.split("\u0001", -1)));
        return out;
    }

    // ✅ All data rows (also of other pages of the table); empty list = no data or no table
    public List<List<String>> getTable(String id) { return rows("var t=document.getElementById(arguments[0]); return t?jQuery(t).DataTable().rows({order:'applied'}).nodes().toArray().map(" + CELLS + "):[];", id); }
    public List<String> getTableHeaders(String id) { return rows("var t=document.getElementById(arguments[0]); return [" + "(" + CELLS + ")(t.tHead.rows[t.tHead.rows.length-1])];", id).get(0); }
    // ✅ The Total row (above or below the data); empty = none
    public List<String> getTotals(String id) {
        List<List<String>> r = rows("var t=document.getElementById(arguments[0]); return [].filter.call(t.querySelectorAll('tfoot tr, thead tr'),function(x){return /^Total( Defects)?$/.test(x.cells[0].textContent.trim());}).map(" + CELLS + ");", id);
        return r.isEmpty() ? new ArrayList<>() : r.get(0);
    }
    public boolean hasTable(String id) { return num("return document.getElementById(arguments[0])?1:0;", id) == 1; }

    // ✅ Clicks Download Data of a table with the mouse (Chrome blocks repeated downloads started by a script)
    public File downloadTable(String id, String prefix) throws InterruptedException {
        WebElement b = driver.findElement(By.cssSelector(".dt-button[aria-controls='" + id + "']"));
        js().executeScript("arguments[0].scrollIntoView({block:'center'});", b);
        File dir = new File(System.getProperty("user.home"), "Downloads");
        java.util.Set<String> before = new java.util.HashSet<>(java.util.Arrays.asList(dir.list()));
        b.click();
        for (int i = 0; i < 40; i++) { // only a file that was not there before the click
            Thread.sleep(500);
            File[] f = dir.listFiles((d, n) -> n.startsWith(prefix) && n.endsWith(".csv") && !before.contains(n));
            if (f != null && f.length > 0 && f[0].length() > 0) return f[0];
        }
        return null;
    }

    // ════════════════ Charts ════════════════
    // ✅ Values of one series of a chart, e.g. ("id_agent_report", 0)
    @SuppressWarnings("unchecked")
    public List<Double> getChartValues(String chartId, int series) {
        waitForChart(chartId);
        List<Object> v = (List<Object>) js().executeScript("var e=document.getElementById(arguments[0]), o=require('echarts').getInstanceById(e.getAttribute('_echarts_instance_')).getOption(), s=(o.series||[])[arguments[1]]; return s?s.data.map(function(d){return +(d&&d.value!==undefined?d.value:d);}):[];", chartId, series);
        List<Double> out = new ArrayList<>();
        for (Object o : v) out.add(((Number) o).doubleValue());
        return out;
    }
    public List<String> getChartLabels(String chartId) {
        waitForChart(chartId);
        return strings(js().executeScript("var o=require('echarts').getInstanceById(document.getElementById(arguments[0]).getAttribute('_echarts_instance_')).getOption(); return o.xAxis&&o.xAxis[0]&&o.xAxis[0].data||[];", chartId));
    }
    public List<String> getChartLegends() {
        waitForChart("id_weekwise_quality_score");
        return strings(js().executeScript("var out=[]; [].forEach.call(document.querySelectorAll('[_echarts_instance_]'),function(e){(require('echarts').getInstanceById(e.getAttribute('_echarts_instance_')).getOption().series||[]).forEach(function(s){if(out.indexOf(s.name)<0) out.push(s.name);});}); return out;"));
    }
    // ✅ Text a chart without data shows
    public String getNoDataText() { waitForChart("id_agent_report"); return str("var E=require('echarts'), c=require('echarts/config'), o=E.getInstanceById(document.getElementById('id_agent_report').getAttribute('_echarts_instance_')).getOption(); var n=(o&&o.noDataLoadingOption)||c.noDataLoadingOption||{}; return n.text||(c.loadingText&&c.noDataText)||'暂无数据 (library default)';"); }

    private void waitForChart(String id) { wait.until(d -> { try { return Boolean.TRUE.equals(js().executeScript("var e=document.getElementById(arguments[0]); return !!(e && e.getAttribute('_echarts_instance_') && window.require && require('echarts').getInstanceById(e.getAttribute('_echarts_instance_')).getOption());", id)); } catch (Exception e) { return false; } }); }

    // ✅ Clicks a point of a chart; x from its right edge, y from its top edge (the icons are drawn on the canvas)
    public void clickChart(String id, int fromRight, int fromTop) throws InterruptedException {
        waitForChart(id);
        WebElement e = driver.findElement(By.id(id));
        js().executeScript("arguments[0].scrollIntoView({block:'center'});", e);
        Thread.sleep(1500);
        new Actions(driver).moveToElement(e, e.getSize().width / 2 - fromRight, fromTop - e.getSize().height / 2).pause(java.time.Duration.ofMillis(300)).click().perform();
        Thread.sleep(1500);
    }
    public void clickChartPreview() { wait.until(org.openqa.selenium.support.ui.ExpectedConditions.elementToBeClickable(By.cssSelector("#__echarts_download_wrap__ img"))).click(); }
    public String getDataView(String id) { return str("var e=document.querySelector('#'+arguments[0]+' .echarts-dataview'); if(!e||e.offsetHeight<50) return ''; var t=e.querySelector('textarea'); return (t?t.value:e.innerText).trim();", id); }
    public void closeDataView(String id) throws InterruptedException {
        for (WebElement b : driver.findElements(By.cssSelector("#" + id + " .echarts-dataview button"))) { System.out.println("   Data View button: " + b.getText()); if (b.getText().matches("(?i).*(close|关闭).*")) { b.click(); break; } }
        Thread.sleep(1200);
    }

    // ════════════════ Drill-down ════════════════
    public String openDefects(String code) throws InterruptedException { return openPopup("#" + PARETO + " a[href*='defect_ticket_details'][href*='q_code=" + code + "&']"); }
    // ✅ Number of records of the Defect details popup, from "Showing 1 to 7 of 7 entries"
    public int getDefectRowCount() { java.util.regex.Matcher m = java.util.regex.Pattern.compile("of ([\\d,]+) entries").matcher(getPopupText()); return m.find() ? Integer.parseInt(m.group(1).replace(",", "")) : -1; }
    public int getDownloadButtonCount() { return num("return document.querySelectorAll('.dt-button[aria-controls]').length;"); }
    // ✅ Link of a drill-down: ("agent_defect_pareto", "agent=Ayesha_Khan&") or ("defect_ticket_details", "q_code=C14&"); "" = none
    public String getLink(String page, String param) { return str("var P=arguments[0], Q=arguments[1], a=[].filter.call(document.querySelectorAll('a'),function(x){return x.href.indexOf(P)>=0 && x.href.indexOf(Q)>=0;})[0]; return a?a.href:'';", page, param); }

    // ✅ Opens the Defect Pareto page of an agent and waits for its tables
    public void openAgentPage(String link) { driver.get(link); wait.until(d -> Boolean.TRUE.equals(js().executeScript("return document.readyState==='complete' && !!window.jQuery;"))); hideApiDebugPanel(); }
}
