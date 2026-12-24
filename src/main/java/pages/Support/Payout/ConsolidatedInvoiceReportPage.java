package pages.Support.Payout;

import org.openqa.selenium.WebDriver;
import pages.Support.FinancialReports.FinancialReportPage;

import java.time.Duration;
import java.util.Map;

// ═══════════════════════════════════════════════════════════════
// PAYMENT REPORT (Support → Payout → Consolidated Invoice Report, /consolidated_payment_report). Read-only.
// Confirmed live 2026-12-24: Month [name=month_filter] (yyyy-MM, Apr 2015 → current month = default), Center #center_selection
// (All Center), Go. Grid .datatable-payment, 20 per page: Center Name | Franchise Code | Total Invoices Raised | Online Payment |
// Credits Issued | Total Due Invoices.
// ═══════════════════════════════════════════════════════════════
public class ConsolidatedInvoiceReportPage extends FinancialReportPage {

    public static final String MONTH = "month_filter", CENTER = "center_selection";

    public ConsolidatedInvoiceReportPage(WebDriver driver) {
        super(driver, ".datatable-payment", "consolidated_payment_report");
    }

    // ✅ Month (yyyy-MM) + center id ("" = All Center) → Go
    public void filter(String month, String centerId) {
        js().executeScript("window.qaOld=true; document.querySelector('[name=month_filter]').value=arguments[0]; document.getElementById('center_selection').value=arguments[1];"
                + " [].filter.call(document.querySelectorAll('button'),function(b){return b.textContent.trim()==='Go';})[0].click();", month, centerId);
        wait.until(d -> Boolean.TRUE.equals(js().executeScript("return window.qaOld!==true && document.readyState==='complete';")));
        if (!isPageLoaded() || !month.equals(getSelectedValue(MONTH)) || !centerId.equals(getSelectedValue(CENTER)))
            throw new IllegalStateException("Filter not kept: " + getSelectedValue(MONTH) + " / " + getSelectedValue(CENTER));
    }

    // ✅ Reads the same center and month from Invoices, Online Payments Received and Credits Issued in the logged-in browser.
    //    Keys: online (Success), credits, due and raised (invoices of the month by invoice date, not voided).
    @SuppressWarnings("unchecked")
    public Map<String, Object> getAmountsFromOtherScreens(String centerId, java.time.YearMonth m) {
        driver.manage().timeouts().scriptTimeout(Duration.ofSeconds(60));
        java.time.format.DateTimeFormatter us = java.time.format.DateTimeFormatter.ofPattern("MMMM d, yyyy", java.util.Locale.ENGLISH),
                uk = java.time.format.DateTimeFormatter.ofPattern("dd MMMM yyyy", java.util.Locale.ENGLISH);
        Object o = js().executeAsyncScript("var C=arguments[0],F=arguments[1],L=arguments[2],range=arguments[3],f1=arguments[4],l1=arguments[5],cb=arguments[6];"
                + "(async function(){ try{"
                + " var post=async function(u,p){var fd=new FormData();p.forEach(function(x){fd.append(x[0],x[1]);});var d=new DOMParser().parseFromString(await (await fetch(u,{method:'POST',body:fd})).text(),'text/html');"
                + "  var t=[].filter.call(d.querySelectorAll('table'),function(x){return x.querySelectorAll('thead th').length>5;})[0]; if(!t) throw new Error('No table on '+u);"
                + "  var H=[].map.call(t.querySelectorAll('thead th'),function(x){return x.textContent.replace(/\\s+/g,' ').trim();});"
                + "  return [].filter.call(t.querySelectorAll('tbody tr'),function(r){return r.cells.length>=H.length;}).map(function(r){var o={};H.forEach(function(h,i){o[h]=r.cells[i].textContent.replace(/\\s+/g,' ').trim();});return o;});};"
                + " var n=function(x){return parseFloat(String(x).replace(/[^\\d.\\-]/g,''))||0;}, sum=function(a,c){return Math.round(a.reduce(function(s,r){return s+n(r[c]);},0)*100)/100;};"
                + " var inv=await post('/invoices',[['sr_center_id[]',C],['sr_invoice_status[]','payment_due'],['sr_invoice_status[]','payment_overdue'],['sr_invoice_status[]','paid'],['filter_month','Custom Date Range'],['filter_month_range_1',L],['filter_month_range_2',L],['btn_submit','Filter']]);"
                + " var on=await post('/online_payment_received',[['center_id',C],['filter_status[]','Success'],['activity_date',range],['date-range','Search']]);"
                + " var cr=await post('/issue_credits',[['date_from',f1],['date_from_sql_date',F],['date_to',l1],['date_to_sql_date',L],['center_selection',C],['credit_type',''],['status',''],['submit_credit_date','Submit']]);"
                + " on=on.filter(function(r){return r.Status==='Success';}); cr=cr.filter(function(r){return r['Update Status']==='Successful';}); inv=inv.filter(function(r){return !/void/i.test(r.Status);});"
                + " var months={}; inv.forEach(function(r){months[r['Invoice Date'].slice(0,7)]=1;}); on.forEach(function(r){months[r.Date.slice(0,7)]=1;}); cr.forEach(function(r){months[r['Issued Date'].slice(0,7)]=1;});"
                + " cb({online:sum(on,'Amount'),credits:sum(cr,'Amount'),raised:sum(inv,'Amount'),due:Math.round((sum(inv,'Amount')-sum(inv,'Paid Amount'))*100)/100,rows:inv.length+' invoices, '+on.length+' payments, '+cr.length+' credits',months:Object.keys(months).join()});"
                + "}catch(e){cb({error:String(e)});} })();",
                centerId, m.atDay(1).toString(), m.atEndOfMonth().toString(), m.atDay(1).format(us) + " - " + m.atEndOfMonth().format(us), m.atDay(1).format(uk), m.atEndOfMonth().format(uk));
        Map<String, Object> r = (Map<String, Object>) o;
        if (r.containsKey("error")) throw new IllegalStateException("" + r.get("error"));
        return r;
    }
}
