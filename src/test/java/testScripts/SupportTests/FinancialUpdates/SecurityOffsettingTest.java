package testScripts.SupportTests.FinancialUpdates;

import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.testng.Assert;
import org.testng.Reporter;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;
import pages.Navigations;
import pages.Support.FinancialUpdates.SecurityOffsettingPage;
import utils.BaseTest;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.StandardCopyOption;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

// ═══════════════════════════════════════════════════════════════
// SECURITY OFFSETTING (Support → Financial Updates → Security Offsetting, /security_offsetting) — read-only report
// No source test sheet: cases written from the live screen (2026-11-23) → TC_Support_Financial_Updates.xlsx, sheet
// TC_SecurityOffsetting. Runs as Rakesh. Nothing is saved (the screen has no actions).
// Each row = one invoice adjusted from a child's security deposit; Deposited / Balance / Refunded / Total Adjusted are
// the child's all-time figures. Data checks use the full history (Date From 1 Jan 2016).
// Evidence screenshots for failures: ~/Desktop/QA_Documents/Bug Evidence/FinancialUpdates_SecurityOffsetting/.
// ═══════════════════════════════════════════════════════════════
public class SecurityOffsettingTest extends BaseTest {

    private static final List<String> COLUMNS = SecurityOffsettingPage.KEYS;
    private static final File EVIDENCE = new File(System.getProperty("user.home"), "Desktop/QA_Documents/Bug Evidence/FinancialUpdates_SecurityOffsetting");
    private static final DateTimeFormatter ROW_DATE = DateTimeFormatter.ofPattern("MMM d, yyyy", Locale.ENGLISH);
    private static final LocalDate ALL_FROM = LocalDate.of(2016, 1, 1);

    Navigations navigations;
    SecurityOffsettingPage page;

    @BeforeClass(alwaysRun = true)
    public void setUp() throws Exception {
        navigations = new Navigations(driver);
        acknowledgePolicyNotificationIfPresent();
        closeNotificationDropdownIfOpen();
        try { driver.manage().window().setSize(new org.openqa.selenium.Dimension(1680, 1050)); } catch (Exception ignored) { }
    }

    @BeforeMethod(alwaysRun = true)
    public void openScreen() throws Exception {
        try {
            driver.getTitle();
        } catch (Exception e) {
            try { driver.quit(); } catch (Exception ignored) { }
            openBrowser("chrome");
            setUp();
        }
        dismissAlertIfPresent();
        navigations.goToSecurityOffsetting();
        dismissAlertIfPresent();
        page = new SecurityOffsettingPage(driver);
        Assert.assertTrue(page.isPageLoaded(), "❌ Security Offsetting did not load");
        if (!page.getValue("center_id").equals("--Select--") || !page.getValue("date_from").equals(LocalDate.now().minusMonths(3).toString()))
            page.clickReset();
    }

    private void allHistory() throws InterruptedException {
        page.setDate("date_from", ALL_FROM.toString());
        page.setDate("date_to", LocalDate.now().toString());
        page.clickSubmit();
    }

    private static double n(String s) {
        try { return Double.parseDouble(s.replace(",", "").trim()); } catch (Exception e) { return 0; }
    }

    private void evidence(String name) {
        try {
            EVIDENCE.mkdirs();
            page.hideApiDebugPanel();
            File png = ((TakesScreenshot) driver).getScreenshotAs(OutputType.FILE);
            File out = new File(EVIDENCE, name + ".png");
            Files.copy(png.toPath(), out.toPath(), StandardCopyOption.REPLACE_EXISTING);
            Reporter.log("   📷 " + out, true);
        } catch (Exception e) {
            Reporter.log("   (screenshot failed: " + e.getMessage() + ")", true);
        }
    }

    private void note(String name, String text) {
        try {
            EVIDENCE.mkdirs();
            Files.write(new File(EVIDENCE, name + ".txt").toPath(), text.getBytes("UTF-8"));
        } catch (Exception ignored) { }
    }

    private List<String> col(String key) {
        return page.getRows().stream().map(r -> r.get(key)).collect(Collectors.toList());
    }

    @Test(priority = 1, description = "SC001_TC_001 — Default view")
    public void sc001_tc001_defaultView() {
        Reporter.log("▶ SC001_TC_001 — Default view", true);
        Assert.assertEquals(page.getMenuPath(), "Support > Financial Updates > Security Offsetting", "❌ Menu path");
        Assert.assertEquals(page.getHeading(), "Security Offsetting", "❌ Heading");
        Assert.assertEquals(page.getFilterLabels(), Arrays.asList("Center", "Date From", "Date To"), "❌ Filter labels");
        Assert.assertEquals(page.getValue("center_id"), "--Select--", "❌ Center default");
        Assert.assertTrue(page.getCenterOptions().size() > 100, "❌ Centre list");
        Assert.assertEquals(page.getValue("date_from"), LocalDate.now().minusMonths(3).toString(), "❌ Date From default (today − 3 months)");
        Assert.assertEquals(page.getValue("date_to"), LocalDate.now().toString(), "❌ Date To default");
        Assert.assertEquals(page.getDefinedHeaders(), COLUMNS, "❌ Columns");
        Assert.assertTrue(page.isSearchBoxVisible() && page.isPaginationVisible(), "❌ Search / pagination");
        Assert.assertEquals(page.getDownloadButtonText(), "Download Report", "❌ Download button");
        Assert.assertEquals(page.getPageLength(), 10, "❌ Rows per page");
        Assert.assertEquals(page.getOrder(), "[[0,\"desc\"]]", "❌ Default order (Child Id desc)");
        Reporter.log("   " + page.getInfoText(), true);
        Reporter.log("✅ SC001_TC_001 PASSED", true);
    }

    @Test(priority = 2, description = "SC001_TC_002 — Date range (Invoice Date); To cannot be before From or after today")
    public void sc001_tc002_dateRange() throws InterruptedException {
        Reporter.log("▶ SC001_TC_002 — Date range", true);
        LocalDate from = LocalDate.of(2024, 1, 1), to = LocalDate.of(2024, 12, 31);
        page.setDate("date_from", from.toString());
        page.setDate("date_to", to.toString());
        page.clickSubmit();
        List<String> d = col("Invoice Date");
        Reporter.log("   " + from + " → " + to + ": " + d.size() + " rows", true);
        Assert.assertTrue(d.size() > 0, "❌ No data in 2024");
        List<String> out = d.stream().filter(x -> { LocalDate v = LocalDate.parse(x, ROW_DATE); return v.isBefore(from) || v.isAfter(to); }).collect(Collectors.toList());
        Assert.assertTrue(out.isEmpty(), "❌ Invoice dates outside the range: " + out);
        Assert.assertEquals(page.getValue("date_from"), from.toString(), "❌ Date From not kept");
        String toMin = page.getDateLimit("date_to", "min"), toMax = page.getDateLimit("date_to", "max"), fromMax = page.getDateLimit("date_from", "max");
        Reporter.log("   pickers: From max " + fromMax + " | To min " + toMin + " max " + toMax, true);
        Assert.assertEquals(toMin, from.toString(), "❌ To picker min should be the From date");
        Assert.assertEquals(fromMax, LocalDate.now().toString(), "❌ From picker max should be today");
        Reporter.log("✅ SC001_TC_002 PASSED", true);
    }

    @Test(priority = 2, description = "SC001_TC_005 (new) — Changing Date From raises no JavaScript error")
    public void sc001_tc005_dateFromNoScriptError() throws InterruptedException {
        Reporter.log("▶ SC001_TC_005 — Date From script error", true);
        String err = page.setDate("date_from", LocalDate.of(2026, 7, 10).toString());
        String toMax = page.getDateLimit("date_to", "max");
        Reporter.log("   Date From set to " + page.getValue("date_from") + " | page error: '" + err + "' | To max now " + toMax, true);
        Assert.assertEquals(page.getValue("date_from"), "2026-07-10", "❌ Date From not set");
        if (!err.isEmpty()) {
            note("01_DateFrom_script_error", "Security Offsetting — picking a Date From raises a JavaScript error (" + LocalDate.now() + ")\n\n"
                    + "Error: " + err + "\n"
                    + "Cause: the page's from_picker.on('set') handler runs  max_d.setDate(todayDate);  but todayDate is never defined,\n"
                    + "so the handler stops before it sets the To date's max. Browser console: \"Uncaught ReferenceError: todayDate is not defined\".\n"
                    + "The From value itself is applied (2026-07-10) and Submit still filters.\n");
            evidence("01_DateFrom_script_error");
        }
        Assert.assertTrue(err.isEmpty(), "❌ Changing Date From raises '" + err + "' (bug)");
        Reporter.log("✅ SC001_TC_005 PASSED", true);
    }

    @Test(priority = 3, description = "SC001_TC_003 — Center filter")
    public void sc001_tc003_centerFilter() throws InterruptedException {
        Reporter.log("▶ SC001_TC_003 — Center", true);
        allHistory();
        int all = page.getRowCount();
        String center = page.getRows().get(0).get("Center");
        page.setCenterByName(center);
        page.clickSubmit();
        Set<String> got = new TreeSet<>(col("Center"));
        Reporter.log("   " + center + " → " + page.getRowCount() + " of " + all + " rows " + got, true);
        Assert.assertEquals(got, Collections.singleton(center), "❌ Center filter");
        Assert.assertEquals(page.getValue("center_id"), center, "❌ Center not kept");
        Reporter.log("✅ SC001_TC_003 PASSED", true);
    }

    @Test(priority = 4, description = "SC001_TC_004 — Reset")
    public void sc001_tc004_reset() throws InterruptedException {
        Reporter.log("▶ SC001_TC_004 — Reset", true);
        allHistory();
        page.clickReset();
        Reporter.log("   after Reset: " + page.getValue("center_id") + " | " + page.getValue("date_from") + " → " + page.getValue("date_to") + " | " + page.getInfoText(), true);
        Assert.assertEquals(page.getValue("center_id"), "--Select--", "❌ Center");
        Assert.assertEquals(page.getValue("date_from"), LocalDate.now().minusMonths(3).toString(), "❌ Date From");
        Assert.assertEquals(page.getValue("date_to"), LocalDate.now().toString(), "❌ Date To");
        Reporter.log("✅ SC001_TC_004 PASSED", true);
    }

    @Test(priority = 5, description = "SC002_TC_001 — Invoice amounts: adjusted ≤ invoice total, CGST = SGST")
    public void sc002_tc001_invoiceAmounts() throws InterruptedException {
        Reporter.log("▶ SC002_TC_001 — Invoice amounts", true);
        allHistory();
        List<String> over = new ArrayList<>(), gst = new ArrayList<>();
        int partial = 0;
        for (Map<String, String> r : page.getRows()) {
            double adj = n(r.get("Invoice Adjusted")), tot = n(r.get("Invoice Net Amount")) + n(r.get("Invoice CGST")) + n(r.get("Invoice SGST"));
            if (adj - tot > 0.05) over.add(r.get("Child Id") + " " + r.get("Invoice Number") + " adjusted " + adj + " > invoice " + String.format("%.2f", tot));
            if (adj < tot - 0.05) partial++;
            if (Math.abs(n(r.get("Invoice CGST")) - n(r.get("Invoice SGST"))) > 0.01) gst.add(r.get("Child Id") + " " + r.get("Invoice Number"));
        }
        Reporter.log("   " + page.getRowCount() + " invoice rows | partly covered by the deposit: " + partial + " | over-adjusted: " + over + " | CGST≠SGST: " + gst, true);
        Assert.assertTrue(over.isEmpty(), "❌ Adjusted more than the invoice: " + over);
        Assert.assertTrue(gst.isEmpty(), "❌ CGST ≠ SGST: " + gst);
        Reporter.log("✅ SC002_TC_001 PASSED", true);
    }

    @Test(priority = 6, description = "SC002_TC_002 — Child totals: Deposited − Refunded − Total Adjusted = Balance; Σ invoice adjusted = Total Adjusted")
    public void sc002_tc002_childTotals() throws InterruptedException {
        Reporter.log("▶ SC002_TC_002 — Child totals", true);
        allHistory();
        Map<String, double[]> kids = new LinkedHashMap<>(); // dep, bal, ref, tot, sum, rows
        Map<String, String> names = new HashMap<>();
        for (Map<String, String> r : page.getRows()) {
            double[] v = kids.computeIfAbsent(r.get("Child Id"), k -> new double[]{n(r.get("Deposited")), n(r.get("Balance")), n(r.get("Refunded")), n(r.get("Total Adjusted")), 0, 0});
            v[4] += n(r.get("Invoice Adjusted"));
            v[5]++;
            names.put(r.get("Child Id"), r.get("Child Name"));
        }
        List<String> balance = new ArrayList<>(), sum = new ArrayList<>(), rounding = new ArrayList<>();
        kids.forEach((k, v) -> {
            double diff = v[0] - v[2] - v[3] - v[1];
            if (Math.abs(diff) > 0.05) balance.add(k + " " + names.get(k) + ": deposited " + v[0] + " − refunded " + v[2] + " − adjusted " + v[3] + " = " + String.format("%.2f", v[0] - v[2] - v[3]) + " but balance " + v[1]);
            double d2 = v[4] - v[3];
            if (Math.abs(d2) > 1.0) sum.add(k + " " + names.get(k) + ": Σ invoice adjusted " + String.format("%.2f", v[4]) + " vs total adjusted " + v[3] + " (" + (int) v[5] + " rows)");
            else if (Math.abs(d2) > 0.05) rounding.add(k + " " + String.format("%.2f", v[4]) + "→" + v[3]);
        });
        Reporter.log("   " + kids.size() + " children", true);
        Reporter.log("   balance mismatches (" + balance.size() + "): " + balance, true);
        Reporter.log("   Σ adjusted ≠ total adjusted by more than ₹1 (" + sum.size() + "): " + sum, true);
        Reporter.log("   rounding only (Total Adjusted in whole rupees, " + rounding.size() + "): " + rounding.subList(0, Math.min(10, rounding.size())), true);
        note("02_Child_totals_mismatches", "Security Offsetting — child totals, Date From " + ALL_FROM + " → today (" + LocalDate.now() + "), " + kids.size() + " children\n\n"
                + "Deposited − Refunded − Total Adjusted ≠ Balance (" + balance.size() + "):\n  " + String.join("\n  ", balance) + "\n\n"
                + "Σ Invoice Adjusted ≠ Total Adjusted by more than ₹1 (" + sum.size() + "):\n  " + String.join("\n  ", sum) + "\n\n"
                + "Rounding only — Total Adjusted shown in whole rupees (" + rounding.size() + "):\n  " + String.join("\n  ", rounding) + "\n");
        for (String b : balance) {
            String id = b.split(" ")[0];
            page.searchTable(id);
            evidence("02_Balance_mismatch_" + id);
        }
        page.searchTable("");
        Assert.assertTrue(balance.isEmpty() && sum.isEmpty(), "❌ Child totals do not add up — balance " + balance.size() + ", total adjusted " + sum.size() + " (bug)");
        Reporter.log("✅ SC002_TC_002 PASSED", true);
    }

    @Test(priority = 7, description = "SC003_TC_001 — Search box")
    public void sc003_tc001_search() throws InterruptedException {
        Reporter.log("▶ SC003_TC_001 — Search", true);
        allHistory();
        int all = page.getRowCount();
        String inv = page.getRows().get(all / 2).get("Invoice Number");
        page.searchTable(inv);
        Assert.assertTrue(page.getRowCount() >= 1 && page.getRowCount() < all, "❌ Search by invoice number");
        page.searchTable("zzqq");
        Assert.assertEquals(page.getEmptyMessage(), "No matching records found", "❌ No-match");
        Reporter.log("   '" + inv + "' ok; no match ok", true);
        Reporter.log("✅ SC003_TC_001 PASSED", true);
    }

    @Test(priority = 8, description = "SC003_TC_002 — Download Report")
    public void sc003_tc002_download() throws Exception {
        Reporter.log("▶ SC003_TC_002 — Download", true);
        page.setDate("date_from", LocalDate.of(2024, 1, 1).toString());
        page.clickSubmit();
        int rows = page.getRowCount();
        File downloads = new File(System.getProperty("user.home"), "Downloads");
        long start = System.currentTimeMillis();
        page.clickDownload();
        File csv = null;
        for (int i = 0; i < 30 && csv == null; i++) {
            File[] f = downloads.listFiles((d, nm) -> nm.endsWith(".csv"));
            if (f != null) for (File x : f) if (x.lastModified() >= start - 2000 && (csv == null || x.lastModified() > csv.lastModified())) csv = x;
            if (csv == null) Thread.sleep(1000);
        }
        Assert.assertNotNull(csv, "❌ No CSV downloaded");
        List<String> lines = Files.readAllLines(csv.toPath());
        long data = lines.stream().skip(1).filter(l -> l.startsWith("\"")).count();
        List<String> missing = COLUMNS.stream().filter(h -> !lines.get(0).contains("\"" + h + "\"")).collect(Collectors.toList());
        Reporter.log("   " + csv.getName() + " | " + data + " data rows (grid " + rows + ") | header " + lines.get(0) + " | missing " + missing, true);
        LocalDate t = LocalDate.now();
        Assert.assertTrue(csv.getName().startsWith(String.format("Security_Offsetting_Report_%d_%d_%d", t.getDayOfMonth(), t.getMonthValue(), t.getYear())), "❌ File name " + csv.getName());
        Assert.assertEquals(data, rows, "❌ CSV rows ≠ grid rows");
        Assert.assertTrue(missing.isEmpty(), "❌ CSV misses columns " + missing);
        Reporter.log("✅ SC003_TC_002 PASSED", true);
    }

    @Test(priority = 9, description = "SC003_TC_003 — Pagination, sorting, Account Statement link, Child Info popup")
    public void sc003_tc003_paginationLinks() throws InterruptedException {
        Reporter.log("▶ SC003_TC_003 — Pagination / sorting / links", true);
        allHistory();
        Assert.assertTrue(page.getInfoText().startsWith("Showing 1 to 10 of"), "❌ " + page.getInfoText());
        page.clickNextPage();
        Assert.assertEquals(page.getCurrentPage(), 2, "❌ Next");
        for (String h : Arrays.asList("Child Name", "Deposited", "Invoice Date")) {
            page.clickColumnHeader(h);
            Assert.assertTrue(page.getHeaderSortClass(h).matches(".*sorting_(asc|desc).*"), "❌ " + h + " not sortable: " + page.getHeaderSortClass(h));
        }
        Map<String, String> r = page.getRows().get(0);
        Assert.assertEquals(r.get("idHref"), "/account_statement?child_id=" + r.get("Child Id") + "|_blank", "❌ Child Id link");
        Assert.assertTrue(r.get("nameHref").startsWith("pop_child_info?pop=yes&child_id=" + r.get("Child Id")), "❌ Child Name link " + r.get("nameHref"));
        String info = page.openChildInfo(r.get("Child Id"));
        Reporter.log("   Child Info popup: " + info.substring(0, Math.min(150, info.length())), true);
        Assert.assertTrue(info.contains(r.get("Child Id")), "❌ Child Info popup for " + r.get("Child Id"));
        page.closePopup();
        Reporter.log("✅ SC003_TC_003 PASSED", true);
    }
}
