package pages.Support.Payout;

import org.openqa.selenium.WebDriver;
import pages.Support.FinancialReports.FinancialReportPage;

import java.io.File;
import java.time.Duration;
import java.util.List;
import java.util.Map;

// ═══════════════════════════════════════════════════════════════
// LINE ITEMS REPORT (GST) (Support → Payout, /gst_line_items_report). Read-only.
// Confirmed live 2026-12-24: center #select_center_id, month [name=month] (yyyy-MM-01, Mar 2022 → current month, default last
// month), Go #submit_info_btn. Grid .datatable-responsive-control-list: 58 columns in groups; header names repeat, so rows are read
// by position (constants below). The two download buttons appear only after a center is loaded.
// ═══════════════════════════════════════════════════════════════
public class LineItemsReportGstPage extends FinancialReportPage {

    public static final String CENTER = "select_center_id", MONTH = "month";
    // Column positions
    public static final int CENTER_NAME = 0, GST_NO = 2, CHILD_ID = 3, TYPE = 11, INVOICE_NO = 13, CREDIT_NO = 14, PAID_ON = 15, EVENT = 16,
            MONTHLY = 18, YEARLY = 29, OTHERS = 40, TRANSPORT = 51, TOTAL_TAXABLE = 52, TOTAL_IGST = 53, TOTAL_CGST = 54, TOTAL_SGST = 55,
            TOTAL_EXEMPT = 56, TOTAL_FEES = 57;

    public LineItemsReportGstPage(WebDriver driver) {
        super(driver, ".datatable-responsive-control-list", "gst_line_items_report");
    }

    @Override public String getHeading() { return str("var h=document.querySelector('h4.clx-task-title'); return h?h.textContent.trim():'';"); }

    // ✅ Center id ("" = none) + month (yyyy-MM-01) → Go
    public void filter(String centerId, String month) {
        js().executeScript("window.qaOld=true; document.getElementById('select_center_id').value=arguments[0]; document.querySelector('[name=month]').value=arguments[1];"
                + " document.getElementById('submit_info_btn').click();", centerId, month);
        wait.until(d -> Boolean.TRUE.equals(js().executeScript("return window.qaOld!==true && document.readyState==='complete';")));
        if (!isPageLoaded()) throw new IllegalStateException("The report did not load");
    }

    public String getCenterId(String centerName) {
        return str("var n=arguments[0]; var o=[].filter.call(document.getElementById('select_center_id').options,function(x){return x.text.trim()===n;})[0]; return o?o.value:'';", centerName);
    }

    // ✅ All rows, by column position
    @SuppressWarnings("unchecked")
    public List<List<String>> getAllRows() {
        return (List<List<String>>) js().executeScript("return " + dt() + ".rows().data().toArray().map(function(r){return [].map.call(r,function(c){return String(c==null?'':c).replace(/<[^>]*>/g,'').trim();});});");
    }

    public String getGroupNames() {
        return str("return document.querySelector('.datatable-responsive-control-list thead tr').textContent.replace(/\\s+/g,' ').trim();");
    }

    // ✅ Clicks "Download Selected Center Report" / "Download All Center Reports"
    public File download(String button, String fileStartsWith, int maxSeconds) throws InterruptedException {
        long since = System.currentTimeMillis();
        js().executeScript("var n=arguments[0]; [].filter.call(document.querySelectorAll('.content-wrapper a'),function(a){return a.textContent.trim()===n;})[0].click();", button);
        for (int i = 0; i < maxSeconds; i += 30) {
            File f = waitForDownload(fileStartsWith, since);
            if (f != null) return f;
        }
        return null;
    }

    public File downloadGridCsv() throws InterruptedException { return downloadExport("Downlaod REport"); }

    // ✅ Invoices screen: invoice number → amount, for the center's invoices of the period ("Last 6 Months") that were paid in
    //    the month. The screen returns at most 1000 invoices: use a shorter period for a big center.
    //    Kit (K/), book set (B/) and convenience fee (T/) invoices are left out: the GST report does not list them.
    @SuppressWarnings("unchecked")
    public Map<String, String> getPaidInvoices(String centerId, String yearMonth, String period) {
        driver.manage().timeouts().scriptTimeout(Duration.ofSeconds(60));
        Object o = js().executeAsyncScript("var c=arguments[0],m=arguments[1],p=arguments[2],cb=arguments[3]; (async function(){ try{ var f=new FormData(); f.append('sr_center_id[]',c); f.append('sr_invoice_status[]','paid'); f.append('filter_month',p); f.append('btn_submit','Filter');"
                + " var d=new DOMParser().parseFromString(await (await fetch('/invoices',{method:'POST',body:f})).text(),'text/html'); var out={};"
                + " [].forEach.call(d.querySelectorAll('#dt_invoice_list tbody tr'),function(r){ if(r.cells.length<13)return; var t=function(i){return r.cells[i].textContent.trim();}; if(t(12).indexOf(m)===0&&!/^[KBT]\\//.test(t(2)))out[t(2)]=t(8); });"
                + " cb(out); }catch(e){cb('ERROR '+e);} })();", centerId, yearMonth, period);
        if (!(o instanceof Map)) throw new IllegalStateException(String.valueOf(o));
        return (Map<String, String>) o;
    }

    // ✅ GST of a center in Franchise Financial Configurations
    public String getConfiguredGst(String centerId) {
        return String.valueOf(js().executeAsyncScript("var id=arguments[0],cb=arguments[1]; fetch('/update_fp_share?pop=yes&franchise_id='+id).then(function(r){return r.text();}).then(function(t){"
                + " var e=new DOMParser().parseFromString(t,'text/html').querySelector('#gst_number'); cb(e?(e.getAttribute('value')||''):'no field'); }).catch(function(e){cb('ERROR '+e);});", centerId));
    }
}
