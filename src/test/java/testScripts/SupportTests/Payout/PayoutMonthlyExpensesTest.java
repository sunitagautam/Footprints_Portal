package testScripts.SupportTests.Payout;

import org.testng.Assert;
import org.testng.Reporter;
import org.testng.SkipException;
import org.testng.annotations.Test;
import pages.Support.Payout.PayoutBudgetHeadsPage;
import pages.Support.Payout.PayoutMonthlyExpensesPage;
import pages.Support.Payout.PayoutMonthlyExpensesPage.Row;

import java.math.BigDecimal;
import java.time.YearMonth;
import java.util.*;
import java.util.stream.Collectors;

import static pages.Support.Payout.PayoutMonthlyExpensesPage.*;

// ═══════════════════════════════════════════════════════════════
// PAYOUT MONTHLY EXPENSES (Support → Payout → Franchise Monthly Expenses)
// Test cases: TC_Support_Payout.xlsx, sheet TC_MonthlyExpenses. Runs as Aijaz Ahmed.
// Saves ONLY for Demo Center (id 100), month -DmeMonth (default 2027-03, approved by the user 2026-12-24). Publish cannot be undone:
// once the month is published the draft / publish tests skip; they need a new approved month.
// Not automated: ME_SC003_TC_004 (payout job not known, QueryLogs Q22), ME_SC004_TC_001 (user without the right).
// ═══════════════════════════════════════════════════════════════
public class PayoutMonthlyExpensesTest extends PayoutBaseTest {

    private static final String DEMO = "100", QA_MONTH = System.getProperty("meMonth", "2027-03");
    private static final String VIEW_CENTER = "210", VIEW_CENTER_NAME = "Sector 122, Noida";
    private static final String CONFIRM = "Are you sure want to update data ?";
    private static final String H1 = "Streaming", H2 = "Medical Test Charges";
    PayoutMonthlyExpensesPage page;

    @Override protected String screenKey() { return "Payout Monthly Expenses"; }
    // Which of the three Payout rights opens this screen is not confirmed (QueryLogs Q2)
    @Override protected String right() { return "Manage_Franchise_Payout"; }

    @Override protected void open() throws Exception {
        navigations.goToPayoutMonthlyExpenses();
        page = new PayoutMonthlyExpensesPage(driver);
        Assert.assertTrue(page.isPageLoaded(), "❌ Payout Monthly Expenses did not load");
    }

    private static void log(String s) { Reporter.log(s, true); }

    private static BigDecimal n(String s) { return s.isEmpty() ? BigDecimal.ZERO : new BigDecimal(s); }

    private void reopenQaMonth() throws Exception {
        openScreen();
        page.openSheet(DEMO, QA_MONTH);
    }

    private void requireNotPublished() {
        page.openSheet(DEMO, QA_MONTH);
        if (page.getStatus().equals("Published")) throw new SkipException("Demo Center " + QA_MONTH + " is already published — pass a new approved month with -DmeMonth");
    }

    private String save(String button) throws InterruptedException {
        Assert.assertEquals(page.clickAndAnswer(button, true), CONFIRM, "❌ Confirm text");
        String m = page.getMessage();
        log("   message: " + m);
        return m;
    }

    private static void assertSaved(String m) {
        Assert.assertTrue(m.matches("Payout center mont(h)?ly expenses updated successfully.*"), "❌ Success message: " + m);
    }

    // ════════════════ View ════════════════
    @Test(priority = 1, description = "ME_SC001_TC_001 — Default view")
    public void sc001_tc001_defaultView() {
        log("▶ ME_SC001_TC_001 | menu " + page.getMenuPaths() + " | month " + page.getSelectedText(MONTH));
        Assert.assertEquals(page.getHeading(), "Payout Monthly Expenses", "❌ Heading");
        Assert.assertEquals(page.getSelectedText(CENTER), "--Select Center--", "❌ Default center");
        Assert.assertEquals(page.getSelectedValue(MONTH), YearMonth.now().minusMonths(1).toString(), "❌ Default month = last month");
        Assert.assertTrue(page.getContentText().contains("Please select a center!"), "❌ Message");
        Assert.assertFalse(page.hasSheet(), "❌ An expense table is shown without a center");
    }

    @Test(priority = 2, description = "ME_SC001_TC_002 — Open a center and month; one row per Active head")
    public void sc001_tc002_openSheet() throws Exception {
        navigations.goToPayoutBudgetHeads();
        PayoutBudgetHeadsPage heads = new PayoutBudgetHeadsPage(driver);
        Assert.assertTrue(heads.isPageLoaded(), "❌ Budget Heads did not load");
        Map<String, String> active = new TreeMap<>();
        heads.getRows(0).stream().filter(r -> r.get("Status").equals("Active")).forEach(r -> active.put(r.get("Budget Head"), r.get("GST")));
        open();
        String month = YearMonth.now().minusMonths(1).toString();
        page.openSheet(VIEW_CENTER, month);
        List<Row> rows = page.getExpenses();
        log("▶ ME_SC001_TC_002 | " + page.getSheetHeading() + " | " + page.getStatusMonth() + " " + page.getStatus() + " | " + rows + " | " + page.getButtons());
        Assert.assertTrue(page.getSheetHeading().startsWith("Payout Monthly Expenses (" + VIEW_CENTER_NAME + ")"), "❌ Heading");
        Assert.assertEquals(page.getSelectedValue(CENTER), VIEW_CENTER, "❌ Center not kept");
        Assert.assertEquals(page.getSelectedValue(MONTH), month, "❌ Month not kept");
        Assert.assertEquals(rows.stream().map(r -> r.head).collect(Collectors.toCollection(TreeSet::new)), active.keySet(), "❌ Heads listed vs Active budget heads");
        for (Row r : rows) {
            String g = active.get(r.head);
            Assert.assertEquals(r.gst, n(g).signum() == 0 ? "" : "-- GST@" + g + "%", "❌ GST of " + r.head);
        }
        Assert.assertEquals(page.getTypeOptions(), Arrays.asList("--Select--", "Discount", "Expense"), "❌ Expense types");
    }

    @Test(priority = 3, description = "ME_SC001_TC_003 — Published month")
    public void sc001_tc003_published() {
        page.openSheet("207", "2026-10");
        log("▶ ME_SC001_TC_003 | " + page.getSheetHeading() + " | " + page.getStatusMonth() + " " + page.getStatus() + " | " + page.getExpenses() + " | " + page.getButtons());
        Assert.assertEquals(page.getStatusMonth() + " " + page.getStatus(), "October-2026 Published", "❌ Status line");
        Assert.assertEquals(page.getButtons(), Collections.singletonList(UPDATE), "❌ Buttons");
        Assert.assertTrue(page.getExpenses().stream().anyMatch(r -> !r.type.isEmpty() && n(r.amount).signum() != 0), "❌ No saved expense is shown");
    }

    @Test(priority = 4, description = "ME_SC001_TC_004 — Future month (recorded, rule open: Q14)")
    public void sc001_tc004_futureMonth() {
        String future = YearMonth.now().plusMonths(2).toString();
        page.openSheet(DEMO, future);
        log("▶ ME_SC001_TC_004 | " + future + " | " + page.getStatus() + " | " + page.getButtons());
        Assert.assertTrue(page.hasSheet(), "❌ The future month did not open");
    }

    // ════════════════ Row checks, nothing saved ════════════════
    // Demo Center in a month that is never saved by the tests
    private void openBlankSheet() {
        page.openSheet(DEMO, YearMonth.now().plusMonths(1).toString());
        page.clearAll();
    }

    @Test(priority = 5, description = "ME_SC002_TC_001 — Amount without type")
    public void sc002_tc001_amountWithoutType() throws InterruptedException {
        openBlankSheet();
        page.fill(H1, "", "100");
        List<String> m = page.checkWithoutSaving(DRAFT);
        log("▶ ME_SC002_TC_001 | " + m);
        Assert.assertEquals(m, Collections.singletonList(H1 + ": Please select expenses type"));
    }

    @Test(priority = 6, description = "ME_SC002_TC_002 — Type without amount")
    public void sc002_tc002_typeWithoutAmount() throws InterruptedException {
        openBlankSheet();
        page.fill(H1, "Expense", "");
        List<String> m = page.checkWithoutSaving(DRAFT);
        log("▶ ME_SC002_TC_002 | " + m);
        Assert.assertEquals(m, Collections.singletonList(H1 + ": Please enter amount"));
    }

    @Test(priority = 7, description = "ME_SC002_TC_003 — Negative amount (page check)")
    public void sc002_tc003_negative() throws InterruptedException {
        openBlankSheet();
        page.fill(H1, "", "-100");
        List<String> noType = page.checkWithoutSaving(DRAFT);
        page.fill(H1, "Expense", "-100");
        List<String> withType = page.checkWithoutSaving(DRAFT);
        log("▶ ME_SC002_TC_003 | without type " + noType + " | with type " + withType);
        Assert.assertFalse(noType.contains("CONFIRM") || withType.contains("CONFIRM"), "❌ A negative amount is not blocked (QueryLogs Q15): without type " + noType + ", with type " + withType);
    }

    @Test(priority = 8, description = "ME_SC002_TC_005 — All rows blank (recorded, rule open: Q17)")
    public void sc002_tc005_allBlank() throws InterruptedException {
        openBlankSheet();
        log("▶ ME_SC002_TC_005 | Save Draft " + page.checkWithoutSaving(DRAFT) + " | Publish " + page.checkWithoutSaving(PUBLISH));
    }

    // ════════════════ Saves: Demo Center, QA month ════════════════
    @Test(priority = 9, description = "ME_SC003_TC_001 — Save Draft")
    public void sc003_tc001_draft() throws Exception {
        requireNotPublished();
        List<String> before = page.getExpenses().stream().map(Row::toString).collect(Collectors.toList());
        page.clearAll();
        page.fill(H1, "Expense", "100");
        page.fill(H2, "Discount", "50");
        Assert.assertEquals(page.clickAndAnswer(DRAFT, false), CONFIRM, "❌ Confirm text");
        reopenQaMonth();
        Assert.assertEquals(page.getExpenses().stream().map(Row::toString).collect(Collectors.toList()), before, "❌ Cancel saved the values");
        page.clearAll();
        page.fill(H1, "Expense", "100");
        page.fill(H2, "Discount", "50");
        assertSaved(save(DRAFT));
        reopenQaMonth();
        log("▶ ME_SC003_TC_001 | " + page.getStatus() + " | " + page.getExpenses() + " | " + page.getButtons());
        Assert.assertEquals(page.getStatus(), "Draft", "❌ Status");
        assertRow(H1, "Expense", "100");
        assertRow(H2, "Discount", "50");
        Assert.assertEquals(page.getButtons(), Arrays.asList(DRAFT, PUBLISH), "❌ A draft can still be edited");
    }

    private void assertRow(String head, String type, String amount) {
        Row r = page.getExpense(head);
        Assert.assertEquals(r.type, type, "❌ Type of " + head);
        Assert.assertEquals(n(r.amount).compareTo(n(amount)), 0, "❌ Amount of " + head + ": " + r.amount);
    }

    @Test(priority = 10, description = "ME_SC002_TC_004 — Zero, decimal, very large and negative amounts saved as draft (recorded, Q15 / Q16)")
    public void sc002_tc004_unusualAmounts() throws Exception {
        requireNotPublished();
        try {
            for (String v : Arrays.asList("0", "100.50", "776657000", "-100")) {
                page.clearAll();
                page.fill(H1, "Expense", v);
                String m = save(DRAFT);
                reopenQaMonth();
                log("▶ ME_SC002_TC_004 | " + v + " → \"" + m + "\" | saved " + page.getExpense(H1));
            }
        } finally {
            reopenQaMonth();
            page.clearAll();
            page.fill(H1, "Expense", "100");
            page.fill(H2, "Discount", "50");
            save(DRAFT);
        }
        reopenQaMonth();
        assertRow(H1, "Expense", "100");
        assertRow(H2, "Discount", "50");
    }

    @Test(priority = 11, dependsOnMethods = "sc003_tc001_draft", description = "ME_SC003_TC_002 — Publish")
    public void sc003_tc002_publish() throws Exception {
        requireNotPublished();
        assertRow(H1, "Expense", "100");
        assertRow(H2, "Discount", "50");
        assertSaved(save(PUBLISH));
        reopenQaMonth();
        log("▶ ME_SC003_TC_002 | " + page.getStatus() + " | " + page.getExpenses() + " | " + page.getButtons());
        Assert.assertEquals(page.getStatus(), "Published", "❌ Status");
        Assert.assertEquals(page.getButtons(), Collections.singletonList(UPDATE), "❌ Buttons");
        assertRow(H1, "Expense", "100");
        assertRow(H2, "Discount", "50");
    }

    // Whether this is allowed after the payout is completed is open (QueryLogs Q18)
    @Test(priority = 12, description = "ME_SC003_TC_003 — Update after Publish")
    public void sc003_tc003_updatePublished() throws Exception {
        page.openSheet(DEMO, QA_MONTH);
        if (!page.getStatus().equals("Published")) throw new SkipException("Demo Center " + QA_MONTH + " is not published: " + page.getStatus());
        String now = n(page.getExpense(H1).amount).compareTo(n("150")) == 0 ? "100" : "150";
        page.fill(H1, "Expense", now);
        assertSaved(save(UPDATE));
        reopenQaMonth();
        log("▶ ME_SC003_TC_003 | " + page.getStatus() + " | " + page.getExpenses());
        Assert.assertEquals(page.getStatus(), "Published", "❌ Status");
        assertRow(H1, "Expense", now);
    }
}
