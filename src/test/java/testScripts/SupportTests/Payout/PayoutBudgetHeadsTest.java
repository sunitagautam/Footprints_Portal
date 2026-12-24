package testScripts.SupportTests.Payout;

import org.testng.Assert;
import org.testng.Reporter;
import org.testng.SkipException;
import org.testng.annotations.Test;
import pages.Support.Payout.PayoutBudgetHeadsPage;
import utils.IAutoConstant;

import java.io.File;
import java.nio.file.Files;
import java.util.*;
import java.util.stream.Collectors;

import static pages.Support.Payout.PayoutBudgetHeadsPage.*;

// ═══════════════════════════════════════════════════════════════
// PAYOUT BUDGET HEADS (Support → Payout → Franchise Monthly Expenses Budget Heads)
// Test cases: TC_Support_Payout.xlsx, sheet TC_PayoutBudgetHeads. Runs as Aijaz Ahmed (Manage_Budget_Heads).
// Saves (approved by the user 2026-12-23): ONLY the head "QA Auto Budget Head" — added once, reused, always left Active.
// Not automated: BH_SC002_TC_005 duplicate (would leave a second head that cannot be deleted, Q6) and BH_SC004_TC_001
// (needs a user without the right, Q2).
// ═══════════════════════════════════════════════════════════════
public class PayoutBudgetHeadsTest extends PayoutBaseTest {

    private static final String QA_HEAD = "QA Auto Budget Head", QA_COMPANY = "Footprints Childcare";
    private static final String DEMO_CENTER_ID = "100", QA_MONTH = "2027-03";
    private static final String SUCCESS = "Payout budget head detail updated successfully.";
    PayoutBudgetHeadsPage page;

    @Override protected String screenKey() { return "Payout Budget Heads"; }
    @Override protected String right() { return "Manage_Budget_Heads"; }

    @Override protected void open() throws Exception {
        navigations.goToPayoutBudgetHeads();
        page = new PayoutBudgetHeadsPage(driver);
        Assert.assertTrue(page.isPageLoaded(), "❌ Payout Budget Heads did not load");
    }

    private static void log(String s) { Reporter.log(s, true); }

    private Set<String> titles() {
        return page.getRows(0).stream().map(r -> r.get("Budget Head")).collect(Collectors.toCollection(TreeSet::new));
    }

    private void requireQaHead() throws InterruptedException {
        if (page.getHead(QA_HEAD) == null) throw new SkipException(QA_HEAD + " does not exist (BH_SC002_TC_003 adds it)");
    }

    // ✅ Saves the QA head with its normal values
    private String saveQaHead(String gst, String status, String remark) throws InterruptedException {
        page.openEdit(QA_HEAD);
        page.fill(GST, gst);
        page.fill(STATUS, status);
        page.fill(REMARK, remark);
        return page.submitAndGetMessage();
    }

    // ✅ Puts the QA head back to its normal values, also when the test lost the browser (openScreen relaunches it)
    private void restoreQaHead() throws Exception {
        openScreen();
        saveQaHead("18", "Active", "QA automation");
        openScreen();
    }

    @Test(priority = 1, description = "BH_SC001_TC_001 — Default view")
    public void sc001_tc001_defaultView() {
        log("▶ BH_SC001_TC_001 | menu " + page.getMenuPaths() + " | " + page.getInfoText());
        Assert.assertEquals(page.getHeading(), "Payout Budget Heads", "❌ Heading");
        Assert.assertTrue(page.isAddButtonVisible(), "❌ Add New Head button");
        Assert.assertEquals(page.getHeaders(), Arrays.asList("Budget Head", "Company", "GST", "Remark", "Status", "Action"), "❌ Columns");
        Assert.assertEquals(page.getPageLength(), 10, "❌ Rows per page");
        Assert.assertEquals(page.getOrder(), "[[0,\"asc\"]]", "❌ Default order");
        Assert.assertFalse(page.isColumnSortable("Action"), "❌ Action must not be sortable");
        Assert.assertTrue(page.getExportButtons().get(0).startsWith("Download Centers Data"), "❌ Download button");
        Assert.assertTrue(page.getInfoText().startsWith("Showing 1 to"), "❌ Entries info");
        long rows = page.getRowCount();
        long icons = page.getRowHtml((int) rows).stream().filter(h -> h.contains("title=\"Edit Budget Head\"")).count();
        Assert.assertEquals(icons, rows, "❌ Every row has an Edit icon");
    }

    @Test(priority = 2, description = "BH_SC001_TC_002 — Search")
    public void sc001_tc002_search() throws InterruptedException {
        page.search("Food");
        log("▶ BH_SC001_TC_002 | Food → " + titles());
        Assert.assertTrue(page.getRowCount() > 0, "❌ No result for Food");
        for (Map<String, String> r : page.getRows(0)) Assert.assertTrue(r.toString().toLowerCase().contains("food"), "❌ Row without Food: " + r);
        page.search("zzzqqq");
        Assert.assertEquals(page.getEmptyMessage(), "No matching records found", "❌ No-match message");
    }

    @Test(priority = 3, description = "BH_SC001_TC_003 — Sorting")
    public void sc001_tc003_sorting() throws InterruptedException {
        for (String col : Arrays.asList("Budget Head", "Company", "GST", "Remark", "Status")) {
            for (int i = 0; i < 2; i++) {
                boolean asc = page.sortBy(col).contains("asc");
                List<String> v = page.getRows(0).stream().map(r -> r.get(col)).collect(Collectors.toList());
                Comparator<String> c = col.equals("GST") ? Comparator.comparingDouble(PayoutBudgetHeadsTest::gst) : Comparator.comparing(String::toLowerCase);
                List<String> e = new ArrayList<>(v);
                e.sort(asc ? c : c.reversed());
                log("▶ BH_SC001_TC_003 | " + col + (asc ? " asc " : " desc ") + v);
                for (int k = 0; k < v.size(); k++) Assert.assertEquals(c.compare(v.get(k), e.get(k)), 0, "❌ " + col + (asc ? " asc" : " desc") + " order: " + v);
            }
        }
    }

    // Blank GST sorts before 0.00
    private static double gst(String s) { return s.isEmpty() ? -1 : Double.parseDouble(s); }

    @Test(priority = 4, description = "BH_SC001_TC_004 — Download")
    public void sc001_tc004_download() throws Exception {
        int rows = page.getTotalCount();
        File f = page.downloadExport("Payout_Budget_Head_List_");
        Assert.assertNotNull(f, "❌ No file downloaded");
        List<String> lines = Files.readAllLines(f.toPath());
        log("▶ BH_SC001_TC_004 | " + f.getName() + " | header " + lines.get(0) + " | rows " + (lines.size() - 1));
        Assert.assertTrue(f.getName().matches("Payout_Budget_Head_List_\\d{2}_\\d{2}_\\d{4}.*\\.csv"), "❌ File name " + f.getName());
        Assert.assertEquals(lines.size() - 1, rows, "❌ Rows in the file");
        for (String c : Arrays.asList("GST", "Remark", "Status")) Assert.assertTrue(lines.get(0).contains("\"" + c + "\""), "❌ Column " + c + " is not in the download (QueryLogs Q4): " + lines.get(0));
    }

    @Test(priority = 5, description = "BH_SC002_TC_001 — Add popup default view")
    public void sc002_tc001_addPopupDefaultView() throws InterruptedException {
        page.openAdd();
        Assert.assertEquals(page.getPopupTitle(), "Add/Edit Budget Head", "❌ Popup title");
        for (String f : Arrays.asList(TITLE, COMPANY, GST, STATUS, REMARK)) Assert.assertEquals(page.getValue(f), "", "❌ " + f + " must be blank");
        Assert.assertEquals(page.getFormOptions(COMPANY), Arrays.asList("--Select--", "FP Preschools Daycare", "Footprints Childcare"), "❌ Company options");
        Assert.assertEquals(page.getFormOptions(STATUS), Arrays.asList("--Select--", "Active", "Inactive"), "❌ Status options");
        Assert.assertEquals(page.getButtons(), Arrays.asList("Submit", "Cancel"), "❌ Buttons");
    }

    @Test(priority = 6, description = "BH_SC002_TC_002 — Add: mandatory fields")
    public void sc002_tc002_mandatoryFields() throws InterruptedException {
        int before = page.getTotalCount();
        page.openAdd();
        Map<String, String> all = page.submitExpectingErrors();
        log("▶ BH_SC002_TC_002 | all blank " + all + " (Compnay typo: QueryLogs Q39)");
        Assert.assertEquals(all.keySet(), new HashSet<>(Arrays.asList(TITLE, COMPANY, STATUS)), "❌ Fields with a message");
        Assert.assertEquals(all.get(TITLE), "Title is required");
        Assert.assertEquals(all.get(STATUS), "Status is required");
        Assert.assertTrue(all.get(COMPANY).matches("Please select Comp(an|na)y type"), "❌ Company message " + all.get(COMPANY));
        page.fill(TITLE, "QA not saved");
        Assert.assertEquals(page.submitExpectingErrors().keySet(), new HashSet<>(Arrays.asList(COMPANY, STATUS)), "❌ Messages after Title");
        page.fill(COMPANY, QA_COMPANY);
        Assert.assertEquals(page.submitExpectingErrors().keySet(), Collections.singleton(STATUS), "❌ Messages after Title + Company");
        page.cancel();
        Assert.assertEquals(page.getTotalCount(), before, "❌ A head was added");
    }

    @Test(priority = 7, description = "BH_SC002_TC_006 — Add: Cancel")
    public void sc002_tc006_cancel() throws InterruptedException {
        Set<String> before = titles();
        page.openAdd();
        page.fill(TITLE, "QA not saved");
        page.fill(COMPANY, QA_COMPANY);
        page.fill(STATUS, "Active");
        page.cancel();
        Assert.assertFalse(page.isPopupOpen(), "❌ The popup is still open");
        navigations.goToPayoutBudgetHeads();
        page.isPageLoaded();
        Assert.assertEquals(titles(), before, "❌ The grid changed after Cancel");
    }

    @Test(priority = 8, description = "BH_SC003_TC_001 — Edit: saved values shown")
    public void sc003_tc001_editValues() throws InterruptedException {
        Map<String, String> r = page.getHead("Streaming");
        Assert.assertNotNull(r, "❌ Head Streaming is not listed");
        page.openEdit("Streaming");
        log("▶ BH_SC003_TC_001 | grid " + r);
        Assert.assertEquals(page.getValue(COMPANY).replace('_', ' '), r.get("Company"), "❌ Company");
        Assert.assertEquals(page.getValue(GST), r.get("GST"), "❌ GST");
        Assert.assertEquals(page.getValue(STATUS), r.get("Status"), "❌ Status");
        Assert.assertEquals(page.getValue(REMARK), r.get("Remark"), "❌ Remark");
    }

    @Test(priority = 9, description = "BH_SC002_TC_003 — Add a head (once) and see it in Monthly Expenses")
    public void sc002_tc003_addHead() throws InterruptedException {
        if (page.getHead(QA_HEAD) == null) {
            page.openAdd();
            page.fill(TITLE, QA_HEAD);
            page.fill(COMPANY, QA_COMPANY);
            page.fill(GST, "18");
            page.fill(STATUS, "Active");
            page.fill(REMARK, "QA automation");
            String m = page.submitAndGetMessage();
            log("▶ BH_SC002_TC_003 | message: " + m);
            Assert.assertEquals(m, SUCCESS, "❌ Success message");
        } else log("▶ BH_SC002_TC_003 | " + QA_HEAD + " already exists — add step not repeated");
        Map<String, String> r = page.getHead(QA_HEAD);
        log("   grid row " + r);
        Assert.assertNotNull(r, "❌ " + QA_HEAD + " is not listed");
        Assert.assertEquals(r.get("Company"), QA_COMPANY, "❌ Company");
        Assert.assertEquals(Double.parseDouble(r.get("GST")), 18.0, "❌ GST");
        Assert.assertEquals(r.get("Status"), "Active", "❌ Status");
        Assert.assertTrue(page.openMonthlyExpensesTable(IAutoConstant.PAYOUT_MONTHLY_EXPENSES_URL, DEMO_CENTER_ID, QA_MONTH).contains(QA_HEAD), "❌ Active head is not in Monthly Expenses");
    }

    @Test(priority = 10, description = "BH_SC003_TC_002 — Edit: update")
    public void sc003_tc002_update() throws Exception {
        requireQaHead();
        String remark = "QA automation " + System.currentTimeMillis() % 100000;
        try {
            Assert.assertEquals(saveQaHead("12", "Active", remark), SUCCESS, "❌ Success message");
            Map<String, String> r = page.getHead(QA_HEAD);
            log("▶ BH_SC003_TC_002 | " + r);
            Assert.assertEquals(Double.parseDouble(r.get("GST")), 12.0, "❌ GST");
            Assert.assertEquals(r.get("Remark"), remark, "❌ Remark");
        } finally {
            restoreQaHead();
        }
    }

    // Text, a negative value and more than 100 must be refused, not saved or changed silently. 18.555 is only recorded
    // (rounding rule open: QueryLogs Q5).
    @Test(priority = 11, description = "BH_SC002_TC_004 — GST % values")
    public void sc002_tc004_gstValues() throws Exception {
        requireQaHead();
        List<String> saved = new ArrayList<>();
        try {
            for (String v : Arrays.asList("abc", "-5", "150", "18.555")) {
                String m = saveQaHead(v, "Active", "QA automation");
                open();
                String now = page.getHead(QA_HEAD).get("GST");
                log("▶ BH_SC002_TC_004 | GST " + v + " → message \"" + m + "\" | saved as " + now);
                if (!v.equals("18.555") && m.equals(SUCCESS)) saved.add(v + " saved as " + now);
            }
        } finally {
            restoreQaHead();
        }
        Assert.assertEquals(Double.parseDouble(page.getHead(QA_HEAD).get("GST")), 18.0, "❌ GST was not restored");
        Assert.assertTrue(saved.isEmpty(), "❌ Invalid GST % accepted without a message: " + saved);
    }

    @Test(priority = 12, description = "BH_SC003_TC_003 — Edit: Inactive (Monthly Expenses effect recorded, Q7)")
    public void sc003_tc003_inactive() throws Exception {
        requireQaHead();
        try {
            Assert.assertEquals(saveQaHead("18", "Inactive", "QA automation"), SUCCESS, "❌ Success message");
            Assert.assertEquals(page.getHead(QA_HEAD).get("Status"), "Inactive", "❌ Status");
            boolean listed = page.openMonthlyExpensesTable(IAutoConstant.PAYOUT_MONTHLY_EXPENSES_URL, DEMO_CENTER_ID, QA_MONTH).contains(QA_HEAD);
            log("▶ BH_SC003_TC_003 | Inactive head listed in Monthly Expenses " + QA_MONTH + ": " + listed);
        } finally {
            restoreQaHead();
        }
        Assert.assertEquals(page.getHead(QA_HEAD).get("Status"), "Active", "❌ " + QA_HEAD + " was not set back to Active");
    }
}
