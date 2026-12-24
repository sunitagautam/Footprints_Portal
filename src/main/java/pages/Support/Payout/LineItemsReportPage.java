package pages.Support.Payout;

import org.openqa.selenium.WebDriver;
import pages.Support.FinancialReports.FinancialReportPage;

import java.io.File;
import java.time.Duration;
import java.util.List;
import java.util.Map;

// ═══════════════════════════════════════════════════════════════
// LINE ITEMS REPORT (Support → Payout → Line Items Report, /line_items_report). Read-only.
// Confirmed live 2026-12-24: Booking Head #booking_head, Month [name=month] (yyyy-MM-01, Apr 2015 → current month, default last
// month), Go. Grid .datatable-responsive-control-list, max 500 rows, 10 per page. #download_statement downloads the whole month
// (about 85,000 rows). The page takes about 5 seconds to load.
// ═══════════════════════════════════════════════════════════════
public class LineItemsReportPage extends FinancialReportPage {

    public static final String HEAD = "booking_head", MONTH = "month";

    public LineItemsReportPage(WebDriver driver) {
        super(driver, ".datatable-responsive-control-list", "line_items_report");
    }

    // ✅ Booking head ("" = --Select--) + month (yyyy-MM-01, "" = --Select--) → Go
    public void filter(String head, String month) {
        js().executeScript("window.qaOld=true; document.getElementById('booking_head').value=arguments[0]; document.querySelector('[name=month]').value=arguments[1];"
                + " [].filter.call(document.querySelectorAll('.content-wrapper button, .content-wrapper input[type=submit]'),function(b){return (b.value||b.textContent).trim()==='Go'||b.textContent.trim()==='Go';})[0].click();", head, month);
        wait.until(d -> Boolean.TRUE.equals(js().executeScript("return window.qaOld!==true && document.readyState==='complete';")));
        if (!isPageLoaded()) throw new IllegalStateException("The report did not load");
    }

    @Override public String getHeading() { return str("var h=document.querySelector('h4.clx-task-title'); return h?h.textContent.trim():'';"); }

    public String getFullDownloadLink() { return str("return document.getElementById('download_statement').href;"); }

    // ✅ Clicks "Download report for all records" and waits until the file is complete (up to 90 s)
    public File downloadAllRecords() throws InterruptedException {
        long since = System.currentTimeMillis();
        js().executeScript("document.getElementById('download_statement').click();");
        for (int i = 0; i < 6; i++) {
            File f = waitForDownload("List_Item_Report_", since);
            if (f != null) return f;
        }
        return null;
    }

    public String getMenuLengths() { return str("return [].map.call(document.querySelector('[name$=_length]').options,function(o){return o.value;}).join();"); }

    // ✅ Invoices screen of the child (all months, Paid): "<invoice date>|<payment date>" of one invoice, "" = not found
    public String getInvoiceDates(String childId, String invoiceId) {
        driver.manage().timeouts().scriptTimeout(Duration.ofSeconds(40));
        return String.valueOf(js().executeAsyncScript("var c=arguments[0],n=arguments[1],cb=arguments[2]; (async function(){ try{ var f=new FormData(); f.append('sr_child_id',c); f.append('sr_invoice_status[]','paid'); f.append('filter_month',''); f.append('btn_submit','Filter');"
                + " var d=new DOMParser().parseFromString(await (await fetch('/invoices',{method:'POST',body:f})).text(),'text/html');"
                + " var r=[].filter.call(d.querySelectorAll('#dt_invoice_list tbody tr'),function(x){return x.cells.length>12&&x.cells[1].textContent.trim()===n;})[0];"
                + " cb(r?r.cells[11].textContent.trim()+'|'+r.cells[12].textContent.trim():''); }catch(e){cb('ERROR '+e);} })();", childId, invoiceId));
    }

    // ✅ Opens the Account Statement of a child and returns the ledger entries dated in the month ("November, 2026"):
    //    text, credit, debit
    @SuppressWarnings("unchecked")
    public List<Map<String, String>> openAccountStatement(String childId, String monthText) {
        driver.get("https://test-franchise.footprintseducation.in/account_statement?child_id=" + childId);
        wait.until(d -> num("return document.querySelectorAll('table#lead_data tr').length;") > 1);
        if (!str("return document.querySelector('legend').textContent;").contains("#" + childId)) throw new IllegalStateException("Another child is shown");
        return (List<Map<String, String>>) js().executeScript("var M=arguments[0]; return [].filter.call(document.querySelector('table#lead_data').rows,function(r){return r.cells.length>=4&&new RegExp(' on \\\\d{2} '+M).test(r.cells[1].textContent.replace(/\\s+/g,' '));})"
                + ".map(function(r){var t=function(i){return r.cells[i].textContent.replace(/\\s+/g,' ').trim();};return {text:t(1),credit:t(2),debit:t(3)};});", monthText);
    }
}
