package testScripts.SupportTests;

import org.openqa.selenium.JavascriptExecutor;
import org.testng.Assert;
import org.testng.Reporter;
import org.testng.annotations.AfterMethod;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;
import pages.Navigations;
import pages.Settings.SystemLogs.UserRightsPage;
import pages.Support.FinancialReports.AccountStatementPage;
import pages.Support.RecentCustomerRequestsPage;
import pages.Support.Regular_ServiceRequests;
import utils.BaseTest;

public class ServiceRequest_PauseTest extends BaseTest {

    // ═══════════════════════════════════════════════
    // TEST DATA
    // ═══════════════════════════════════════════════
    private static final String REGULAR_CHILD_ID = "49149"; // Active, Regular — used for negative/validation tests
    private static final String CHILD_60DAY_RULE = "67336"; // child with a pause Dec 1–30, 2026
    private static final String INACTIVE_CHILD_ID = "69553"; // inactive / paused child

    // Unique children for positive-submission tests (each must have no pending pause)
    private static final String CHILD_TC001 = "72919"; // SC001_TC001: Jan 1–30
    private static final String CHILD_TC002 = "73005"; // SC001_TC002: Jan 1–31
    private static final String CHILD_TC004 = "73032"; // SC001_TC004: Jan 15–Feb 13
    private static final String CHILD_TC005 = "73625"; // SC001_TC005: Jan 1–20 Leave
    private static final String CHILD_TC006 = "73749"; // SC001_TC006: Jan 1–29 Leave
    private static final String CHILD_TC008_2 = "73755"; // SC008_TC002: Jan 5 (1-day Leave)
    private static final String CHILD_TC010_1 = "73787"; // SC010_TC001: Jan 1–Mar 31 exception
    private static final String CHILD_TC010_3 = "73792"; // SC010_TC003: Jan 1–Mar 31 exception boundary
    private static final String CHILD_TC010_4 = "73840"; // SC010_TC004: Jan 2–Feb 1 exception

    private static final String SERVICE_TYPE = "Child Pause";

    // Future-date checks on active children supplied by the user (2026-11-20); override with -D…
    private static final String FD_CHILD_PAUSE = System.getProperty("fdPauseChild", "73856");       // Jan 1–30, then 2nd pause within 60 days
    private static final String FD_CHILD_EXCEPTION = System.getProperty("fdExceptionChild", "73871"); // exception Jan 1–Mar 31
    private static final String FD_CHILD_LEAVE = System.getProperty("fdLeaveChild", "73929");         // Leave Jan 1–20
    private static final String FD_CHILD_TOMORROW = System.getProperty("fdTomorrowChild", "73936");   // pause from the calendar max date

    // Pause date constants (ISO format)
    // Future dates (moved on 2026-12-24: the From calendar allows only today - 21 → today + 30, so the Dec start dates had
    // expired). Move them again when they fall outside that window.
    private static final String JAN_01 = "2027-01-01";
    private static final String JAN_02 = "2027-01-02";
    private static final String JAN_05 = "2027-01-05";
    private static final String JAN_10 = "2027-01-10";
    private static final String JAN_15 = "2027-01-15";
    private static final String JAN_20 = "2027-01-20";
    private static final String JAN_29 = "2027-01-29";
    private static final String JAN_30 = "2027-01-30";   // Jan 1–30 = 30 days
    private static final String JAN_31 = "2027-01-31";
    private static final String FEB_01 = "2027-02-01";   // Jan 2–Feb 1 = 31 days
    private static final String FEB_13 = "2027-02-13";   // Jan 15–Feb 13 = 30 days
    private static final String FEB_14 = "2027-02-14";   // Jan 1–Feb 14 = 45 days
    private static final String MAR_31 = "2027-03-31";   // Jan 1–Mar 31 = 90 days
    private static final String APR_01 = "2027-04-01";   // Jan 1–Apr 1 = 91 days

    Regular_ServiceRequests serviceRequestPage;
    AccountStatementPage accountStatementPage;
    UserRightsPage userRightsPage;
    Navigations navigations;

    // ═══════════════════════════════════════════════
    // BEFORE CLASS — switch to Jaydeep Kar (Account Statement user)
    // ═══════════════════════════════════════════════
    @BeforeClass(alwaysRun = true)
    public void setUp() throws Exception {
        navigations = new Navigations(driver);
        userRightsPage = new UserRightsPage(driver);
        accountStatementPage = new AccountStatementPage(driver);
        serviceRequestPage = new Regular_ServiceRequests(driver);

        String user = getUserForScreen("Account Statement");
        Assert.assertFalse(user.isEmpty(),
                "❌ No user found for 'Account Statement' in Excel");

        navigations.goToUserRights();
        userRightsPage.switchUser(user);
        System.out.println("✅ Switched to: " + user);
        Thread.sleep(2000);
    }

    // ═══════════════════════════════════════════════
    // BEFORE METHOD — navigate to Account Statement
    // ═══════════════════════════════════════════════
    @BeforeMethod(alwaysRun = true)
    public void navigateToPage() throws InterruptedException {
        // Safety: dismiss any lingering JS alert before navigation
        try {
            driver.switchTo().alert().dismiss();
            System.out.println("▶ Lingering alert dismissed in @BeforeMethod");
        } catch (Exception ignored) {
        }

        // Safety: close service panel if still open (blocks menu click)
        try {
            serviceRequestPage.closeModalByJs();
            Thread.sleep(500);
        } catch (Exception ignored) {
        }

        Thread.sleep(2000);
        navigations.goToAccountStatement();
        System.out.println("▶ Ready: Account Statement");
    }

    // ═══════════════════════════════════════════════
    // AFTER METHOD — close modal/panel
    // ═══════════════════════════════════════════════
    @AfterMethod(alwaysRun = true)
    public void closeAfterTest() {
        // Step 1: Dismiss any open JS alert first
        try {
            driver.switchTo().alert().dismiss();
            System.out.println("▶ Alert dismissed in @AfterMethod");
        } catch (Exception ignored) {
        }

        // Step 2: Close the inline service panel
        try {
            serviceRequestPage.closeModalByJs();
        } catch (Exception ignored) {
        }

        // Step 3: Wait for panel to fully close
        try {
            Thread.sleep(1000);
        } catch (Exception ignored) {
        }
    }

    // ═══════════════════════════════════════════════
    // HELPER — switch to a named user mid-test
    // Kept for reusability in future service request tests.
    // ═══════════════════════════════════════════════
    private void switchToUser(String userName) throws InterruptedException {
        System.out.println("▶ Switching to user: " + userName);

        try {
            driver.switchTo().alert().dismiss();
        } catch (Exception ignored) {
        }

        try {
            serviceRequestPage.closeModalByJs();
            Thread.sleep(300);
        } catch (Exception ignored) {
        }

        try {
            org.openqa.selenium.WebElement profileIcon =
                    new org.openqa.selenium.support.ui.WebDriverWait(
                            driver, java.time.Duration.ofSeconds(5))
                            .until(org.openqa.selenium.support.ui.ExpectedConditions
                                    .elementToBeClickable(org.openqa.selenium.By.xpath(
                                            "//a[contains(@class,'dropdown-toggle') and .//i[contains(@class,'icon-user')]]")));
            ((JavascriptExecutor) driver).executeScript("arguments[0].click();", profileIcon);
            Thread.sleep(500);

            org.openqa.selenium.WebElement backToMain =
                    new org.openqa.selenium.support.ui.WebDriverWait(
                            driver, java.time.Duration.ofSeconds(5))
                            .until(org.openqa.selenium.support.ui.ExpectedConditions
                                    .elementToBeClickable(org.openqa.selenium.By.xpath(
                                            "//a[.//i[contains(@class,'icon-exit2')]]")));
            ((JavascriptExecutor) driver).executeScript("arguments[0].click();", backToMain);
            System.out.println("✅ Back to Main User clicked — returning to Rakesh");
            Thread.sleep(2000);
            acknowledgePolicyNotificationIfPresent();
            closeNotificationDropdownIfOpen();
        } catch (Exception e) {
            System.out.println("▶ Already on main user — skipping Back to Main User");
        }

        navigations.goToUserRights();
        userRightsPage.switchUser(userName);
        System.out.println("✅ Switched to: " + userName);
        Thread.sleep(2000);

        acknowledgePolicyNotificationIfPresent();
        closeNotificationDropdownIfOpen();

        navigations.goToAccountStatement();
        System.out.println("▶ Ready: Account Statement (as " + userName + ")");
    }

    // ═══════════════════════════════════════════════
    // HELPER — open service request panel for a child
    //          and select Child Pause type
    // ═══════════════════════════════════════════════
    private void openPauseForm(String childId) throws InterruptedException {
        accountStatementPage.generateAccountStatement(childId);
        Assert.assertTrue(accountStatementPage.isAccountSummaryVisible(),
                "❌ Account summary not visible for child: " + childId);
        serviceRequestPage.clickServiceRequestLink();
        Assert.assertTrue(serviceRequestPage.isModalVisible(),
                "❌ Service Request panel did not open");
        serviceRequestPage.selectServiceType(SERVICE_TYPE);
        Assert.assertTrue(serviceRequestPage.isPauseFormVisible(),
                "❌ Child Pause form did not load");
    }

    // ═══════════════════════════════════════════════
    // SC001_TC001 — 30-day same-month pause allowed
    // Data: From Jan 1 | To Jan 30 | Reason: Medical
    // ═══════════════════════════════════════════════
    @Test(priority = 1,
            description = "SC001_TC001 — 30-day same-month pause accepted")
    public void sc001_tc001_valid30DaySameMonthPause()
            throws InterruptedException {
        Reporter.log("▶ SC001_TC001 — 30-day same-month pause", true);

        openPauseForm(CHILD_TC001);
        serviceRequestPage.setPauseFromDate(JAN_01);
        serviceRequestPage.setPauseToDate(JAN_30);
        serviceRequestPage.enterPauseReason("Medical");
        serviceRequestPage.submitPause();

        Assert.assertTrue(serviceRequestPage.isAlertPresent(),
                "❌ Confirmation popup not shown");
        String alertText = serviceRequestPage.getAlertText();
        Reporter.log("   Alert: " + alertText, true);
        serviceRequestPage.acceptAlert();

        String msg = serviceRequestPage.getResponseMessage();
        Reporter.log("   Response: " + msg, true);
        Assert.assertTrue(
                msg.toLowerCase().contains("success") ||
                        msg.toLowerCase().contains("submitted"),
                "❌ Expected success toast. Got: " + msg);

        Reporter.log("✅ SC001_TC001 PASSED", true);
    }

    // ═══════════════════════════════════════════════
    // SC001_TC002 — 31-day full calendar month allowed (Jan 1–31)
    // ═══════════════════════════════════════════════
    @Test(priority = 2,
            description = "SC001_TC002 — 31-day full January pause accepted")
    public void sc001_tc002_valid31DayFullMonthMay()
            throws InterruptedException {
        Reporter.log("▶ SC001_TC002 — 31-day full January pause", true);

        openPauseForm(CHILD_TC002);
        serviceRequestPage.setPauseFromDate(JAN_01);
        serviceRequestPage.setPauseToDate(JAN_31);
        serviceRequestPage.enterPauseReason("Medical");
        serviceRequestPage.submitPause();

        Assert.assertTrue(serviceRequestPage.isAlertPresent(),
                "❌ Confirmation popup not shown");
        serviceRequestPage.acceptAlert();

        String msg = serviceRequestPage.getResponseMessage();
        Reporter.log("   Response: " + msg, true);
        Assert.assertTrue(
                msg.toLowerCase().contains("success") ||
                        msg.toLowerCase().contains("submitted"),
                "❌ Expected success. Got: " + msg);

        Reporter.log("✅ SC001_TC002 PASSED", true);
    }

    // ═══════════════════════════════════════════════
    // SC001_TC003 — 31-day pause NOT starting on 1st is BLOCKED
    // Data: Jan 2 – Feb 1 (31 days, invalid)
    // ═══════════════════════════════════════════════
    @Test(priority = 3,
            description = "SC001_TC003 — 31-day pause not from 1st is rejected")
    public void sc001_tc003_invalid31DayNotFromFirst()
            throws InterruptedException {
        Reporter.log("▶ SC001_TC003 — 31-day pause Jan 2–Feb 1 blocked", true);

        openPauseForm(REGULAR_CHILD_ID);
        serviceRequestPage.setPauseFromDate(JAN_02);
        serviceRequestPage.setPauseToDate(FEB_01);
        serviceRequestPage.enterPauseReason("Medical");
        serviceRequestPage.submitPause();

        if (serviceRequestPage.isAlertPresent()) {
            String alertText = serviceRequestPage.getAlertText();
            Reporter.log("   Alert: " + alertText, true);
            serviceRequestPage.dismissAlert();
        }

        String msg = serviceRequestPage.getResponseMessage();
        Reporter.log("   Response: " + msg, true);
        Assert.assertFalse(
                msg.toLowerCase().contains("success"),
                "❌ 31-day non-1st pause should be blocked, but got success");

        Reporter.log("✅ SC001_TC003 PASSED — request blocked as expected", true);
    }

    // ═══════════════════════════════════════════════
    // SC001_TC004 — Two-month 30-day pause allowed
    // Data: Jan 15 – Feb 13
    // ═══════════════════════════════════════════════
    @Test(priority = 4,
            description = "SC001_TC004 — Two-month 30-day pause accepted")
    public void sc001_tc004_twoMonth30DayPause()
            throws InterruptedException {
        Reporter.log("▶ SC001_TC004 — Two-month pause Jan 15–Feb 13", true);

        openPauseForm(CHILD_TC004);
        serviceRequestPage.setPauseFromDate(JAN_15);
        serviceRequestPage.setPauseToDate(FEB_13);
        serviceRequestPage.enterPauseReason("Medical");
        serviceRequestPage.submitPause();

        Assert.assertTrue(serviceRequestPage.isAlertPresent(),
                "❌ Confirmation popup not shown");
        serviceRequestPage.acceptAlert();

        String msg = serviceRequestPage.getResponseMessage();
        Reporter.log("   Response: " + msg, true);
        Assert.assertTrue(
                msg.toLowerCase().contains("success") ||
                        msg.toLowerCase().contains("submitted"),
                "❌ Expected success. Got: " + msg);

        Reporter.log("✅ SC001_TC004 PASSED", true);
    }

    // ═══════════════════════════════════════════════
    // SC001_TC005 — Under 30 days treated as Leave
    // Data: Jan 1 – Jan 20 (20 days)
    // ═══════════════════════════════════════════════
    @Test(priority = 5,
            description = "SC001_TC005 — 20-day pause treated as Leave, submits")
    public void sc001_tc005_under30DayTreatedAsLeave()
            throws InterruptedException {
        Reporter.log("▶ SC001_TC005 — 20-day pause (Leave), no 60-day rule", true);

        openPauseForm(CHILD_TC005);
        serviceRequestPage.setPauseFromDate(JAN_01);
        serviceRequestPage.setPauseToDate(JAN_20);
        serviceRequestPage.enterPauseReason("Leave");
        serviceRequestPage.submitPause();

        Assert.assertTrue(serviceRequestPage.isAlertPresent(),
                "❌ Confirmation popup not shown");
        serviceRequestPage.acceptAlert();

        String msg = serviceRequestPage.getResponseMessage();
        Reporter.log("   Response: " + msg, true);
        Assert.assertTrue(
                msg.toLowerCase().contains("success") ||
                        msg.toLowerCase().contains("submitted"),
                "❌ Expected submission. Got: " + msg);

        Reporter.log("✅ SC001_TC005 PASSED — 20-day leave submitted", true);
        Reporter.log("   ℹ Backend: no 50% discount expected (leave, not pause)", true);
    }

    // ═══════════════════════════════════════════════
    // SC001_TC006 — Exactly 29 days is a Leave
    // Data: Jan 1 – Jan 29
    // ═══════════════════════════════════════════════
    @Test(priority = 6,
            description = "SC001_TC006 — 29-day boundary treated as Leave")
    public void sc001_tc006_exactly29DayLeave()
            throws InterruptedException {
        Reporter.log("▶ SC001_TC006 — 29-day pause (Leave boundary)", true);

        openPauseForm(CHILD_TC006);
        serviceRequestPage.setPauseFromDate(JAN_01);
        serviceRequestPage.setPauseToDate(JAN_29);
        serviceRequestPage.enterPauseReason("Leave");
        serviceRequestPage.submitPause();

        Assert.assertTrue(serviceRequestPage.isAlertPresent(),
                "❌ Confirmation popup not shown");
        serviceRequestPage.acceptAlert();

        String msg = serviceRequestPage.getResponseMessage();
        Reporter.log("   Response: " + msg, true);
        Assert.assertTrue(
                msg.toLowerCase().contains("success") ||
                        msg.toLowerCase().contains("submitted"),
                "❌ Expected submission. Got: " + msg);

        Reporter.log("✅ SC001_TC006 PASSED — 29-day leave submitted", true);
        Reporter.log("   ℹ Backend: no discount expected (< 30 days)", true);
    }

    // ═══════════════════════════════════════════════
    // SC001_TC007 — 60-day rule: pause blocked within 60 days of last pause
    // Data: Child 67336 (pause Dec 1–30), Jan 1 – Jan 30
    // ═══════════════════════════════════════════════
    @Test(priority = 7,
            description = "SC001_TC007 — Pause blocked within 60 days of previous pause")
    public void sc001_tc007_60DayRuleBlocked()
            throws InterruptedException {
        Reporter.log("▶ SC001_TC007 — 60-day rule: pause within 60 days blocked", true);

        openPauseForm(CHILD_60DAY_RULE);
        serviceRequestPage.setPauseFromDate(JAN_01);
        serviceRequestPage.setPauseToDate(JAN_30);
        serviceRequestPage.enterPauseReason("Medical");
        serviceRequestPage.submitPause();

        if (serviceRequestPage.isAlertPresent()) {
            String alertText = serviceRequestPage.getAlertText();
            Reporter.log("   Alert: " + alertText, true);
            serviceRequestPage.dismissAlert();
        }

        String msg = serviceRequestPage.getResponseMessage();
        Reporter.log("   Response: " + msg, true);
        Assert.assertFalse(
                msg.toLowerCase().contains("success"),
                "❌ Pause within 60-day rule should be blocked. Got: " + msg);

        Reporter.log("✅ SC001_TC007 PASSED — 60-day rule blocked the request", true);
    }

    // ═══════════════════════════════════════════════
    // SC008_TC001 — End date before start date: validation error
    // Data: From Jan 15 | To Jan 10
    // ═══════════════════════════════════════════════
    @Test(priority = 7,
            description = "SC008_TC001 — End before start shows validation error")
    public void sc008_tc001_endDateBeforeStart()
            throws InterruptedException {
        Reporter.log("▶ SC008_TC001 — End date before start date", true);

        openPauseForm(REGULAR_CHILD_ID);
        serviceRequestPage.setPauseFromDate(JAN_15);
        serviceRequestPage.setPauseToDate(JAN_10);
        serviceRequestPage.enterPauseReason("Medical");
        serviceRequestPage.submitPause();

        // App may show confirmation popup even for invalid date range — dismiss it without asserting
        if (serviceRequestPage.isAlertPresent()) {
            String alertText = serviceRequestPage.getAlertText();
            Reporter.log("   Alert: " + alertText, true);
            serviceRequestPage.dismissAlert();
        }

        String msg = serviceRequestPage.getResponseMessage();
        Reporter.log("   Response: " + msg, true);
        Assert.assertFalse(
                msg.toLowerCase().contains("success"),
                "❌ Invalid date range should not succeed. Got: " + msg);

        Reporter.log("✅ SC008_TC001 PASSED — invalid range blocked", true);
    }

    // ═══════════════════════════════════════════════
    // SC008_TC002 — 1-day pause treated as Leave
    // Data: Jan 5 – Jan 5
    // ═══════════════════════════════════════════════
    @Test(priority = 8,
            description = "SC008_TC002 — 1-day pause treated as Leave, submits")
    public void sc008_tc002_oneDayPauseAsLeave()
            throws InterruptedException {
        Reporter.log("▶ SC008_TC002 — 1-day pause (Leave)", true);

        openPauseForm(CHILD_TC008_2);
        serviceRequestPage.setPauseFromDate(JAN_05);
        serviceRequestPage.setPauseToDate(JAN_05);
        serviceRequestPage.enterPauseReason("Leave");
        serviceRequestPage.submitPause();

        Assert.assertTrue(serviceRequestPage.isAlertPresent(),
                "❌ Confirmation popup not shown");
        serviceRequestPage.acceptAlert();

        String msg = serviceRequestPage.getResponseMessage();
        Reporter.log("   Response: " + msg, true);
        Assert.assertTrue(
                msg.toLowerCase().contains("success") ||
                        msg.toLowerCase().contains("submitted"),
                "❌ Expected submission. Got: " + msg);

        Reporter.log("✅ SC008_TC002 PASSED — 1-day leave submitted", true);
        Reporter.log("   ℹ Backend: no discount, no 60-day rule triggered", true);
    }

    // ═══════════════════════════════════════════════
    // SC008_TC003 — Cancel on confirmation popup: no request submitted
    // ═══════════════════════════════════════════════
    @Test(priority = 9,
            description = "SC008_TC003 — Cancel on popup: no submission")
    public void sc008_tc003_cancelOnConfirmationPopup()
            throws InterruptedException {
        Reporter.log("▶ SC008_TC003 — Cancel on confirmation popup", true);

        openPauseForm(REGULAR_CHILD_ID);
        serviceRequestPage.setPauseFromDate(JAN_01);
        serviceRequestPage.setPauseToDate(JAN_30);
        serviceRequestPage.enterPauseReason("Medical");
        serviceRequestPage.submitPause();

        Assert.assertTrue(serviceRequestPage.isAlertPresent(),
                "❌ Confirmation popup not shown");
        String alertText = serviceRequestPage.getAlertText();
        Reporter.log("   Alert: " + alertText, true);
        serviceRequestPage.dismissAlert();

        Assert.assertTrue(serviceRequestPage.isPauseFormVisible(),
                "❌ Pause form should still be visible after cancel");

        Reporter.log("✅ SC008_TC003 PASSED — cancel leaves form open, no submission", true);
    }

    // ═══════════════════════════════════════════════
    // SC008_TC004 — Reason field blank: mandatory validation
    // ═══════════════════════════════════════════════
    @Test(priority = 10,
            description = "SC008_TC004 — Blank reason blocked by validation")
    public void sc008_tc004_reasonBlankValidation()
            throws InterruptedException {
        Reporter.log("▶ SC008_TC004 — Reason field blank", true);

        openPauseForm(REGULAR_CHILD_ID);
        serviceRequestPage.setPauseFromDate(JAN_01);
        serviceRequestPage.setPauseToDate(JAN_30);
        // Intentionally leave reason blank
        serviceRequestPage.submitPause();

        if (serviceRequestPage.isAlertPresent()) {
            String alertText = serviceRequestPage.getAlertText();
            Reporter.log("   Alert: " + alertText, true);
            serviceRequestPage.dismissAlert();
            Assert.fail("❌ Confirmation popup shown despite blank reason");
        }

        String msg = serviceRequestPage.getResponseMessage();
        Reporter.log("   Response: " + msg, true);
        Assert.assertFalse(
                msg.toLowerCase().contains("success"),
                "❌ Blank reason should not succeed. Got: " + msg);

        Reporter.log("✅ SC008_TC004 PASSED — blank reason blocked", true);
    }

    // ═══════════════════════════════════════════════
    // SC009_TC001 — Exception UI: checkbox, Ticket ID, Comments visible
    // ═══════════════════════════════════════════════
    @Test(priority = 11,
            description = "SC009_TC001 — Exception Case checkbox and Ticket ID fields visible")
    public void sc009_tc001_exceptionUIFieldsVisible()
            throws InterruptedException {
        Reporter.log("▶ SC009_TC001 — Exception UI fields check", true);

        openPauseForm(REGULAR_CHILD_ID);

        Assert.assertTrue(serviceRequestPage.isExceptionCaseCheckboxVisible(),
                "❌ Exception Case checkbox not visible");

        // Ticket ID field is hidden by default; check Exception Case to reveal it
        serviceRequestPage.checkExceptionCase();

        Assert.assertTrue(serviceRequestPage.isTicketIdFieldVisible(),
                "❌ Ticket ID field not visible after checking Exception Case");
        Assert.assertTrue(serviceRequestPage.isTicketIdFieldEnabled(),
                "❌ Ticket ID field not enabled after checking Exception Case");

        Reporter.log("✅ SC009_TC001 PASSED", true);
        Reporter.log("   ✅ Exception Case checkbox visible", true);
        Reporter.log("   ✅ Ticket ID field visible and enabled after checking Exception Case", true);
    }

    // ═══════════════════════════════════════════════
    // SC009_TC004 — Ticket ID is mandatory when Exception Case is checked
    // ═══════════════════════════════════════════════
    @Test(priority = 12,
            description = "SC009_TC004 — Ticket ID mandatory when Exception checked")
    public void sc009_tc004_ticketIdMandatoryWhenExceptionChecked()
            throws InterruptedException {
        Reporter.log("▶ SC009_TC004 — Exception checked, Ticket ID blank", true);

        openPauseForm(REGULAR_CHILD_ID);
        serviceRequestPage.checkExceptionCase();

        Assert.assertTrue(serviceRequestPage.isTicketIdFieldEnabled(),
                "❌ Ticket ID field not enabled after checking exception");

        serviceRequestPage.setPauseFromDate(JAN_02);
        serviceRequestPage.setPauseToDate(JAN_02);
        serviceRequestPage.enterPauseReason("Medical");
        serviceRequestPage.submitPause();

        if (serviceRequestPage.isAlertPresent()) {
            String txt = serviceRequestPage.getAlertText();
            Reporter.log("   Alert: " + txt, true);
            serviceRequestPage.dismissAlert();
            Assert.fail("❌ Popup shown despite missing Ticket ID");
        }

        String msg = serviceRequestPage.getResponseMessage();
        Reporter.log("   Response: " + msg, true);
        Assert.assertFalse(
                msg.toLowerCase().contains("success"),
                "❌ Should be blocked without Ticket ID. Got: " + msg);

        Reporter.log("✅ SC009_TC004 PASSED — blank Ticket ID blocked", true);
    }

    // ═══════════════════════════════════════════════
    // SC010_TC001 — Exception 90-day pause allowed
    // Data: Jan 1 – Mar 31 (90 days), Exception checked, Ticket ID: TKT-001
    // ═══════════════════════════════════════════════
    @Test(priority = 13,
            description = "SC010_TC001 — Exception 90-day pause accepted")
    public void sc010_tc001_exception90DayPauseAllowed()
            throws InterruptedException {
        Reporter.log("▶ SC010_TC001 — Exception 90-day pause (Jan 1–Mar 31)", true);

        openPauseForm(CHILD_TC010_1);
        serviceRequestPage.checkExceptionCase();
        serviceRequestPage.enterTicketId("TKT-001");
        serviceRequestPage.setPauseFromDate(JAN_01);
        serviceRequestPage.setPauseToDate(MAR_31);
        serviceRequestPage.enterPauseReason("Medical");
        serviceRequestPage.submitPause();

        Assert.assertTrue(serviceRequestPage.isAlertPresent(),
                "❌ Confirmation popup not shown for 90-day exception pause");
        serviceRequestPage.acceptAlert();

        String msg = serviceRequestPage.getResponseMessage();
        Reporter.log("   Response: " + msg, true);
        Assert.assertTrue(
                msg.toLowerCase().contains("success") ||
                        msg.toLowerCase().contains("submitted"),
                "❌ Expected success for 90-day exception. Got: " + msg);

        Reporter.log("✅ SC010_TC001 PASSED — 90-day exception pause accepted", true);
        Reporter.log("   ℹ Backend: split into 3 × 30-day requests expected", true);
    }

    // ═══════════════════════════════════════════════
    // SC010_TC002 — Exception 91-day pause BLOCKED
    // Data: Jan 1 – Apr 1 (91 days)
    // ═══════════════════════════════════════════════
    @Test(priority = 14,
            description = "SC010_TC002 — Exception 91-day pause blocked")
    public void sc010_tc002_exception91DayBlocked()
            throws InterruptedException {
        Reporter.log("▶ SC010_TC002 — Exception 91-day pause (Jan 1–Apr 1) blocked", true);

        openPauseForm(REGULAR_CHILD_ID);
        serviceRequestPage.checkExceptionCase();
        serviceRequestPage.enterTicketId("TKT-002");
        serviceRequestPage.setPauseFromDate(JAN_01);
        serviceRequestPage.setPauseToDate(APR_01);
        serviceRequestPage.enterPauseReason("Medical");
        serviceRequestPage.submitPause();

        if (serviceRequestPage.isAlertPresent()) {
            String txt = serviceRequestPage.getAlertText();
            Reporter.log("   Alert: " + txt, true);
            serviceRequestPage.dismissAlert();
        }

        String msg = serviceRequestPage.getResponseMessage();
        Reporter.log("   Response: " + msg, true);
        Assert.assertFalse(
                msg.toLowerCase().contains("success"),
                "❌ 91-day exception pause should be blocked. Got: " + msg);

        Reporter.log("✅ SC010_TC002 PASSED — 91-day blocked", true);
    }

    // ═══════════════════════════════════════════════
    // SC010_TC003 — Exception exactly 90-day boundary accepted
    // Data: Jan 1 – Mar 31 (90 days)
    // ═══════════════════════════════════════════════
    @Test(priority = 15,
            description = "SC010_TC003 — Exception 90-day boundary accepted")
    public void sc010_tc003_exception90DayBoundary()
            throws InterruptedException {
        Reporter.log("▶ SC010_TC003 — 90-day boundary (Jan 1–Mar 31)", true);

        openPauseForm(CHILD_TC010_3);
        serviceRequestPage.checkExceptionCase();
        serviceRequestPage.enterTicketId("TKT-003");
        serviceRequestPage.setPauseFromDate(JAN_01);
        serviceRequestPage.setPauseToDate(MAR_31);
        serviceRequestPage.enterPauseReason("Medical");
        serviceRequestPage.submitPause();

        Assert.assertTrue(serviceRequestPage.isAlertPresent(),
                "❌ Confirmation popup not shown for 90-day boundary");
        serviceRequestPage.acceptAlert();

        String msg = serviceRequestPage.getResponseMessage();
        Reporter.log("   Response: " + msg, true);
        Assert.assertTrue(
                msg.toLowerCase().contains("success") ||
                        msg.toLowerCase().contains("submitted"),
                "❌ Expected success at 90-day boundary. Got: " + msg);

        Reporter.log("✅ SC010_TC003 PASSED — 90-day boundary accepted", true);
    }

    // ═══════════════════════════════════════════════
    // SC010_TC004 — Exception 31-day pause accepted
    // Data: Jan 2 – Feb 1 (31 days), Exception checked
    // ═══════════════════════════════════════════════
    @Test(priority = 16,
            description = "SC010_TC004 — Exception 31-day pause accepted")
    public void sc010_tc004_exception31DayAccepted()
            throws InterruptedException {
        Reporter.log("▶ SC010_TC004 — Exception 31-day pause (Jan 2–Feb 1)", true);

        openPauseForm(CHILD_TC010_4);
        serviceRequestPage.checkExceptionCase();
        serviceRequestPage.enterTicketId("TKT-004");
        serviceRequestPage.setPauseFromDate(JAN_02);
        serviceRequestPage.setPauseToDate(FEB_01);
        serviceRequestPage.enterPauseReason("Medical");
        serviceRequestPage.submitPause();

        Assert.assertTrue(serviceRequestPage.isAlertPresent(),
                "❌ Confirmation popup not shown for 31-day exception pause");
        serviceRequestPage.acceptAlert();

        String msg = serviceRequestPage.getResponseMessage();
        Reporter.log("   Response: " + msg, true);
        Assert.assertTrue(
                msg.toLowerCase().contains("success") ||
                        msg.toLowerCase().contains("submitted"),
                "❌ Expected success for 31-day exception. Got: " + msg);

        Reporter.log("✅ SC010_TC004 PASSED — 31-day exception accepted", true);
    }

    // ═══════════════════════════════════════════════
    // SC014_TC001 — Exception checked but Ticket ID blank: blocked
    // ═══════════════════════════════════════════════
    @Test(priority = 17,
            description = "SC014_TC001 — Exception checked, Ticket ID blank: blocked")
    public void sc014_tc001_exceptionCheckedTicketIdBlank()
            throws InterruptedException {
        Reporter.log("▶ SC014_TC001 — Exception checked, Ticket ID blank", true);

        openPauseForm(REGULAR_CHILD_ID);
        serviceRequestPage.checkExceptionCase();
        serviceRequestPage.setPauseFromDate(JAN_01);
        serviceRequestPage.setPauseToDate(FEB_14);
        serviceRequestPage.enterPauseReason("Medical");
        serviceRequestPage.submitPause();

        if (serviceRequestPage.isAlertPresent()) {
            String txt = serviceRequestPage.getAlertText();
            Reporter.log("   Alert: " + txt, true);
            serviceRequestPage.dismissAlert();
            Assert.fail("❌ Popup shown despite missing Ticket ID");
        }

        String msg = serviceRequestPage.getResponseMessage();
        Reporter.log("   Response: " + msg, true);
        Assert.assertFalse(
                msg.toLowerCase().contains("success"),
                "❌ Should be blocked. Got: " + msg);

        Reporter.log("✅ SC014_TC001 PASSED — missing Ticket ID blocked", true);
    }

    // ═══════════════════════════════════════════════
    // SC014_TC002 — No exception flag, 45 days: standard rule blocks
    // ═══════════════════════════════════════════════
    @Test(priority = 18,
            description = "SC014_TC002 — No exception flag, 45-day pause blocked")
    public void sc014_tc002_noExceptionFlag45DaysBlocked()
            throws InterruptedException {
        Reporter.log("▶ SC014_TC002 — Standard 45-day pause (no exception) blocked", true);

        openPauseForm(REGULAR_CHILD_ID);
        serviceRequestPage.setPauseFromDate(JAN_01);
        serviceRequestPage.setPauseToDate(FEB_14);
        serviceRequestPage.enterPauseReason("Medical");
        serviceRequestPage.submitPause();

        if (serviceRequestPage.isAlertPresent()) {
            String txt = serviceRequestPage.getAlertText();
            Reporter.log("   Alert: " + txt, true);
            serviceRequestPage.dismissAlert();
        }

        String msg = serviceRequestPage.getResponseMessage();
        Reporter.log("   Response: " + msg, true);
        Assert.assertFalse(
                msg.toLowerCase().contains("success"),
                "❌ 45-day standard pause should be blocked. Got: " + msg);

        Reporter.log("✅ SC014_TC002 PASSED — 45-day non-exception blocked", true);
    }

    // ═══════════════════════════════════════════════
    // SC014_TC003 — Exception with invalid date range (end before start)
    // ═══════════════════════════════════════════════
    @Test(priority = 19,
            description = "SC014_TC003 — Exception pause with 0/negative days blocked")
    public void sc014_tc003_exceptionInvalidDateRange()
            throws InterruptedException {
        Reporter.log("▶ SC014_TC003 — Exception with end < start", true);

        openPauseForm(REGULAR_CHILD_ID);
        serviceRequestPage.checkExceptionCase();
        serviceRequestPage.enterTicketId("TKT-009");
        serviceRequestPage.setPauseFromDate(JAN_15);
        serviceRequestPage.setPauseToDate(JAN_10);
        serviceRequestPage.enterPauseReason("Medical");
        serviceRequestPage.submitPause();

        if (serviceRequestPage.isAlertPresent()) {
            String txt = serviceRequestPage.getAlertText();
            Reporter.log("   Alert: " + txt, true);
            serviceRequestPage.dismissAlert();
        }

        String msg = serviceRequestPage.getResponseMessage();
        Reporter.log("   Response: " + msg, true);
        Assert.assertFalse(
                msg.toLowerCase().contains("success"),
                "❌ Invalid date range should be blocked. Got: " + msg);

        Reporter.log("✅ SC014_TC003 PASSED — invalid range blocked", true);
    }

    // ═══════════════════════════════════════════════
    // SC014_TC005 — Cancel on exception popup: no request submitted
    // ═══════════════════════════════════════════════
    @Test(priority = 20,
            description = "SC014_TC005 — Cancel exception popup: no submission")
    public void sc014_tc005_cancelOnExceptionPopup()
            throws InterruptedException {
        Reporter.log("▶ SC014_TC005 — Cancel on exception confirmation popup", true);

        openPauseForm(REGULAR_CHILD_ID);
        serviceRequestPage.checkExceptionCase();
        serviceRequestPage.enterTicketId("TKT-011");
        serviceRequestPage.setPauseFromDate(JAN_01);
        serviceRequestPage.setPauseToDate(MAR_31);
        serviceRequestPage.enterPauseReason("Medical");
        serviceRequestPage.submitPause();

        Assert.assertTrue(serviceRequestPage.isAlertPresent(),
                "❌ Confirmation popup not shown");
        String alertText = serviceRequestPage.getAlertText();
        Reporter.log("   Alert: " + alertText, true);
        serviceRequestPage.dismissAlert();

        Assert.assertTrue(serviceRequestPage.isPauseFormVisible(),
                "❌ Form should still be visible after cancel");

        Reporter.log("✅ SC014_TC005 PASSED — cancel leaves form open, no submission", true);
    }

    // ═══════════════════════════════════════════════
    // FUTURE-DATE PAUSE REQUESTS (user, 2026-11-20) — active children 73856, 73871, 73929, 73936 (2026-12-24)
    // ═══════════════════════════════════════════════

    private String submitPauseRequest(String childId, String from, String to, String ticketId) throws InterruptedException {
        openPauseForm(childId);
        if (ticketId != null) {
            serviceRequestPage.checkExceptionCase();
            serviceRequestPage.enterTicketId(ticketId);
        }
        serviceRequestPage.setPauseFromDate(from);
        serviceRequestPage.setPauseToDate(to);
        serviceRequestPage.enterPauseReason("Medical — QA future-date check");
        serviceRequestPage.submitPause();
        Assert.assertTrue(serviceRequestPage.isAlertPresent(), "❌ Confirmation popup not shown");
        Reporter.log("   Alert: " + serviceRequestPage.getAlertText(), true);
        serviceRequestPage.acceptAlert();
        String msg = serviceRequestPage.getResponseMessage();
        Reporter.log("   " + childId + " " + from + " → " + to + (ticketId != null ? " (exception " + ticketId + ")" : "") + " → " + msg, true);
        return msg;
    }

    private static String gridDate(String iso) {   // 2026-12-01 → "Dec 1, 2026" (Recent Customer Requests format)
        java.time.LocalDate d = java.time.LocalDate.parse(iso);
        return d.format(java.time.format.DateTimeFormatter.ofPattern("MMM d, yyyy", java.util.Locale.ENGLISH));
    }

    /** Headers + text of the child's newest Pause row on Recent Customer Requests ("" if none). */
    private String pauseRowOnCustomerRequests(String childId) throws InterruptedException {
        serviceRequestPage.closeModalByJs();
        RecentCustomerRequestsPage requests = new RecentCustomerRequestsPage(driver);
        requests.navigateByChildId(childId);
        Thread.sleep(2000);
        java.util.List<org.openqa.selenium.WebElement> headers = driver.findElements(
                org.openqa.selenium.By.xpath("//table[contains(@class,'dataTable')]/thead/tr/th"));
        StringBuilder h = new StringBuilder();
        for (org.openqa.selenium.WebElement th : headers) h.append(th.getText().trim()).append(" | ");
        for (org.openqa.selenium.WebElement tr : driver.findElements(
                org.openqa.selenium.By.xpath("//table[contains(@class,'dataTable')]/tbody/tr"))) {
            String t = tr.getText().replaceAll("\\s+", " ").trim();
            if (t.toLowerCase().contains("pause") || t.toLowerCase().contains("leave")) {
                Reporter.log("   Grid headers: " + h, true);
                Reporter.log("   Grid row: " + t, true);
                return t;
            }
        }
        Reporter.log("   No Pause row for " + childId + " — headers: " + h, true);
        return "";
    }

    private void assertSuccess(String msg) {
        Assert.assertTrue(msg.toLowerCase().contains("success") || msg.toLowerCase().contains("submitted"),
                "❌ Expected success. Got: " + msg);
    }

    @Test(priority = 21, description = "SC015_TC001 — Future pause (Jan 1–30) saved and listed on Customer Requests as Pending with its dates")
    public void sc015_tc001_futurePauseListedPending() throws InterruptedException {
        Reporter.log("▶ SC015_TC001 — future pause " + FD_CHILD_PAUSE, true);
        assertSuccess(submitPauseRequest(FD_CHILD_PAUSE, JAN_01, JAN_30, null));
        String row = pauseRowOnCustomerRequests(FD_CHILD_PAUSE);
        Assert.assertFalse(row.isEmpty(), "❌ Pause request not listed on Customer Requests");
        Assert.assertTrue(row.contains("Pending"), "❌ Status should be Pending: " + row);
        Assert.assertTrue(row.contains(gridDate(JAN_01)) || row.contains(gridDate(JAN_30)),
                "❌ Pause dates (" + gridDate(JAN_01) + " / " + gridDate(JAN_30) + ") not shown: " + row);
        Reporter.log("✅ SC015_TC001 PASSED", true);
    }

    @Test(priority = 22, dependsOnMethods = "sc015_tc001_futurePauseListedPending",
            description = "SC015_TC002 — Second pause within 60 days of the previous pause is blocked")
    public void sc015_tc002_secondPauseWithin60DaysBlocked() throws InterruptedException {
        Reporter.log("▶ SC015_TC002 — second pause within 60 days, " + FD_CHILD_PAUSE, true);
        navigations.goToAccountStatement();
        String msg = submitPauseRequest(FD_CHILD_PAUSE, JAN_15, "2027-01-30", null);
        Assert.assertFalse(msg.toLowerCase().contains("success"), "❌ Second pause within 60 days was accepted: " + msg);
        Assert.assertFalse(msg.isEmpty(), "❌ No message shown");
        Reporter.log("✅ SC015_TC002 PASSED — blocked with: " + msg, true);
    }

    @Test(priority = 23, description = "SC015_TC003 — Future exception pause (90 days, Jan 1–Mar 31) saved and listed")
    public void sc015_tc003_futureExceptionPauseListed() throws InterruptedException {
        Reporter.log("▶ SC015_TC003 — future exception pause " + FD_CHILD_EXCEPTION, true);
        assertSuccess(submitPauseRequest(FD_CHILD_EXCEPTION, JAN_01, MAR_31, "TKT-QA-" + FD_CHILD_EXCEPTION));
        String row = pauseRowOnCustomerRequests(FD_CHILD_EXCEPTION);
        Assert.assertFalse(row.isEmpty(), "❌ Exception pause not listed on Customer Requests");
        Assert.assertTrue(row.contains("Pending"), "❌ Status should be Pending: " + row);
        Reporter.log("✅ SC015_TC003 PASSED", true);
    }

    @Test(priority = 24, description = "SC015_TC004 — Future Leave (Jan 1–20, under 30 days) saved and listed")
    public void sc015_tc004_futureLeaveListed() throws InterruptedException {
        Reporter.log("▶ SC015_TC004 — future leave " + FD_CHILD_LEAVE, true);
        assertSuccess(submitPauseRequest(FD_CHILD_LEAVE, JAN_01, JAN_20, null));
        String row = pauseRowOnCustomerRequests(FD_CHILD_LEAVE);
        Assert.assertFalse(row.isEmpty(), "❌ Leave request not listed on Customer Requests");
        Assert.assertTrue(row.contains("Pending"), "❌ Status should be Pending: " + row);
        Reporter.log("✅ SC015_TC004 PASSED", true);
    }

    @Test(priority = 25, description = "SC015_TC005 — Pause starting on the calendar's last selectable From date is accepted")
    public void sc015_tc005_pauseOnCalendarMaxDateAccepted() throws InterruptedException {
        Reporter.log("▶ SC015_TC005 — From = calendar max, child " + FD_CHILD_TOMORROW, true);
        openPauseForm(FD_CHILD_TOMORROW);
        String max = serviceRequestPage.getPauseFromDateLimit("max");
        Assert.assertFalse(max.isEmpty(), "❌ From-date calendar has no max");
        java.time.LocalDate from = java.time.LocalDate.parse(max);
        Reporter.log("   Calendar max (today + " + java.time.temporal.ChronoUnit.DAYS.between(java.time.LocalDate.now(), from) + "): " + max, true);
        serviceRequestPage.closeModalByJs();
        navigations.goToAccountStatement();
        String msg = submitPauseRequest(FD_CHILD_TOMORROW, max, from.plusDays(29).toString(), null);
        assertSuccess(msg);
        String row = pauseRowOnCustomerRequests(FD_CHILD_TOMORROW);
        Assert.assertTrue(row.contains("Pending"), "❌ Status should be Pending: " + row);
        Reporter.log("✅ SC015_TC005 PASSED — pause from " + max + " accepted", true);
    }

    // ═══════════════════════════════════════════════
    // SC015_TC006 — Production bug fix (user, 2026-11-20): an agent with Override_Customer_Request_Policies
    // (Jaydeep Kar, via his role) must be able to pick a Child Pause From date up to 30 days in the future
    // in the calendar. Before the fix the calendar allowed only 9 days.
    // ═══════════════════════════════════════════════
    @Test(priority = 26, description = "SC015_TC006 — Override agent: Child Pause calendar allows From date up to today + 30 days")
    public void sc015_tc006_overrideAgentCalendarAllows30DaysFuture() throws InterruptedException {
        java.time.LocalDate today = java.time.LocalDate.now();
        String child = System.getProperty("fdCalendarChild", FD_CHILD_PAUSE);
        Reporter.log("▶ SC015_TC006 — calendar future limit, child " + child + ", today " + today, true);
        openPauseForm(child);
        String min = serviceRequestPage.getPauseFromDateLimit("min");
        String max = serviceRequestPage.getPauseFromDateLimit("max");
        Reporter.log("   From-date picker: min " + min + " | max " + max
                + " (max = today + " + (max.isEmpty() ? "?" : java.time.temporal.ChronoUnit.DAYS.between(today, java.time.LocalDate.parse(max))) + " days)", true);
        String day30 = today.plusDays(30).toString(), day31 = today.plusDays(31).toString();
        boolean can30 = serviceRequestPage.isPauseFromDateSelectable(day30);
        boolean can31 = serviceRequestPage.isPauseFromDateSelectable(day31);
        Reporter.log("   " + day30 + " (today+30) selectable: " + can30 + " | " + day31 + " (today+31) selectable: " + can31, true);
        Assert.assertTrue(can30, "❌ Calendar does not allow today + 30 (" + day30 + "); max is " + max + " — the 30-day fix is not applied");
        Assert.assertEquals(max, day30, "❌ Calendar max should be today + 30");
        Assert.assertFalse(can31, "❌ Calendar allows beyond 30 days (" + day31 + ")");
        Reporter.log("✅ SC015_TC006 PASSED — From date selectable up to " + day30, true);
    }

    // ═══════════════════════════════════════════════
    // SC016_TC001 — Bug fix (2026-12-24): a full-month pause that was early-resumed cannot be extended again, and the
    // rejected extension must leave the request unchanged (it used to save the new end date, type and pause days).
    // Data: approved Nov 1–30 pauses already converted to Leaves by an Early Resume. Reusable while the fix holds,
    // because nothing is saved. Override: -DextendRejectData=<child>:<request id>:<pause end yyyy-MM-dd>[,...]
    // ═══════════════════════════════════════════════
    @org.testng.annotations.DataProvider(name = "earlyResumedPauses")
    public Object[][] earlyResumedPauses() {
        return java.util.Arrays.stream(System.getProperty("extendRejectData",
                        "63215:172113:2026-11-30,66997:170311:2026-11-30").split(","))
                .map(r -> (Object[]) r.trim().split(":")).toArray(Object[][]::new);
    }

    @Test(priority = 27, dataProvider = "earlyResumedPauses",
            description = "SC016_TC001 — Rejected Extend Pause after an Early Resume leaves the request unchanged")
    public void sc016_tc001_rejectedExtendAfterEarlyResumeKeepsRequest(String childId, String requestId, String pauseEnd)
            throws InterruptedException {
        Reporter.log("▶ SC016_TC001 — child " + childId + ", request " + requestId + ", extend to " + pauseEnd, true);
        RecentCustomerRequestsPage requests = new RecentCustomerRequestsPage(driver);

        String before = requests.getRequestRowText(childId, requestId);
        Reporter.log("   Before: " + before, true);
        Assert.assertTrue(before.contains("Leaves") && before.contains("Approved"),
                "❌ Test data: request should be an early-resumed pause (Leaves, Approved). Got: " + before);

        String msg = requests.extendPauseAndGetMessage(childId, requestId, pauseEnd);
        Reporter.log("   Message: " + msg, true);
        String after = requests.getRequestRowText(childId, requestId);   // reloads the page
        Reporter.log("   After : " + after, true);

        Assert.assertTrue(msg.contains("extending again is not allowed"), "❌ Extension was not rejected. Got: " + msg);
        Assert.assertEquals(after, before, "❌ Rejected extension changed the request");
        Reporter.log("✅ SC016_TC001 PASSED — request unchanged for child " + childId, true);
    }
}
