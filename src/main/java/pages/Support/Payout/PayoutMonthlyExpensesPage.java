package pages.Support.Payout;

import org.openqa.selenium.Alert;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.support.ui.ExpectedConditions;
import pages.Support.FinancialReports.FinancialReportPage;

import java.util.*;

// ═══════════════════════════════════════════════════════════════
// PAYOUT MONTHLY EXPENSES (Support → Payout → Franchise Monthly Expenses, /payout_centers_monthly_expenses)
// Confirmed live 2026-12-24: Center #center_selection, Month [name=month_filter] (yyyy-MM, default last month), Go. Heading
// "Payout Monthly Expenses (<center>)" + "<Month>-<Year> : Status - Not Updated | Draft | Published". Form #expenses_form, one
// row per budget head: [name="expense_type[]"] (Discount, Expense), [name="budget_head_expenses[]"]. Buttons #btnDraft,
// #btnPublish; a published month has only #btnUpdate. Save asks a native confirm. The message is a .flash-msg
// inside .form-update-message, which also holds the whole form (never clear it). No reload.
// ═══════════════════════════════════════════════════════════════
public class PayoutMonthlyExpensesPage extends FinancialReportPage {

    public static final String CENTER = "center_selection", MONTH = "month_filter";
    public static final String DRAFT = "btnDraft", PUBLISH = "btnPublish", UPDATE = "btnUpdate";

    /** One budget head row */
    public static class Row {
        public String head, gst, type, amount;
        @Override public String toString() { return head + "=" + (type.isEmpty() ? "-" : type) + ":" + (amount.isEmpty() ? "-" : amount); }
    }

    public PayoutMonthlyExpensesPage(WebDriver driver) {
        super(driver, "#expenses_form table", "payout_centers_monthly_expenses");
    }

    // The table is a plain table, not a DataTable
    @Override public boolean isPageLoaded() {
        try {
            wait.until(d -> num("var c=document.getElementById('center_selection'); return c&&window.jQuery?c.options.length:0;") > 1);
            hideApiDebugPanel();
            return true;
        } catch (Exception e) { return false; }
    }

    // ✅ Selects center + month (yyyy-MM), Go, waits for the expense table of that center and month
    public void openSheet(String centerId, String month) {
        js().executeScript("var c=document.getElementById('center_selection'), m=document.querySelector('[name=month_filter]'); c.value=arguments[0]; m.value=arguments[1]; window.qaOld=true;"
                + " [].filter.call(document.querySelectorAll('button'),function(b){return b.textContent.trim()==='Go';})[0].click();", centerId, month);
        wait.until(d -> num("return window.qaOld===true?0:document.querySelectorAll('[name=\"budget_head_expenses[]\"]').length;") > 0);
        isPageLoaded();
        String shown = str("return document.getElementById('expenses_center_id').value+' '+document.querySelector('[name=expense_date]').value;");
        if (!shown.equals(centerId + " " + month + "-01")) throw new IllegalStateException("Expense sheet is " + shown + ", expected " + centerId + " " + month);
        wait.until(d -> Boolean.TRUE.equals(js().executeScript("return !!jQuery('#expenses_form').data('validator');")));
    }

    public String getSheetHeading() { return str("return document.querySelector('.content-wrapper h2').textContent.replace(/\\s+/g,' ').trim();"); }

    // ✅ "Not Updated" / "Draft" / "Published" ("" = no sheet open)
    public String getStatus() {
        return str("var m=document.querySelector('.content-wrapper').innerText.match(/([A-Za-z]+-\\d{4}) : Status - ([A-Za-z ]+)/); return m?m[2].trim():'';");
    }

    public String getStatusMonth() {
        return str("var m=document.querySelector('.content-wrapper').innerText.match(/([A-Za-z]+-\\d{4}) : Status - /); return m?m[1]:'';");
    }

    public boolean hasSheet() { return num("return document.querySelectorAll('[name=\"budget_head_expenses[]\"]').length;") > 0; }

    public List<String> getButtons() {
        return strings(js().executeScript("return ['btnDraft','btnPublish','btnUpdate'].filter(function(i){var b=document.getElementById(i);return b&&b.offsetWidth>0;});"));
    }

    @SuppressWarnings("unchecked")
    public List<Row> getExpenses() {
        List<Row> out = new ArrayList<>();
        Object o = js().executeScript("return [].map.call(document.querySelectorAll('[name=\"budget_head_expenses[]\"]'),function(a){var r=a.closest('tr'),c=r.cells[0],g=c.querySelector('lable');"
                + " return [c.firstChild.textContent.trim(), g?g.textContent.trim():'', r.querySelector('[name=\"expense_type[]\"]').value, a.value];});");
        for (Object x : (List<Object>) o) {
            List<Object> v = (List<Object>) x;
            Row r = new Row();
            r.head = "" + v.get(0); r.gst = "" + v.get(1); r.type = "" + v.get(2); r.amount = "" + v.get(3);
            out.add(r);
        }
        return out;
    }

    public Row getExpense(String head) { return getExpenses().stream().filter(r -> r.head.equals(head)).findFirst().orElseThrow(); }

    public List<String> getTypeOptions() {
        return strings(js().executeScript("return [].map.call(document.querySelector('[name=\"expense_type[]\"]').options,function(o){return o.text;});"));
    }

    public void clearAll() {
        js().executeScript("document.querySelectorAll('[name=\"expense_type[]\"],[name=\"budget_head_expenses[]\"]').forEach(function(e){e.value='';});");
    }

    public void fill(String head, String type, String amount) {
        js().executeScript("var H=arguments[0]; var r=[].filter.call(document.querySelectorAll('#expenses_form tbody tr'),function(x){return x.cells[0].firstChild.textContent.trim()===H;})[0]; if(!r) throw new Error('No head '+H);"
                + " r.querySelector('[name=\"expense_type[]\"]').value=arguments[1]; r.querySelector('[name=\"budget_head_expenses[]\"]').value=arguments[2];", head, type, amount);
        System.out.println("▶ " + head + " | " + type + " | " + amount);
    }

    // ✅ Clicks a save button but answers Cancel on the confirm and blocks the request: nothing can be saved. Returns the row
    //    messages as "<head>: <message>", plus "CONFIRM" when the page accepted the values and asked to save.
    public List<String> checkWithoutSaving(String button) throws InterruptedException {
        List<String> out = strings(js().executeScript("var old=window.confirm, ajax=jQuery.ajax, asked=false; window.confirm=function(){asked=true;return false;}; jQuery.ajax=function(){return {};};"
                + " try{ document.getElementById(arguments[0]).click(); } finally { window.confirm=old; jQuery.ajax=ajax; }"
                + " var m=[].map.call(document.querySelectorAll('.class-warning-expenses-type,.class-warning-expenses-amt,#expenses_form label.text-danger'),function(l){return l.offsetWidth>0&&l.textContent.trim()?l.closest('tr').cells[0].firstChild.textContent.trim()+': '+l.textContent.trim():'';}).filter(String);"
                + " if(asked) m.push('CONFIRM'); return m;", button));
        Thread.sleep(300);
        return out;
    }

    // ✅ Real click on a save button; returns the confirm text and answers it. With OK the message is read by getMessage().
    public String clickAndAnswer(String button, boolean ok) {
        js().executeScript("document.querySelectorAll('.flash-msg').forEach(function(x){x.remove();}); var b=document.getElementById(arguments[0]); setTimeout(function(){b.click();},50);", button);
        Alert a = wait.until(ExpectedConditions.alertIsPresent());
        String t = a.getText();
        if (ok) a.accept(); else a.dismiss();
        System.out.println("▶ " + button + " | " + t + " → " + (ok ? "OK" : "Cancel"));
        return t;
    }

    public String getMessage() throws InterruptedException {
        for (int i = 0; i < 60; i++) {
            Thread.sleep(250);
            String m = str("var a=[].filter.call(document.querySelectorAll('.content-wrapper .flash-msg'),function(x){return x.offsetWidth>0&&x.textContent.trim();})[0];"
                    + " return a?a.textContent.replace(/[×\\u00a0]/g,' ').replace(/\\s+/g,' ').trim():'';");
            if (!m.isEmpty()) return m;
        }
        return "";
    }
}
