package testScripts.SupportTests.FinancialReports;

import org.testng.Assert;
import org.testng.Reporter;
import org.testng.SkipException;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;
import pages.Navigations;
import pages.Support.FinancialReports.FinancialReportPage;
import pages.Support.FinancialReports.UpfrontInvoicePage;
import utils.BaseTest;

import java.io.File;
import java.nio.file.Files;
import java.time.YearMonth;
import java.util.*;
import java.util.stream.Collectors;

// ═══════════════════════════════════════════════════════════════
// UPFRONT INVOICE (Support → Financial Reports → Upfront Invoice, /upfront_payment_invoice) — read-only report
// Test cases: TC_Financial_Report_Dec2026.xlsx, sheet TC_UpfrontInvoice (SC_001_TC_001–012), written from the live
// screen (03-Dec / 16-Dec-2026). Runs as Rakesh. Nothing is saved.
// The upfront payment feature has been removed from the application; the report only lists old data (user, 17-Dec-2026).
// Its findings are therefore logged, not failed: two rows for one invoice (Q23), download without Online Payment /
// Credit Adjustment (Q37), --Select-- month (Q35).
// Data month (few upfront invoices exist on UAT): -DupMonth=2026-01-01 (default), detail child -DupChild=64931 in
// -DupChildMonth=2026-04-01, two-row child -DupTwoRowChild=62545.
// ═══════════════════════════════════════════════════════════════
public class UpfrontInvoiceTest extends BaseTest {

    private static final List<String> COLUMNS = Arrays.asList("Child Id", "Child Name", "Child Status", "Program", "Enrollment Date",
            "Center Name", "Invoice Date", "Invoice Amount", "Online Payment", "Credit Adjustment", "Invoice Status",
            "Next Upfront Billing Date", "Upfront Discount", "Upfront Frequency");
    private final YearMonth lastMonth = YearMonth.now().minusMonths(1);
    private final String dataMonth = System.getProperty("upMonth", "2026-01-01");
    private final String childMonth = System.getProperty("upChildMonth", "2026-04-01");
    private final String child = System.getProperty("upChild", "64931");
    private final String twoRowChild = System.getProperty("upTwoRowChild", "62545");

    Navigations navigations;
    UpfrontInvoicePage page;

    @BeforeClass(alwaysRun = true)
    public void setUp() throws Exception {
        navigations = new Navigations(driver);
        acknowledgePolicyNotificationIfPresent();
        closeNotificationDropdownIfOpen();
    }

    @BeforeMethod(alwaysRun = true)
    public void openScreen() throws Exception {
        // Chrome 159 on UAT drops the session now and then (also during driver.get): relaunch + log in, retry once
        for (int attempt = 1; ; attempt++) {
            try {
                driver.getTitle();
                dismissAlertIfPresent();
                navigations.goToUpfrontInvoice();
                dismissAlertIfPresent();
                break;
            } catch (org.openqa.selenium.WebDriverException e) {
                if (attempt > 2) throw e;
                System.out.println("⚠ Browser session lost (" + e.getClass().getSimpleName() + ") — relaunching");
                try { driver.quit(); } catch (Exception ignored) { }
                openBrowser("chrome");
                setUp();
            }
        }
        page = new UpfrontInvoicePage(driver);
        Assert.assertTrue(page.isPageLoaded(), "❌ Upfront Invoice did not load");
    }

    @Test(priority = 1, description = "SC_001_TC_001 — Default view")
    public void sc001_tc001_defaultView() {
        Reporter.log("▶ SC_001_TC_001 — Default view", true);
        Assert.assertTrue(page.getMenuPaths().contains("Support > Financial Reports > Upfront Invoice"), "❌ Menu: " + page.getMenuPaths());
        Assert.assertEquals(page.getHeading(), "Upfront Payment Invoice", "❌ Heading");
        List<String> expected = new ArrayList<>(Collections.singletonList(""));
        for (YearMonth m = YearMonth.now(); !m.isBefore(YearMonth.of(2015, 4)); m = m.minusMonths(1)) expected.add(m.atDay(1).toString());
        Assert.assertEquals(page.getOptions(UpfrontInvoicePage.MONTH).get(0), "--Select--", "❌ First option");
        Assert.assertEquals(page.getOptionValues(UpfrontInvoicePage.MONTH), expected, "❌ Month options (current month back to Apr 2015)");
        Assert.assertEquals(page.getSelectedValue(UpfrontInvoicePage.MONTH), lastMonth.atDay(1).toString(), "❌ Default month = last month");
        Assert.assertEquals(page.getGoButtonText(), "Go", "❌ Go button");
        Assert.assertEquals(page.getHeaders(), COLUMNS, "❌ Columns");
        String dl = page.getDownloadAllLink();
        Reporter.log("   Download link: " + dl + " | length " + page.getPageLength() + " | " + page.getInfoText(), true);
        Assert.assertTrue(dl.startsWith("Download report for all records|") && dl.contains("func=downloadUpfrontPaymentInvoice&month=" + lastMonth.atDay(1)), "❌ Download link " + dl);
        Assert.assertTrue(page.getContentText().contains("Maximum 500 records are displayed on screen."), "❌ 500-record note");
        Assert.assertEquals(page.getPageLength(), 10, "❌ Page length");
        Assert.assertTrue(page.getInfoText().startsWith("Showing"), "❌ Info " + page.getInfoText());
        Reporter.log("✅ SC_001_TC_001 PASSED", true);
    }

    @Test(priority = 2, description = "SC_001_TC_002 — Month filter")
    public void sc001_tc002_monthFilter() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_002 — Month filter", true);
        for (String m : Arrays.asList(dataMonth, childMonth)) {
            page.go(m);
            List<Map<String, String>> rows = page.getRows(0);
            Reporter.log("   " + m + ": " + rows.size() + " rows " + rows.stream().map(r -> r.get("Child Id") + " " + r.get("Invoice Date")).collect(Collectors.toList()), true);
            Assert.assertEquals(page.getSelectedValue(UpfrontInvoicePage.MONTH), m, "❌ Month not kept");
            Assert.assertFalse(rows.isEmpty(), "❌ No rows for " + m);
            Assert.assertTrue(rows.stream().allMatch(r -> r.get("Invoice Date").startsWith(m.substring(0, 7))), "❌ Invoice dates outside " + m);
        }
        Reporter.log("✅ SC_001_TC_002 PASSED", true);
    }

    @Test(priority = 3, description = "SC_001_TC_003 — Month with no data")
    public void sc001_tc003_noData() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_003 — Month with no data", true);
        for (YearMonth m : Arrays.asList(YearMonth.now(), lastMonth, YearMonth.now().minusMonths(2))) {
            page.go(m.atDay(1).toString());
            if (page.getTotalCount() == 0) {
                Reporter.log("   " + m + ": " + page.getEmptyMessage() + " | " + page.getInfoText(), true);
                Assert.assertEquals(page.getEmptyMessage(), "No data available in table", "❌ Empty message");
                Reporter.log("✅ SC_001_TC_003 PASSED", true);
                return;
            }
        }
        throw new SkipException("The last three months all have upfront invoices");
    }

    @Test(priority = 4, description = "SC_001_TC_004 — Row details")
    public void sc001_tc004_rowDetails() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_004 — Row details", true);
        page.go(childMonth);
        Map<String, String> r = page.getRows(0).stream().filter(x -> x.get("Child Id").equals(child)).findFirst().orElse(null);
        Reporter.log("   " + child + ": " + r, true);
        Assert.assertNotNull(r, "❌ Child " + child + " not in " + childMonth);
        for (String c : Arrays.asList("Invoice Status", "Next Upfront Billing Date", "Upfront Discount", "Upfront Frequency"))
            Assert.assertFalse(r.get(c).isEmpty(), "❌ " + c + " empty");
        Assert.assertTrue(r.get("Next Upfront Billing Date").matches("\\d{4}-\\d{2}-\\d{2}"), "❌ Next Upfront Billing Date " + r.get("Next Upfront Billing Date"));
        Reporter.log("✅ SC_001_TC_004 PASSED (Account Statement comparison: manual)", true);
    }

    @Test(priority = 5, description = "SC_001_TC_005 — Two rows for one child")
    public void sc001_tc005_twoRowsOneChild() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_005 — Two rows for one child", true);
        page.go(dataMonth);
        List<Map<String, String>> rows = page.getRows(0).stream().filter(x -> x.get("Child Id").equals(twoRowChild)).collect(Collectors.toList());
        rows.forEach(x -> Reporter.log("   " + x, true));
        if (rows.isEmpty()) throw new SkipException("Child " + twoRowChild + " not in " + dataMonth);
        Set<String> invoices = rows.stream().map(x -> x.get("Invoice Date") + " " + x.get("Invoice Amount")).collect(Collectors.toSet());
        Reporter.log("   " + rows.size() + " row(s), " + invoices.size() + " distinct invoice(s) — QueryLogs Q23 (same invoice listed twice?)", true);
        if (rows.size() != invoices.size())
            Reporter.log("   ⚠ " + rows.size() + " rows for " + invoices.size() + " invoice(s) of child " + twoRowChild + " — not raised: upfront feature removed, old data", true);
        Reporter.log("✅ SC_001_TC_005 PASSED", true);
    }

    @Test(priority = 6, description = "SC_001_TC_006 — Search")
    public void sc001_tc006_search() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_006 — Search", true);
        page.go(dataMonth);
        Map<String, String> first = page.getRows(1).get(0);
        for (String key : Arrays.asList(first.get("Child Id"), first.get("Child Name"))) {
            page.search(key);
            Reporter.log("   '" + key + "' → " + page.getRowCount() + " rows", true);
            Assert.assertTrue(page.getRowCount() > 0, "❌ No rows for " + key);
            Assert.assertTrue(page.getRows(0).stream().allMatch(r -> r.values().stream().anyMatch(v -> v.contains(key))), "❌ Non-matching rows for " + key);
        }
        page.search("zzqq no such child");
        Assert.assertEquals(page.getEmptyMessage(), "No matching records found", "❌ No-match message");
        Reporter.log("✅ SC_001_TC_006 PASSED", true);
    }

    @Test(priority = 7, description = "SC_001_TC_007 — Sorting / pagination")
    public void sc001_tc007_sortingPagination() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_007 — Sorting / pagination", true);
        page.go(dataMonth);
        for (String h : Arrays.asList("Child Id", "Child Name", "Invoice Date")) {
            for (String dir : Arrays.asList("asc", "desc")) {
                String order = page.sortBy(h);
                if (!order.contains("\"" + dir + "\"")) order = page.sortBy(h);
                List<String> col = page.getRows(0).stream().map(r -> r.get(h)).collect(Collectors.toList());
                List<String> sorted = new ArrayList<>(col);
                Comparator<String> cmp = h.equals("Child Id") ? Comparator.comparingLong(s -> Long.parseLong(s.trim())) : String.CASE_INSENSITIVE_ORDER;
                sorted.sort(dir.equals("asc") ? cmp : cmp.reversed());
                Assert.assertEquals(col, sorted, "❌ " + h + " not sorted " + dir);
            }
        }
        Assert.assertEquals(page.getLengthMenu(), "[10,25,50,100]", "❌ Per-page options");
        int total = page.getTotalCount();
        Reporter.log("   Sorting OK; " + total + " rows in " + dataMonth + (total <= 10 ? " — not enough rows to page" : ""), true);
        if (total > 10) {
            page.nextPage();
            Assert.assertEquals(page.getCurrentPage(), 2, "❌ Next");
        }
        Reporter.log("✅ SC_001_TC_007 PASSED", true);
    }

    @Test(priority = 8, description = "SC_001_TC_008 — Child status values")
    public void sc001_tc008_childStatus() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_008 — Child status", true);
        page.go(dataMonth);
        Map<String, String> status = new TreeMap<>();
        page.getRows(0).forEach(r -> status.put(r.get("Child Id"), r.get("Child Status")));
        Reporter.log("   " + status, true);
        Assert.assertTrue(status.values().stream().allMatch(s -> s.matches("Active|Pause|Attrition|Inactive")), "❌ Unexpected status " + status);
        Reporter.log("✅ SC_001_TC_008 PASSED", true);
    }

    @Test(priority = 9, description = "SC_001_TC_009 — Access")
    public void sc001_tc009_access() {
        throw new SkipException("User without the Upfront Invoice right not known (QueryLogs Q13)");
    }

    @Test(priority = 10, description = "SC_001_TC_010 — Download report for all records")
    public void sc001_tc010_downloadAll() throws Exception {
        Reporter.log("▶ SC_001_TC_010 — Download report for all records", true);
        page.go(dataMonth);
        int rows = page.getTotalCount();
        String link = page.getDownloadAllLink();
        Assert.assertTrue(link.endsWith("month=" + dataMonth), "❌ Link does not follow the month: " + link);
        long start = System.currentTimeMillis();
        page.clickDownloadAll();
        File f = FinancialReportPage.waitForDownload("", start);
        Assert.assertNotNull(f, "❌ Nothing downloaded");
        List<String> lines = Files.readAllLines(f.toPath());
        List<String> nonEmpty = lines.stream().filter(l -> !l.trim().isEmpty()).collect(Collectors.toList());
        List<String> missing = COLUMNS.stream().filter(c -> !nonEmpty.get(0).toLowerCase().contains(c.toLowerCase())).collect(Collectors.toList());
        Reporter.log("   " + f.getName() + " | " + (nonEmpty.size() - 1) + " data lines (grid " + rows + ") | header " + nonEmpty.get(0) + " | missing " + missing, true);
        Assert.assertEquals(nonEmpty.size() - 1, rows, "❌ File rows ≠ grid rows");
        if (!missing.isEmpty())
            Reporter.log("   ⚠ File misses columns " + missing + " — not raised: upfront feature removed, old data", true);
        Reporter.log("✅ SC_001_TC_010 PASSED", true);
    }

    @Test(priority = 11, description = "SC_001_TC_011 — 500-record cap")
    public void sc001_tc011_cap() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_011 — 500-record cap", true);
        Assert.assertTrue(page.getContentText().contains("Maximum 500 records are displayed on screen."), "❌ Note");
        page.go(dataMonth);
        Assert.assertTrue(page.getTotalCount() <= 500, "❌ More than 500 rows on screen");
        throw new SkipException("Note shown; no month with more than 500 upfront invoices to check the cap (" + dataMonth + ": " + page.getTotalCount() + ")");
    }

    @Test(priority = 12, description = "SC_001_TC_012 — --Select-- month")
    public void sc001_tc012_selectMonth() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_012 — --Select--", true);
        page.go("");
        String sel = page.getSelectedValue(UpfrontInvoicePage.MONTH);
        Reporter.log("   After Go with --Select--: month " + sel + " | " + page.getInfoText() + " (QueryLogs Q35)", true);
        Assert.assertTrue(sel.equals(lastMonth.atDay(1).toString()) || page.getContentText().matches("(?is).*select (a )?month.*"),
                "❌ Neither the last month nor a 'select a month' message: " + sel);
        Reporter.log("✅ SC_001_TC_012 PASSED", true);
    }
}
