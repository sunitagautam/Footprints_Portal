package pages.Support.Payout;

import org.openqa.selenium.WebDriver;
import pages.Support.FinancialReports.FinancialReportPage;

import java.time.Duration;
import java.util.List;
import java.util.Map;

// ═══════════════════════════════════════════════════════════════
// PAYOUT ADJUSTMENT TRANSFER (Support → Payout, /transfer_payout, heading "Transfer Payout Report"). Read-only.
// Confirmed live 2026-12-24: #month_filter (yyyy-MM, Jan 2021 → current month, default last month) and #admission_type
// (Regular / Corporate) submit by themselves. Grid #datatable_payout_calculation: 11 shown columns + 12 hidden "Old …" / "New …"
// columns that are only in the download.
// ═══════════════════════════════════════════════════════════════
public class PayoutAdjustmentTransferPage extends FinancialReportPage {

    public static final String MONTH = "month_filter", TYPE = "admission_type";

    public PayoutAdjustmentTransferPage(WebDriver driver) {
        super(driver, "#datatable_payout_calculation", "transfer_payout");
    }

    @Override public String getHeading() {
        return str("var h=[].filter.call(document.querySelectorAll('.content-wrapper h2,.content-wrapper h4,.content-wrapper h5'),function(x){return x.offsetWidth>0;})[0]; return h?h.textContent.trim():'';");
    }

    // ✅ Selects a value as a user does: the page submits by itself. Waits for the page's own scripts first (Rocket Loader).
    public void choose(String id, String value) {
        wait.until(d -> Boolean.TRUE.equals(js().executeScript("return !!window.__cfRLUnblockHandlers;")));
        js().executeScript("window.qaOld=true; var s=document.getElementById(arguments[0]); s.value=arguments[1]; s.dispatchEvent(new Event('change',{bubbles:true}));", id, value);
        wait.until(d -> Boolean.TRUE.equals(js().executeScript("return window.qaOld!==true && document.readyState==='complete';")));
        if (!isPageLoaded()) throw new IllegalStateException("The report did not load");
    }

    // ✅ Account Statement of children: legend, subscription (Plan Amount + Next Billing Date), dues, and the ledger rows
    @SuppressWarnings("unchecked")
    public Map<String, Map<String, Object>> getStatements(List<String> ids) {
        driver.manage().timeouts().scriptTimeout(Duration.ofSeconds(90));
        Object o = js().executeAsyncScript("var ids=arguments[0],cb=arguments[1],out={},i=0; var t=function(e){return e?e.textContent.replace(/\\s+/g,' ').trim():'';};"
                + " var one=async function(){ while(i<ids.length){ var c=ids[i++]; var d=new DOMParser().parseFromString(await (await fetch('/account_statement?child_id='+c)).text(),'text/html');"
                + " d.querySelectorAll('script,style').forEach(function(s){s.remove();}); var b=t(d.body), k=b.indexOf('Monthly Subscription'), L=d.querySelector('table#lead_data');"
                + " out[c]={legend:t(d.querySelector('legend')),subscription:k<0?'':b.substr(k,400),dues:[].map.call(d.querySelectorAll('table.design_tb_sum tr'),t).filter(function(x){return /^Dues/.test(x);}).join(),"
                + " ledger:L?[].map.call(L.rows,function(r){return [].map.call(r.cells,t).join(' | ');}):[]}; } };"
                + " Promise.all([one(),one(),one(),one()]).then(function(){cb(out);}).catch(function(e){cb('ERROR '+e);});", ids);
        if (!(o instanceof Map)) throw new IllegalStateException(String.valueOf(o));
        return (Map<String, Map<String, Object>>) o;
    }

    public String getStatementLink(String childId) {
        return str("var a=document.querySelector('#datatable_payout_calculation a[href*=\"account_statement?child_id='+arguments[0]+'\"]'); return a?a.href+' '+a.target:'';", childId);
    }

    public String openAndGetLegend(String url) {
        driver.get(url);
        return str("return document.querySelector('legend').textContent.replace(/\\s+/g,' ').trim();");
    }
}
