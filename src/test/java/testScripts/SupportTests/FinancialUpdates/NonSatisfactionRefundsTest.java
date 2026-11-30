package testScripts.SupportTests.FinancialUpdates;

import org.testng.Assert;
import org.testng.Reporter;
import org.testng.SkipException;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;
import pages.Navigations;
import pages.Support.FinancialUpdates.NonSatisfactionRefundsPage;
import utils.BaseTest;

import java.io.File;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// ═══════════════════════════════════════════════════════════════
// NON SATISFACTION REFUNDS (Support → Financial Updates → Non Satisfaction Refunds, /non_satisfaction_refund)
// Source: "TC_Support_Financial_Updates_2026 (1).xlsx", sheet "TC_Non Satisfaction Refunds" (12 TCs),
// updated to the live screen (2026-11-19) + new TCs from exploration → TC_Support_Financial_Updates.xlsx,
// sheet TC_NonSatisfactionRefunds. Runs as Rakesh (no user switch, user 2026-11-18).
//
// Saves (approved by the user, 2026-11-18 — "non-satisfaction refund requests incl. approve / reject"):
// SC002_TC_001 adds a request for NSR_CHILD and SC005_TC_002 approves it; SC002_TC_004 adds one for
// NSR_REJECT_CHILD and SC005_TC_004 rejects it. SC004_TC_001 (corporate payer) / SC004_TC_002 (1-day rule)
// expect a block; a request that still gets created is rejected so nothing stays pending.
// The sheet's child 36020 is no longer in the Child dropdown (2026-11-19).
// ═══════════════════════════════════════════════════════════════
public class NonSatisfactionRefundsTest extends BaseTest {

    private static final String NSR_CHILD = System.getProperty("nsrChild", "50920");
    private static final String NSR_REJECT_CHILD = System.getProperty("nsrRejectChild", "53115,46195");
    private static final String NSR_CORPORATE_CHILD = System.getProperty("nsrCorporateChild", "57826");
    private static final String NSR_CENTER = System.getProperty("nsrCenter", "Sector 122, Noida");
    private static final String ADD_CONFIRM = "Are you sure want to add Non Satisfaction Refund request?";
    private static final String ADD_SUCCESS = "Non Satisfaction Refund request added successfully";
    private static final Pattern AMOUNT_MSG = Pattern.compile("Monthly billing is Rs\\. ([\\d,.]+), An amount of Rs\\. ([\\d,.]+) will be credit");
    private static final List<String> VISIBLE_COLUMNS = Arrays.asList("Child Name", "Request Date", "Refund Reason",
            "Approve/Reject Comment", "Refund Amount", "Approved/rejectDate & User By", "Action");

    Navigations navigations;
    NonSatisfactionRefundsPage page;

    // Shared between the save tests
    private String approveRequestId = "";
    private String rejectRequestId = "";
    private String rejectChildId = "";

    @BeforeClass(alwaysRun = true)
    public void setUp() throws InterruptedException {
        navigations = new Navigations(driver);
        acknowledgePolicyNotificationIfPresent();
        closeNotificationDropdownIfOpen();
    }

    @BeforeMethod(alwaysRun = true)
    public void openScreen() throws InterruptedException {
        ensureBrowserAlive();
        dismissAlertIfPresent();
        reopen();
    }

    // Chrome sometimes drops the session during the reload after a save — relaunch and log in again
    private boolean ensureBrowserAlive() throws InterruptedException {
        try {
            driver.getTitle();
            return false;
        } catch (Exception e) {
            Reporter.log("⚠ Browser session lost — relaunching (" + String.valueOf(e.getMessage()).split("\n")[0] + ")", true);
            try { driver.quit(); } catch (Exception ignored) { }
            openBrowser("chrome");
            setUp();
            return true;
        }
    }

    private void reopen() throws InterruptedException {
        navigations.goToNonSatisfactionRefunds();
        dismissAlertIfPresent();
        page = new NonSatisfactionRefundsPage(driver);
        Assert.assertTrue(page.isPageLoaded(), "❌ Non Satisfaction Refunds did not load");
    }

    private static double rupees(String s) {
        String v = s.replace("Rs.", "").replaceAll("[^0-9.]", "");
        return v.isEmpty() ? 0 : Double.parseDouble(v);
    }

    private Set<String> requestIdsOf(String childId) {
        Set<String> ids = new LinkedHashSet<>();
        for (Map<String, String> r : page.getRowsForChild(childId)) ids.add(r.get("request_id"));
        return ids;
    }

    private Map<String, String> rowOf(String childId, String requestId) {
        for (Map<String, String> r : page.getRowsForChild(childId)) if (requestId.equals(r.get("request_id"))) return r;
        return null;
    }

    // A Pending (Approve/Reject still offered) "QA Auto" request left by an earlier run, or ""
    private String pendingQaRequest(String childId) {
        for (Map<String, String> r : page.getRowsForChild(childId)) {
            String reason = r.getOrDefault("Refund Reason Full", "") + " " + r.getOrDefault("Refund Reason", "");
            if ("yes".equals(r.get("approve")) && "yes".equals(r.get("reject")) && reason.contains("QA Auto")) return r.get("request_id");
        }
        return "";
    }

    // Fills the issue form and accepts the confirm; returns [message, new request id or ""]
    private String[] addRequest(String childId, LocalDate date, String comments) throws InterruptedException {
        Set<String> before = requestIdsOf(childId);
        page.selectChild(childId);
        page.waitForTopMessage();
        page.setRequestDate(date);
        page.enterComments(comments);
        page.startCapture(true);
        page.clickAddRequest();
        // A save reloads the page (flash cookie); a block shows a warning in place. No driver calls while it reloads.
        Thread.sleep(5000);
        String msg;
        if (ensureBrowserAlive()) {
            msg = "(browser lost during the reload — message not read)";
            reopen();
        } else {
            page.isPageLoaded();
            msg = page.getTopMessage();
            Assert.assertEquals(page.getCapturedConfirms(), Collections.singletonList(ADD_CONFIRM), "❌ Add confirm text");
        }
        Set<String> now = requestIdsOf(childId);
        now.removeAll(before);
        String newId = now.isEmpty() ? "" : now.iterator().next();
        Reporter.log("   Add for " + childId + " (" + date + ") → message [" + msg + "], new request [" + newId + "]", true);
        return new String[]{msg, newId};
    }

    private String rejectRequest(String requestId, String comments) throws InterruptedException {
        page.startCapture(true);
        page.openReject(requestId);
        page.enterRejectComments(comments);
        page.clickRejectSubmit();
        String msg = page.waitForModalMessage(page.rejectSelector());
        Reporter.log("   Reject " + requestId + " → confirms " + page.getCapturedConfirms() + ", message [" + msg + "]", true);
        page.waitForReload();
        return msg;
    }

    // ════════════════════════════════════════════════════════════════════
    //  SC001 — Default view, issue form, filters
    // ════════════════════════════════════════════════════════════════════
    @Test(priority = 1, description = "SC001_TC_001 — Default view of Non Satisfaction Refunds")
    public void sc001_tc001_defaultView() {
        Reporter.log("▶ SC001_TC_001 — Default view", true);
        Assert.assertEquals(page.getMenuPath(), "Support > Financial Updates > Non Satisfaction Refunds", "❌ Menu path");
        Assert.assertEquals(page.getHeadings(), Arrays.asList("Issue Non Satisfaction Refund", "Non Satisfaction Refunds"), "❌ Headings");
        Assert.assertEquals(page.getFormLabels(), Arrays.asList("Child", "Request Date", "Comments"), "❌ Form labels");
        Assert.assertEquals(page.getChildSelectionText(), "Select Child", "❌ Child default");
        Assert.assertTrue(page.getChildOptionCount() > 0, "❌ Child dropdown is empty");
        Assert.assertEquals(page.getRequestDatePlaceholder(), "Refund request date", "❌ Request Date placeholder");
        Assert.assertEquals(page.getRequestDateText(), "", "❌ Request Date not empty");
        Assert.assertEquals(page.getCommentsPlaceholder(), "Enter your comments here", "❌ Comments placeholder");
        Assert.assertTrue(page.isAddRequestVisible(), "❌ Add Request button missing");
        Assert.assertEquals(page.getCenterText(), "All Center", "❌ Center default");
        Assert.assertTrue(page.isSearchVisible(), "❌ Search box missing");
        Assert.assertTrue(page.isPaginationVisible(), "❌ Pagination missing");
        Assert.assertEquals(page.getDownloadButtonText(), "Download Data", "❌ Download button");
        Assert.assertEquals(page.getVisibleColumnHeaders(), VISIBLE_COLUMNS, "❌ Visible columns");
        Assert.assertEquals(page.getPageLength(), 20, "❌ Rows per page");
        Reporter.log("   Rows: " + page.getTotalRowCount() + " | actions " + page.getActionSummary() + " | " + page.getInfoText(), true);
        Reporter.log("✅ SC001_TC_001 PASSED", true);
    }

    @Test(priority = 2, description = "SC001_TC_002 — Request Date picker allows the last 2 months up to today")
    public void sc001_tc002_requestDateLimits() throws InterruptedException {
        Reporter.log("▶ SC001_TC_002 — Request Date limits", true);
        LocalDate today = LocalDate.now();
        Assert.assertEquals(page.getRequestDateMax(), today.toString(), "❌ Max date is not today");
        Assert.assertEquals(page.getRequestDateMin(), today.minusMonths(2).toString(), "❌ Min date is not today − 2 months");
        page.setRequestDate(today.minusDays(1));
        Assert.assertEquals(page.getRequestDateSubmitValue(), today.minusDays(1).toString(), "❌ Selected date (submit value)");
        Assert.assertEquals(page.getRequestDateText(), today.minusDays(1).format(DateTimeFormatter.ofPattern("d MMMM, yyyy", Locale.ENGLISH)),
                "❌ Selected date text");
        Reporter.log("✅ SC001_TC_002 PASSED", true);
    }

    @Test(priority = 3, description = "SC001_TC_003 — Choosing a child shows the monthly billing and the refund amount")
    public void sc001_tc003_childRefundAmount() throws InterruptedException {
        Reporter.log("▶ SC001_TC_003 — Child refund amount", true);
        String option = page.getChildOptionText(NSR_CHILD);
        Assert.assertFalse(option.isEmpty(), "❌ Child " + NSR_CHILD + " not in the Child dropdown");
        Assert.assertTrue(option.matches(".+- " + NSR_CHILD + ": .+"), "❌ Option format: " + option);
        page.selectChild(NSR_CHILD);
        String msg = page.waitForTopMessage();
        Matcher m = AMOUNT_MSG.matcher(msg);
        Assert.assertTrue(m.find(), "❌ Amount message: " + msg);
        double monthly = rupees(m.group(1)), refund = rupees(m.group(2));
        Reporter.log("   " + option + " → " + msg, true);
        Assert.assertEquals(rupees(page.getCalculatedRefundAmount()), refund, 0.001, "❌ Hidden refund amount ≠ message");
        Assert.assertEquals(refund, (double) Math.round(monthly / 30), 0.001, "❌ Refund ≠ round(monthly / 30)");
        Reporter.log("✅ SC001_TC_003 PASSED", true);
    }

    @Test(priority = 4, description = "SC001_TC_005 — Select Center filters the table")
    public void sc001_tc005_centerFilter() throws InterruptedException {
        Reporter.log("▶ SC001_TC_005 — Center filter", true);
        int all = page.getTotalRowCount();
        Assert.assertTrue(page.getCenterOptions().contains(NSR_CENTER), "❌ Centre missing: " + NSR_CENTER);
        page.selectCenter(NSR_CENTER);
        Assert.assertEquals(page.getCenterText(), NSR_CENTER, "❌ Centre not kept after Filter");
        int filtered = page.getTotalRowCount();
        Reporter.log("   All " + all + " → " + NSR_CENTER + " " + filtered, true);
        Assert.assertTrue(filtered <= all, "❌ Filter returned more rows");
        if (filtered == 0) Assert.assertEquals(page.getEmptyTableMessage(), "No data available in table", "❌ Empty message");
        page.selectCenter("All Center");
        Assert.assertEquals(page.getTotalRowCount(), all, "❌ All Center does not restore the rows");
        Reporter.log("✅ SC001_TC_005 PASSED", true);
    }

    // ════════════════════════════════════════════════════════════════════
    //  SC002 — Add Request
    // ════════════════════════════════════════════════════════════════════
    @Test(priority = 5, description = "SC002_TC_002 — Add Request with empty fields shows the validation messages")
    public void sc002_tc002_addValidation() throws InterruptedException {
        Reporter.log("▶ SC002_TC_002 — Add validation", true);
        page.startCapture(false);
        page.clickAddRequest();
        Map<String, String> errors = page.getFormErrors();
        Reporter.log("   Errors: " + errors, true);
        Assert.assertEquals(errors.get("refund_child_id"), "Please Select child!", "❌ Child error");
        Assert.assertEquals(errors.get("refund_date"), "Refund request date Required!", "❌ Date error");
        Assert.assertEquals(errors.get("refund_comments"), "Refund Comment Required!", "❌ Comments error");
        Assert.assertTrue(page.getCapturedConfirms().isEmpty(), "❌ Confirm shown for an empty form");
        Reporter.log("✅ SC002_TC_002 PASSED", true);
    }

    @Test(priority = 6, description = "SC002_TC_003 — Cancel on the add confirm saves nothing")
    public void sc002_tc003_addCancel() throws InterruptedException {
        Reporter.log("▶ SC002_TC_003 — Add Cancel", true);
        int before = page.getTotalRowCount();
        page.selectChild(NSR_CHILD);
        page.waitForTopMessage();
        page.setRequestDate(LocalDate.now());
        page.enterComments("QA Auto - cancel");
        page.startCapture(false);
        page.clickAddRequest();
        Assert.assertEquals(page.getCapturedConfirms(), Collections.singletonList(ADD_CONFIRM), "❌ Confirm text");
        Assert.assertTrue(page.getFormErrors().isEmpty(), "❌ Validation errors on a filled form");
        Thread.sleep(2000);
        reopen();
        Assert.assertEquals(page.getTotalRowCount(), before, "❌ A request was added after Cancel");
        Reporter.log("✅ SC002_TC_003 PASSED", true);
    }

    @Test(priority = 7, description = "SC002_TC_001 — Add Request creates a pending request (Approve / Reject)")
    public void sc002_tc001_addRequest() throws InterruptedException {
        Reporter.log("▶ SC002_TC_001 — Add Request (child " + NSR_CHILD + ")", true);
        String existing = pendingQaRequest(NSR_CHILD);
        if (!existing.isEmpty()) {
            // Reuse it — max 5 requests per child per month
            approveRequestId = existing;
            Reporter.log("   Reusing pending request " + existing + " — row: " + rowOf(NSR_CHILD, existing), true);
            Reporter.log("✅ SC002_TC_001 PASSED (existing request)", true);
            return;
        }
        String[] r = addRequest(NSR_CHILD, LocalDate.now(), "QA Auto - non satisfaction refund (approve)");
        Assert.assertFalse(r[1].isEmpty(), "❌ No new request row for " + NSR_CHILD + " (message: " + r[0] + ")");
        Assert.assertTrue(r[0].contains(ADD_SUCCESS) || r[0].startsWith("(browser lost"), "❌ Add message: " + r[0]);
        approveRequestId = r[1];
        Map<String, String> row = rowOf(NSR_CHILD, approveRequestId);
        Reporter.log("   Row: " + row, true);
        Assert.assertEquals(row.get("approve"), "yes", "❌ Approve button missing");
        Assert.assertEquals(row.get("reject"), "yes", "❌ Reject button missing");
        Assert.assertTrue(row.get("Refund Reason Full").contains("QA Auto - non satisfaction refund (approve)")
                || row.get("Refund Reason").contains("QA Auto"), "❌ Refund Reason does not show the comment");
        Reporter.log("✅ SC002_TC_001 PASSED", true);
    }

    // ════════════════════════════════════════════════════════════════════
    //  SC005 — Approve / Reject
    // ════════════════════════════════════════════════════════════════════
    @Test(priority = 8, description = "SC005_TC_001 — Approve popup details and validation")
    public void sc005_tc001_approveValidation() throws InterruptedException {
        Reporter.log("▶ SC005_TC_001 — Approve validation", true);
        if (approveRequestId.isEmpty()) throw new SkipException("No request from SC002_TC_001");
        String data = page.getRequestData(approveRequestId);
        Reporter.log("   request-data: " + data, true);
        page.openApprove(approveRequestId);
        Assert.assertTrue(page.isApproveModalVisible(), "❌ Approve popup did not open");
        Reporter.log("   Popup: " + page.getApproveModalText(), true);
        String calculated = page.getApproveField("refund_amount");
        Reporter.log("   Pre-filled amount: [" + calculated + "]", true);

        page.startCapture(false);
        page.setApproveAmount("");
        page.enterApproveComments("");
        page.clickApproveSubmit();
        String err = page.getApproveError();
        Reporter.log("   Empty → " + err, true);
        Assert.assertTrue(err.contains("Refund Amount required!"), "❌ Amount required message: " + err);

        page.setApproveAmount("999999");
        page.clickApproveSubmit();
        err = page.getApproveError();
        Reporter.log("   Too high → " + err, true);
        Assert.assertTrue(err.contains("Refund amount cannot be greater than calculated amount!"), "❌ Max amount message: " + err);

        page.setApproveAmount("1");
        page.clickApproveSubmit();
        err = page.getApproveError();
        Reporter.log("   No comments → " + err, true);
        Assert.assertTrue(err.contains("Refund Comments Required!"), "❌ Comments message: " + err);
        Assert.assertTrue(page.getCapturedConfirms().isEmpty(), "❌ Confirm shown while invalid");
        page.closeModals();
        Reporter.log("✅ SC005_TC_001 PASSED", true);
    }

    @Test(priority = 9, description = "SC005_TC_002 — Approve the request")
    public void sc005_tc002_approve() throws InterruptedException {
        Reporter.log("▶ SC005_TC_002 — Approve", true);
        if (approveRequestId.isEmpty()) throw new SkipException("No request from SC002_TC_001");
        page.openApprove(approveRequestId);
        String amount = page.getApproveField("refund_amount");
        if (amount.isEmpty()) {
            Matcher m = Pattern.compile("\"refund_amount\"\\s*:\\s*\"?([\\d.]+)").matcher(page.getRequestData(approveRequestId));
            amount = m.find() ? m.group(1) : "100";
            page.setApproveAmount(amount);
        }
        page.enterApproveComments("QA Auto - approved");
        page.startCapture(true);
        page.clickApproveSubmit();
        String msg = page.waitForModalMessage(page.approveSelector());
        List<String> confirms = page.getCapturedConfirms();
        Reporter.log("   Amount " + amount + " → confirms " + confirms + ", message [" + msg + "]", true);
        Assert.assertEquals(confirms, Collections.singletonList("Are you sure want to approve Non Satisfaction Refund request?"), "❌ Approve confirm");
        page.waitForReload();
        reopen();
        Map<String, String> row = rowOf(NSR_CHILD, approveRequestId);
        Reporter.log("   Row after approve: " + row, true);
        Assert.assertNotNull(row, "❌ Request row gone after approve");
        Assert.assertEquals(row.get("approve"), "no", "❌ Approve still offered");
        Assert.assertEquals(row.get("Action"), "Approved", "❌ Action after approve");
        Assert.assertEquals(rupees(row.get("Refund Amount")), rupees(amount), 0.001, "❌ Refund Amount");
        Assert.assertTrue(row.get("Approve/Reject Comment").contains("QA Auto - approved"), "❌ Approve comment");
        Assert.assertTrue(row.get("Approved/rejectDate & User By").contains("Rakesh"), "❌ Approved by");
        Reporter.log("✅ SC005_TC_002 PASSED", true);
    }

    @Test(priority = 10, description = "SC002_TC_004 — Add a second request (for reject)")
    public void sc002_tc004_addRequestForReject() throws InterruptedException {
        Reporter.log("▶ SC002_TC_004 — Add Request for reject", true);
        for (String c : NSR_REJECT_CHILD.split(",")) if (!page.getChildOptionText(c.trim()).isEmpty()) { rejectChildId = c.trim(); break; }
        if (rejectChildId.isEmpty()) throw new SkipException("None of " + NSR_REJECT_CHILD + " is in the Child dropdown");
        String existing = pendingQaRequest(rejectChildId);
        if (!existing.isEmpty()) {
            rejectRequestId = existing;
            Reporter.log("✅ SC002_TC_004 PASSED (reusing pending request " + existing + ", child " + rejectChildId + ")", true);
            return;
        }
        String[] r = addRequest(rejectChildId, LocalDate.now(), "QA Auto - non satisfaction refund (reject)");
        Assert.assertFalse(r[1].isEmpty(), "❌ No new request row for " + rejectChildId + " (message: " + r[0] + ")");
        Assert.assertTrue(r[0].contains(ADD_SUCCESS) || r[0].startsWith("(browser lost"), "❌ Add message: " + r[0]);
        rejectRequestId = r[1];
        Reporter.log("✅ SC002_TC_004 PASSED (request " + rejectRequestId + ", child " + rejectChildId + ")", true);
    }

    @Test(priority = 11, description = "SC005_TC_003 — Reject popup validation")
    public void sc005_tc003_rejectValidation() throws InterruptedException {
        Reporter.log("▶ SC005_TC_003 — Reject validation", true);
        if (rejectRequestId.isEmpty()) throw new SkipException("No request from SC002_TC_004");
        page.openReject(rejectRequestId);
        Assert.assertTrue(page.isRejectModalVisible(), "❌ Reject popup did not open");
        Reporter.log("   Popup: " + page.getRejectModalText(), true);
        page.startCapture(false);
        page.enterRejectComments("");
        page.clickRejectSubmit();
        String err = page.getRejectError();
        Assert.assertTrue(err.contains("Reject Comments Required!"), "❌ Reject comments message: " + err);
        Assert.assertTrue(page.getCapturedConfirms().isEmpty(), "❌ Confirm shown while invalid");
        page.closeModals();
        Reporter.log("✅ SC005_TC_003 PASSED", true);
    }

    @Test(priority = 12, description = "SC005_TC_004 — Reject the request")
    public void sc005_tc004_reject() throws InterruptedException {
        Reporter.log("▶ SC005_TC_004 — Reject", true);
        if (rejectRequestId.isEmpty()) throw new SkipException("No request from SC002_TC_004");
        rejectRequest(rejectRequestId, "QA Auto - rejected");
        Assert.assertTrue(page.getCapturedConfirms().isEmpty() || page.getCapturedConfirms().get(0).startsWith("Are you sure want to reject Non Satisfaction Refund request?"),
                "❌ Reject confirm: " + page.getCapturedConfirms());
        reopen();
        Map<String, String> row = rowOf(rejectChildId, rejectRequestId);
        Reporter.log("   Row after reject: " + row, true);
        Assert.assertNotNull(row, "❌ Request row gone after reject");
        Assert.assertEquals(row.get("reject"), "no", "❌ Reject still offered");
        Assert.assertEquals(row.get("Action"), "Reject", "❌ Action after reject");
        Assert.assertTrue(row.get("Approve/Reject Comment").contains("QA Auto - rejected"), "❌ Reject comment");
        Reporter.log("✅ SC005_TC_004 PASSED", true);
    }

    // ════════════════════════════════════════════════════════════════════
    //  SC004 — Business rules
    // ════════════════════════════════════════════════════════════════════
    @Test(priority = 13, description = "SC004_TC_001 — Not applicable for a corporate payer")
    public void sc004_tc001_corporatePayerBlocked() throws InterruptedException {
        Reporter.log("▶ SC004_TC_001 — Corporate payer (child " + NSR_CORPORATE_CHILD + ")", true);
        if (page.getChildOptionText(NSR_CORPORATE_CHILD).isEmpty()) throw new SkipException("Child " + NSR_CORPORATE_CHILD + " not in the Child dropdown");
        String[] r = addRequest(NSR_CORPORATE_CHILD, LocalDate.now(), "QA Auto - corporate payer check");
        if (!r[1].isEmpty()) rejectRequest(r[1], "QA Auto - created by the corporate payer check");
        Assert.assertTrue(r[1].isEmpty(), "❌ A request was created for a corporate payer (request " + r[1] + ", rejected again)");
        Assert.assertTrue(r[0].contains("Credit are not applicable for the credit type Not Satisfied for Corporate payers"), "❌ Message: " + r[0]);
        Reporter.log("✅ SC004_TC_001 PASSED", true);
    }

    @Test(priority = 14, description = "SC004_TC_002 — Refund request can be applied up to 1 day of the requested date")
    public void sc004_tc002_oneDayRule() throws InterruptedException {
        Reporter.log("▶ SC004_TC_002 — 1-day rule", true);
        String child = rejectChildId.isEmpty() ? NSR_CHILD : rejectChildId;
        String[] r = addRequest(child, LocalDate.now().minusDays(2), "QA Auto - 1 day rule check");
        if (!r[1].isEmpty()) rejectRequest(r[1], "QA Auto - created by the 1-day rule check");
        Assert.assertTrue(r[1].isEmpty(), "❌ A request dated 2 days back was created (request " + r[1] + ", rejected again)");
        Assert.assertTrue(r[0].contains("Refund Request can be applied upto 1 day of requested date!"), "❌ Message: " + r[0]);
        Reporter.log("✅ SC004_TC_002 PASSED", true);
    }

    // ════════════════════════════════════════════════════════════════════
    //  SC003 — Search, download, pagination, sorting
    // ════════════════════════════════════════════════════════════════════
    @Test(priority = 15, description = "SC003_TC_001 — Search")
    public void sc003_tc001_search() throws InterruptedException {
        Reporter.log("▶ SC003_TC_001 — Search", true);
        String name = page.getColumnValues("Child Name").get(0);
        page.searchTable(name);
        List<String> names = page.getColumnValues("Child Name");
        Assert.assertFalse(names.isEmpty(), "❌ No rows for " + name);
        for (String n : names) Assert.assertTrue(n.toLowerCase().contains(name.toLowerCase()), "❌ Row does not match: " + n);
        page.searchTable("zzqq-no-such-child");
        Assert.assertEquals(page.getEmptyTableMessage(), "No matching records found", "❌ No-match message");
        page.searchTable("");
        Reporter.log("✅ SC003_TC_001 PASSED", true);
    }

    @Test(priority = 16, description = "SC003_TC_002 — Download Data (CSV)")
    public void sc003_tc002_download() throws Exception {
        Reporter.log("▶ SC003_TC_002 — Download Data", true);
        String title = page.getDownloadFileTitle();
        String expected = "Non_Satisfaction_Data_" + LocalDate.now().format(DateTimeFormatter.ofPattern("dd_MM_yyyy"));
        Reporter.log("   File title: " + title, true);
        Assert.assertEquals(title, expected, "❌ CSV file name");
        File downloads = new File(System.getProperty("user.home"), "Downloads");
        long start = System.currentTimeMillis();
        page.clickDownload();
        File csv = null;
        for (int i = 0; i < 30 && csv == null; i++) {
            File[] f = downloads.listFiles((d, n) -> n.startsWith("Non_Satisfaction_Data") && n.endsWith(".csv"));
            if (f != null) for (File x : f) if (x.lastModified() >= start - 2000 && (csv == null || x.lastModified() > csv.lastModified())) csv = x;
            if (csv == null) Thread.sleep(1000);
        }
        Assert.assertNotNull(csv, "❌ No Non_Satisfaction_Data*.csv downloaded");
        List<String> lines = Files.readAllLines(csv.toPath());
        lines.removeIf(String::isEmpty);
        Reporter.log("   " + csv.getName() + " | " + lines.size() + " lines | header " + lines.get(0), true);
        String header = lines.get(0).replace(' ', ' ');
        for (String h : Arrays.asList("Child Name", "Request Date", "Refund Reason", "Approve/Reject Comment", "Refund Amount"))
            Assert.assertTrue(header.contains("\"" + h + "\""), "❌ CSV column missing: " + h);
        Assert.assertFalse(header.contains("Action"), "❌ CSV has the Action column");
        Reporter.log("   CSV data rows: " + (lines.size() - 1) + " | grid rows: " + page.getTotalRowCount(), true);
        Reporter.log("✅ SC003_TC_002 PASSED", true);
    }

    @Test(priority = 17, description = "SC003_TC_003 — Pagination, 20 rows per page")
    public void sc003_tc003_pagination() throws InterruptedException {
        Reporter.log("▶ SC003_TC_003 — Pagination", true);
        int total = page.getTotalRowCount();
        if (total <= 20) throw new SkipException("Only " + total + " rows — one page");
        Assert.assertEquals(page.getPageRowCount(), 20, "❌ Rows on page 1");
        Assert.assertTrue(page.getInfoText().startsWith("Showing 1 to 20 of " + total), "❌ Info: " + page.getInfoText());
        page.clickNextPage();
        Assert.assertEquals(page.getCurrentPage(), 2, "❌ Next page");
        Assert.assertTrue(page.getInfoText().startsWith("Showing 21 to"), "❌ Info page 2: " + page.getInfoText());
        page.clickPreviousPage();
        Assert.assertEquals(page.getCurrentPage(), 1, "❌ Previous page");
        Reporter.log("✅ SC003_TC_003 PASSED", true);
    }

    @Test(priority = 18, description = "SC003_TC_004 — Column sorting")
    public void sc003_tc004_sorting() throws InterruptedException {
        Reporter.log("▶ SC003_TC_004 — Sorting", true);
        for (String col : Arrays.asList("Child Name", "Refund Amount")) {
            page.clickColumnHeader(col);
            String cls = page.getHeaderSortClass(col);
            List<String> v = page.getOrderedColumnValues(col);
            boolean asc = cls.contains("sorting_asc");
            Assert.assertTrue(asc || cls.contains("sorting_desc"), "❌ " + col + " not sorted: " + cls);
            for (int i = 1; i < v.size(); i++) {
                int c = col.equals("Refund Amount") ? Double.compare(rupees(v.get(i - 1)), rupees(v.get(i)))
                        : v.get(i - 1).compareToIgnoreCase(v.get(i));
                Assert.assertTrue(asc ? c <= 0 : c >= 0, "❌ " + col + " order at " + i + ": " + v.get(i - 1) + " / " + v.get(i));
            }
            Reporter.log("   " + col + " " + (asc ? "asc" : "desc") + " OK (" + v.size() + " rows)", true);
        }
        Reporter.log("✅ SC003_TC_004 PASSED", true);
    }
}
