package testScripts.SupportTests.Payout;

import org.testng.Assert;
import org.testng.Reporter;
import org.testng.annotations.Test;
import pages.Support.Payout.ConsolidatedInvoiceReportPage;

import java.io.File;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.YearMonth;
import java.util.*;
import java.util.stream.Collectors;

import static pages.Support.Payout.ConsolidatedInvoiceReportPage.CENTER;
import static pages.Support.Payout.ConsolidatedInvoiceReportPage.MONTH;

// ═══════════════════════════════════════════════════════════════
// PAYMENT REPORT (Support → Payout → Consolidated Invoice Report)
// Test cases: TC_Support_Payout.xlsx, sheet TC_ConsolidatedInvoiceReport. Expected results: payout document, Screen 5.
// Runs as Aijaz Ahmed. READ-ONLY. Not automated: CO_SC004_TC_001 (access, done for all Payout screens together).
// Override: -DcoMonth (month with data, default 2026-11).
// ═══════════════════════════════════════════════════════════════
public class ConsolidatedInvoiceReportTest extends PayoutBaseTest {

    private static final String DATA_MONTH = System.getProperty("coMonth", "2026-11");
    private static final String CENTER_ID = "210", CENTER_NAME = "Sector 122, Noida", QB = "P378", CENTER_ID2 = "207", QB2 = "P322";
    private static final String RAISED = "Total Invoices Raised", ONLINE = "Online Payment", CREDITS = "Credits Issued", DUE = "Total Due Invoices";
    private static final List<String> COLUMNS = Arrays.asList("Center Name", "Franchise Code", RAISED, ONLINE, CREDITS, DUE);
    ConsolidatedInvoiceReportPage page;

    private static void log(String s) {
        Reporter.log(s, true);
    }

    private static double n(String s) {
        return s.isEmpty() ? 0 : Double.parseDouble(s.replace(",", ""));
    }

    private static double round(double d) {
        return Math.round(d * 100) / 100.0;
    }

    @Override
    protected String screenKey() {
        return "Payout Consolidated Invoice Report";
    }

    @Override
    protected String right() {
        return "Billing_Module";
    }

    @Override
    protected void open() throws Exception {
        navigations.goToPayoutConsolidatedReport();
        page = new ConsolidatedInvoiceReportPage(driver);
        Assert.assertTrue(page.isPageLoaded(), "❌ Payment Report did not load");
    }

    private Map<String, String> row(String qb) {
        return page.getRows(0).stream().filter(r -> r.get("Franchise Code").equals(qb)).findFirst().orElseThrow(() -> new AssertionError("❌ " + qb + " is not listed"));
    }

    @Test(priority = 1, description = "CO_SC001_TC_001 — Default view")
    public void sc001_tc001_defaultView() {
        log("▶ CO_SC001_TC_001 | menu " + page.getMenuPaths() + " | " + page.getSelectedText(MONTH) + " | " + page.getSelectedText(CENTER) + " | rows " + page.getTotalCount() + " | " + page.getExportButtons());
        Assert.assertEquals(page.getHeading(), "Payment Report", "❌ Heading");
        Assert.assertEquals(page.getSelectedValue(MONTH), YearMonth.now().toString(), "❌ Default month = current month");
        Assert.assertEquals(page.getSelectedText(CENTER), "All Center", "❌ Default center");
        Assert.assertEquals(page.getHeaders(), COLUMNS, "❌ Columns");
        Assert.assertEquals(page.getPageLength(), 20, "❌ Rows per page");
        Assert.assertTrue(page.getExportButtons().get(0).startsWith("Download Data"), "❌ Download Data button");
    }

    @Test(priority = 2, description = "CO_SC001_TC_002 — Month filter")
    public void sc001_tc002_month() {
        page.filter(DATA_MONTH, "");
        int rows = page.getTotalCount();
        long codes = page.getRows(0).stream().map(r -> r.get("Center Name")).distinct().count();
        log("▶ CO_SC001_TC_002 | " + DATA_MONTH + " | centers " + rows);
        Assert.assertTrue(rows > 100, "❌ Too few centers: " + rows);
        Assert.assertEquals(codes, rows, "❌ A center is listed more than once");
    }

    // The payout document says the Center filter has no effect; on UAT it works
    @Test(priority = 3, description = "CO_SC001_TC_003 — Center filter")
    public void sc001_tc003_center() {
        page.filter(DATA_MONTH, "");
        Map<String, String> all = row(QB);
        page.filter(DATA_MONTH, CENTER_ID);
        List<Map<String, String>> one = page.getRows(0);
        log("▶ CO_SC001_TC_003 | " + one);
        Assert.assertEquals(one.size(), 1, "❌ Rows for one center");
        Assert.assertEquals(one.get(0), all, "❌ Amounts differ from All Center");
        Assert.assertEquals(all.get("Center Name"), CENTER_NAME, "❌ Center");
    }

    @Test(priority = 4, description = "CO_SC002_TC_001 — Amounts against Invoices, Online Payments Received and Credits Issued")
    public void sc002_tc001_amounts() {
        page.filter(DATA_MONTH, "");
        List<String> bad = new ArrayList<>();
        for (String[] c : new String[][]{{CENTER_ID, QB}, {CENTER_ID2, QB2}}) {
            Map<String, String> r = row(c[1]);
            Map<String, Object> o = page.getAmountsFromOtherScreens(c[0], YearMonth.parse(DATA_MONTH));
            Assert.assertEquals(o.get("months"), DATA_MONTH, "❌ The other screens returned other months: " + o);
            log("▶ CO_SC002_TC_001 | " + c[1] + " | report " + r + " | other screens " + o);
            double online = Double.parseDouble("" + o.get("online")), due = Double.parseDouble("" + o.get("due")), credits = Double.parseDouble("" + o.get("credits"));
            if (Math.abs(n(r.get(ONLINE)) - online) > 0.02)
                bad.add(c[1] + " Online Payment " + r.get(ONLINE) + " vs " + online);
            if (Math.abs(n(r.get(DUE)) - due) > 0.02) bad.add(c[1] + " Total Due " + r.get(DUE) + " vs " + due);
            // Credits Issued does not list "Customer Payment" credits (by design), so the report can only be higher
            double diff = round(n(r.get(CREDITS)) - credits);
            log("   credits difference " + diff + " | raised difference " + round(n(r.get(RAISED)) - Double.parseDouble("" + o.get("raised"))) + " (report uses the period end date, Invoices the invoice date)");
            if (diff < -0.02) bad.add(c[1] + " Credits Issued " + r.get(CREDITS) + " vs " + credits);
        }
        Assert.assertTrue(bad.isEmpty(), "❌ " + bad);
    }

    @Test(priority = 5, description = "CO_SC002_TC_002 — Amounts have 2 decimals")
    public void sc002_tc002_format() {
        page.filter(DATA_MONTH, "");
        List<String> bad = new ArrayList<>();
        for (Map<String, String> r : page.getRows(0))
            for (String c : COLUMNS.subList(2, 6))
                if (!r.get(c).matches("-?[\\d,]+\\.\\d{2}"))
                    bad.add(r.get("Franchise Code") + " " + c + " " + r.get(c));
        List<String> longOnes = bad.stream().filter(x -> x.matches(".*\\.\\d{3,}$")).collect(Collectors.toList());
        log("▶ CO_SC002_TC_002 | not 2 decimals " + bad.size() + " | more than 2 decimals " + longOnes.size() + " " + longOnes.stream().limit(6).collect(Collectors.toList()));
        Assert.assertTrue(bad.isEmpty(), "❌ " + bad.size() + " amounts without 2 decimals, " + longOnes.size() + " with more than 2 (QueryLogs Q26): " + longOnes.stream().limit(6).collect(Collectors.toList()));
    }

    @Test(priority = 6, description = "CO_SC003_TC_001 — Search, sorting and pagination")
    public void sc003_tc001_searchSortPage() throws InterruptedException {
        page.filter(DATA_MONTH, "");
        page.search(QB);
        Assert.assertEquals(page.getRows(0).stream().map(r -> r.get("Center Name")).collect(Collectors.toList()), Collections.singletonList(CENTER_NAME), "❌ Search " + QB);
        page.search("zzzqqq");
        Assert.assertEquals(page.getEmptyMessage(), "No matching records found", "❌ No-match message");
        page.search("");
        List<String> problems = new ArrayList<>();
        for (String col : COLUMNS.subList(0, 5))
            for (int i = 0; i < 2; i++) {
                boolean asc = page.sortBy(col).contains("asc"), text = COLUMNS.indexOf(col) < 2;
                List<String> v = page.getRows(0).stream().map(r -> r.get(col)).collect(Collectors.toList());
                List<String> bad = new ArrayList<>();
                for (int k = 1; k < v.size(); k++) {
                    int c = text ? v.get(k - 1).compareToIgnoreCase(v.get(k)) : Double.compare(n(v.get(k - 1)), n(v.get(k)));
                    if ((asc ? c : -c) > 0) bad.add(v.get(k - 1) + " / " + v.get(k));
                }
                log("▶ CO_SC003_TC_001 | " + col + (asc ? " asc" : " desc") + " | first " + v.get(0) + " | out of order " + bad.stream().limit(3).collect(Collectors.toList()));
                if (!bad.isEmpty()) problems.add(col + (asc ? " asc " : " desc ") + bad.get(0));
            }
        page.nextPage();
        Assert.assertEquals(page.getCurrentPage(), 2, "❌ Next page");
        page.previousPage();
        Assert.assertEquals(page.getCurrentPage(), 1, "❌ Previous page");
        Assert.assertTrue(problems.isEmpty(), "❌ Order: " + problems);
    }

    @Test(priority = 7, description = "CO_SC003_TC_002 — Download Data")
    public void sc003_tc002_download() throws Exception {
        page.filter(DATA_MONTH, "");
        int rows = page.getTotalCount();
        File f = page.downloadExport("payment_report_");
        Assert.assertNotNull(f, "❌ No file downloaded");
        List<String> l = Files.readAllLines(f.toPath());
        String from = DATA_MONTH.replace('-', '_') + "_01", to = LocalDate.parse(DATA_MONTH + "-01").plusMonths(1).minusDays(1).toString().replace('-', '_');
        log("▶ CO_SC003_TC_002 | " + f.getName() + " | " + l.get(0) + " | rows " + (l.size() - 1));
        Assert.assertTrue(f.getName().startsWith("payment_report_" + from + "_to_" + to), "❌ File name " + f.getName());
        Assert.assertEquals(l.get(0).replace("\uFEFF", ""), COLUMNS.stream().map(c -> "\"" + c + "\"").collect(Collectors.joining(",")), "❌ Columns in the file");
        Assert.assertEquals(l.size() - 1, rows, "❌ Rows in the file");
    }
}
