package pages.Support.Payout;

import org.openqa.selenium.WebDriver;
import pages.Support.FinancialReports.FinancialReportPage;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

// ═══════════════════════════════════════════════════════════════
// PAYOUT BUDGET HEADS (Support → Payout → Franchise Monthly Expenses Budget Heads, /payout_budget_heads)
// Confirmed live 2026-12-23: grid .dt-payout-budget-list (client side, 10 per page, Budget Head asc). Popup
// pop_payout_budget_heads?pop=yes[&budget_head_id=], form #payout_budget_head_frm: Title #budget_head_title, Company
// [name=company_name], GST % #gst_percentage, Status [name=budget_head_status], Remark #remark_note; Submit
// #submit_budget_form (no confirm). Errors label.text-danger[for=<name>]; server errors in .update-message. There is no
// delete on the screen.
// ═══════════════════════════════════════════════════════════════
public class PayoutBudgetHeadsPage extends FinancialReportPage {

    public static final String TITLE = "budget_head_title", COMPANY = "company_name", GST = "gst_percentage",
            STATUS = "budget_head_status", REMARK = "remark_note";
    private static final String FORM = "#payout_budget_head_frm";

    public PayoutBudgetHeadsPage(WebDriver driver) {
        super(driver, ".dt-payout-budget-list", "payout_budget_heads");
    }

    public boolean isAddButtonVisible() {
        return "Add New Head".equals(str("var a=document.querySelector(\"a[href='pop_payout_budget_heads?pop=yes']\"); return a&&a.offsetWidth>0?a.textContent.trim():'';"));
    }

    public boolean isColumnSortable(String header) {
        return Boolean.TRUE.equals(js().executeScript("var dt=" + dt() + "; return dt.settings()[0].aoColumns[arguments[0]].bSortable;", columnIndex(header)));
    }

    // ✅ Opens the Add popup and waits until its form is shown
    public void openAdd() throws InterruptedException {
        openPopup("a[href='pop_payout_budget_heads?pop=yes']");
        waitForForm();
    }

    // ✅ Opens the Edit popup of the head with exactly this title; stops when the popup shows another record
    public void openEdit(String title) throws InterruptedException {
        search(title);
        String href = str("var T=arguments[0]; var r=" + dt() + ".rows({search:'applied'}).nodes().toArray().filter(function(x){return x.cells[0].textContent.trim()===T;})[0];"
                + " var a=r&&r.querySelector(\"a[title='Edit Budget Head']\"); return a?a.getAttribute('href'):'';", title);
        if (href.isEmpty()) throw new IllegalStateException("No Edit icon for budget head " + title);
        openPopup("a[href='" + href + "']");
        waitForForm();
        if (!title.equals(getValue(TITLE))) throw new IllegalStateException("Edit popup shows " + getValue(TITLE) + " instead of " + title);
    }

    private void waitForForm() throws InterruptedException {
        wait.until(d -> num("var b=document.querySelector(arguments[0]+' #submit_budget_form'); return b?b.offsetWidth:0;", FORM) > 0
                && Boolean.TRUE.equals(js().executeScript("return !!(jQuery.fn.validate && (jQuery._data(document.getElementById('submit_budget_form'),'events')||{}).click);")));
    }

    public String getPopupTitle() {
        return str("var h=document.querySelector('.clx-pop-head h3'); return h?h.textContent.replace(/\\u00a0/g,' ').trim():'';");
    }

    public String getValue(String name) {
        return str("var e=document.querySelector(arguments[0]+' [name=\"'+arguments[1]+'\"]'); return e?e.value:'';", FORM, name);
    }

    public List<String> getFormOptions(String name) {
        return strings(js().executeScript("var e=document.querySelector(arguments[0]+' [name=\"'+arguments[1]+'\"]'); return [].map.call(e.options,function(o){return o.text.trim();});", FORM, name));
    }

    public List<String> getButtons() {
        return strings(js().executeScript("return [].map.call(document.querySelectorAll(arguments[0]+' button'),function(b){return b.textContent.trim();});", FORM));
    }

    // ✅ Fills a field: text → value, select → option with this text
    public void fill(String name, String value) {
        js().executeScript("var e=document.querySelector(arguments[0]+' [name=\"'+arguments[1]+'\"]'), V=arguments[2];"
                + " if(e.tagName==='SELECT'){ var o=[].filter.call(e.options,function(x){return x.text.trim()===V;})[0]; if(!o) throw new Error('No option '+V); e.value=o.value; } else e.value=V;"
                + " jQuery(e).trigger('change').trigger('keyup');", FORM, name, value);
        System.out.println("▶ " + name + " = " + value);
    }

    // ✅ Submit with fields the page itself refuses; returns the visible messages by field name
    public Map<String, String> submitExpectingErrors() throws InterruptedException {
        js().executeScript("document.getElementById('submit_budget_form').click();");
        Thread.sleep(800);
        Map<String, String> out = new LinkedHashMap<>();
        for (String s : strings(js().executeScript("return [].filter.call(document.querySelectorAll(arguments[0]+' label.text-danger'),function(l){return l.offsetWidth>0&&l.textContent.trim();})"
                + ".map(function(l){return l.getAttribute('for')+'='+l.textContent.trim();});", FORM))) {
            String[] p = s.split("=", 2);
            // The label's "for" is the element id, or its name when it has no id
            out.put(p[0], p[1]);
        }
        return out;
    }

    // ✅ Submit that saves; returns the message ("" = none in 20 s). On success the page reloads with the message.
    public String submitAndGetMessage() throws InterruptedException {
        js().executeScript("window.qaOldPage=true; document.getElementById('submit_budget_form').click();");
        String reloadedMessage = "";
        for (int i = 0; i < 40; i++) {
            Thread.sleep(500);
            try {
                String m = str("var a=[].filter.call(document.querySelectorAll('.update-message, .flash-msg, .alert'),function(x){return x.offsetWidth>0&&x.textContent.trim();})"
                        + ".map(function(x){return x.textContent.replace(/[×\\u00a0]/g,' ').replace(/\\s+/g,' ').trim();}).filter(function(t){return /updated|success|error|invalid|exist|already|required|valid/i.test(t);})[0]; return a||'';");
                boolean reloaded = !Boolean.TRUE.equals(js().executeScript("return window.qaOldPage===true;"));
                if (!m.isEmpty()) { reloadedMessage = m; }
                if (!m.isEmpty() || (reloaded && i > 12)) break;
            } catch (org.openqa.selenium.WebDriverException reloading) {
                // page is reloading
            }
        }
        isPageLoaded();
        System.out.println("▶ Submit message: " + reloadedMessage);
        return reloadedMessage;
    }

    public void cancel() throws InterruptedException {
        js().executeScript("document.querySelector(arguments[0]+' .close-popdown').click();", FORM);
        Thread.sleep(1200);
    }

    public boolean isPopupOpen() {
        return num("var f=document.querySelector(arguments[0]); return f?f.offsetWidth:0;", FORM) > 0;
    }

    // ✅ Grid row of a head (exact title), or null
    public Map<String, String> getHead(String title) throws InterruptedException {
        search("");
        return getRows(0).stream().filter(r -> title.equals(r.get("Budget Head"))).findFirst().orElse(null);
    }

    // ✅ Read-only: budget heads listed on Franchise Monthly Expenses for a center / month (leaves this screen)
    public String openMonthlyExpensesTable(String expensesUrl, String centerId, String month) {
        driver.get(expensesUrl);
        js().executeScript("var c=document.getElementById('center_selection'), m=document.querySelector('[name=month_filter]'); c.value=arguments[0]; m.value=arguments[1];"
                + " window.qaOldPage=true; [].filter.call(document.querySelectorAll('button'),function(b){return b.textContent.trim()==='Go';})[0].click();", centerId, month);
        wait.until(d -> num("return window.qaOldPage===true?0:document.querySelectorAll('[name=\"budget_head_expenses[]\"]').length;") > 0);
        return str("return document.querySelector('[name=\"budget_head_expenses[]\"]').closest('table').textContent.replace(/\\s+/g,' ');");
    }
}
