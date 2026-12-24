package testScripts.SupportTests.Payout;

import org.testng.Assert;
import org.testng.Reporter;
import org.testng.annotations.Test;
import pages.Support.Payout.LineItemsReportPage;
import pages.Support.Payout.PayoutMonthlyCalculationsPage;

import java.io.File;
import java.nio.file.Files;
import java.time.YearMonth;
import java.util.*;
import java.util.stream.Collectors;

import static pages.Support.Payout.LineItemsReportPage.*;

// ═══════════════════════════════════════════════════════════════
// LINE ITEMS REPORT (Support → Payout → Line Items Report)
// Test cases: TC_Support_Payout.xlsx, sheet TC_LineItemsReport. Expected results: payout document, Screen 6.
// Runs as Aijaz Ahmed. READ-ONLY. Not automated: LI_SC004_TC_001 (access, done for all Payout screens together).
// Overrides: -DliMonth (month with data, default 2026-11), -DliChild (child paying in that month, default 46110).
// ═══════════════════════════════════════════════════════════════
public class LineItemsReportTest extends PayoutBaseTest {

    private static final String YM = System.getProperty("liMonth", "2026-11"), DATA_MONTH = YM + "-01", CHILD = System.getProperty("liChild", "46110");
    private static final List<String> COLUMNS = Arrays.asList("Child Id", "Booking Date", "Booking Head", "Booking Amount", "Invoice Number", "Booking Comments");
    private static List<List<String>> all;   // rows of the full download, shared by the tests
    LineItemsReportPage page;

    @Override protected String screenKey() { return "Payout Line Items Report"; }
    @Override protected String right() { return "Manage_Franchise_Payout"; }

    @Override protected void open() throws Exception {
        navigations.goToPayoutLineItemsReport();
        page = new LineItemsReportPage(driver);
        Assert.assertTrue(page.isPageLoaded(), "❌ Line Items Report did not load");
    }

    private static void log(String s) { Reporter.log(s, true); }
    private static double n(String s) { String t = s.replaceAll("[^\\d.\\-]", ""); return t.isEmpty() || t.equals("-") ? 0 : Double.parseDouble(t); }

    /** Some booking comments have line breaks: joins the lines of one record (open quote) */
    private static String joinMultiLine(String csv) {
        StringBuilder out = new StringBuilder(csv.length());
        boolean quoted = false;
        for (char c : csv.toCharArray()) {
            if (c == '"') quoted = !quoted;
            out.append(quoted && (c == '\n' || c == '\r') ? ' ' : c);
        }
        return out.toString();
    }

    private List<List<String>> allRecords() throws Exception {
        if (all != null) return all;
        page.filter("", DATA_MONTH);
        File f = page.downloadAllRecords();
        Assert.assertNotNull(f, "❌ The full report was not downloaded");
        List<List<String>> rows = PayoutMonthlyCalculationsPage.parseCsv(joinMultiLine(Files.readString(f.toPath())));
        log("   " + f.getName() + " | " + rows.get(0) + " | rows " + (rows.size() - 1));
        String month = YearMonth.parse(YM).format(java.time.format.DateTimeFormatter.ofPattern("MMMM_yyyy", Locale.ENGLISH));
        Assert.assertTrue(f.getName().startsWith("List_Item_Report_" + month), "❌ File name " + f.getName());
        Assert.assertEquals(rows.get(0).size(), 6, "❌ Columns in the file " + rows.get(0));
        List<List<String>> data = new ArrayList<>(rows.subList(1, rows.size()));
        data.removeIf(r -> r.size() == 1 && r.get(0).isEmpty());   // blank line in the file
        data.forEach(r -> Assert.assertEquals(r.size(), 6, "❌ Broken row " + r));
        return all = data;
    }

    // ════════════════ View and filters ════════════════
    @Test(priority = 1, description = "LI_SC001_TC_001 — Default view")
    public void sc001_tc001_defaultView() {
        log("▶ LI_SC001_TC_001 | menu " + page.getMenuPaths() + " | " + page.getSelectedText(HEAD) + " | " + page.getSelectedText(MONTH) + " | rows " + page.getTotalCount() + " | per page " + page.getMenuLengths());
        Assert.assertEquals(page.getHeading(), "Line Items Report", "❌ Heading");
        Assert.assertEquals(page.getSelectedText(HEAD), "--Select--", "❌ Default booking head");
        Assert.assertEquals(page.getSelectedValue(MONTH), YearMonth.now().minusMonths(1) + "-01", "❌ Default month = last month");
        Assert.assertTrue(page.getContentText().contains("Maximum 500 records are displayed on screen."), "❌ Note");
        Assert.assertTrue(page.getContentText().contains("Download report for all records"), "❌ Download button");
        Assert.assertEquals(page.getHeaders(), COLUMNS, "❌ Columns");
        Assert.assertEquals(page.getPageLength() + " / " + page.getMenuLengths(), "10 / 10,25,50,100", "❌ Rows per page");
    }

    @Test(priority = 2, description = "LI_SC001_TC_002 — Booking Head filter")
    public void sc001_tc002_bookingHead() {
        page.filter("Transport Charges", DATA_MONTH);
        Set<String> heads = page.getRows(0).stream().map(r -> r.get("Booking Head")).collect(Collectors.toSet());
        log("▶ LI_SC001_TC_002 | Transport Charges | rows " + page.getTotalCount() + " | heads " + heads);
        Assert.assertEquals(heads, Collections.singleton("Transport Charges"), "❌ Heads listed");
        Assert.assertEquals(page.getSelectedValue(HEAD), "Transport Charges", "❌ Filter not kept");
        page.filter("Annual Fee", DATA_MONTH);
        log("   Annual Fee | rows " + page.getTotalCount() + " | " + page.getEmptyMessage());
        Assert.assertEquals(page.getTotalCount(), 0, "❌ Rows for Annual Fee");
        Assert.assertEquals(page.getEmptyMessage(), "No data available in table", "❌ No-data message");
    }

    // Payout document: payments, credits and refunds by booking date; invoice lines by the date the invoice was paid
    @Test(priority = 3, description = "LI_SC001_TC_003 — Month filter")
    public void sc001_tc003_month() {
        page.filter("", DATA_MONTH);
        List<String> bad = new ArrayList<>();
        Map<String, String> older = new LinkedHashMap<>();
        for (Map<String, String> r : page.getRows(0)) {
            if (r.get("Booking Date").startsWith(YM)) continue;
            if (r.get("Invoice Number").isEmpty()) bad.add("No invoice, other month: " + r);
            else older.put(r.get("Invoice Number"), r.get("Child Id"));
        }
        int checked = 0;
        for (Map.Entry<String, String> e : older.entrySet()) {
            if (checked++ == 5) break;
            String dates = page.getInvoiceDates(e.getValue(), e.getKey());
            log("▶ LI_SC001_TC_003 | invoice " + e.getKey() + " of " + e.getValue() + " | invoice date | paid = " + dates);
            if (!dates.replaceAll(".*\\|", "").startsWith(YM)) bad.add("Invoice " + e.getKey() + " not paid in " + YM + ": " + dates);
        }
        Assert.assertTrue(checked > 0, "❌ No older invoice in the grid to check");
        Assert.assertTrue(bad.isEmpty(), "❌ " + bad);
        // What an empty month does is recorded (QueryLogs Q27)
        page.filter("", "");
        log("   Month --Select-- → " + page.getSelectedText(MONTH) + " | rows " + page.getTotalCount());
    }

    @Test(priority = 4, description = "LI_SC001_TC_004 — 500 record limit")
    public void sc001_tc004_limit() {
        page.filter("", DATA_MONTH);
        Assert.assertEquals(page.getTotalCount(), 500, "❌ Rows on screen");
        Assert.assertTrue(page.getContentText().contains("Maximum 500 records are displayed on screen."), "❌ Note");
    }

    // ════════════════ Downloads ════════════════
    @Test(priority = 5, description = "LI_SC002_TC_001 — Download CSV")
    public void sc002_tc001_gridCsv() throws Exception {
        page.filter("Transport Charges", DATA_MONTH);
        int rows = page.getTotalCount();
        File f = page.downloadExport("Line_Items_Report");
        Assert.assertNotNull(f, "❌ No file downloaded");
        List<List<String>> l = PayoutMonthlyCalculationsPage.parseCsv(Files.readString(f.toPath()).replace("\uFEFF", ""));
        log("▶ LI_SC002_TC_001 | " + f.getName() + " | " + l.get(0) + " | rows " + (l.size() - 1));
        Assert.assertEquals(l.get(0), COLUMNS, "❌ Columns in the file");
        Assert.assertEquals(l.size() - 1, rows, "❌ Rows in the file");
    }

    @Test(priority = 6, description = "LI_SC002_TC_002 — Download report for all records")
    public void sc002_tc002_allRecords() throws Exception {
        List<List<String>> rows = allRecords();
        List<List<String>> wrong = rows.stream().filter(r -> r.get(4).isEmpty() && !r.get(1).startsWith(YM)).collect(Collectors.toList());
        log("▶ LI_SC002_TC_002 | rows " + rows.size() + " | without invoice and booked in another month " + wrong.size());
        Assert.assertTrue(rows.size() > 500, "❌ The file has only " + rows.size() + " rows");
        Assert.assertTrue(wrong.isEmpty(), "❌ Rows of another month: " + wrong.stream().limit(3).collect(Collectors.toList()));
        openScreen();
        page.filter("Transport Charges", DATA_MONTH);
        // Known issue in the payout document: the link ignores the Booking Head (QueryLogs Q28)
        log("   link with Booking Head Transport Charges: " + page.getFullDownloadLink());
    }

    // ════════════════ Data ════════════════
    @Test(priority = 7, description = "LI_SC003_TC_001 — Rows of one child vs the Account Statement")
    public void sc003_tc001_accountStatement() throws Exception {
        List<List<String>> mine = allRecords().stream().filter(r -> r.get(0).equals(CHILD) && !r.get(2).equals("Opening Balance")).collect(Collectors.toList());
        List<Map<String, String>> ledger = page.openAccountStatement(CHILD, YearMonth.parse(YM).format(java.time.format.DateTimeFormatter.ofPattern("MMMM, yyyy", Locale.ENGLISH)));
        String text = ledger.stream().map(e -> e.get("text")).collect(Collectors.joining("\n"));
        List<String> bad = new ArrayList<>();
        double invoices = 0, payments = 0;
        for (List<String> r : mine) {
            double a = n(r.get(3));
            if (r.get(4).isEmpty()) payments += a; else invoices += r.get(2).equals("Discount") ? -a : a;
            if (!text.contains(r.get(2)) || !text.contains(String.format(Locale.ENGLISH, "%,.2f", a)) || !text.contains(r.get(5))) bad.add(r.toString());
        }
        double debit = ledger.stream().mapToDouble(e -> n(e.get("debit"))).sum(), credit = ledger.stream().mapToDouble(e -> n(e.get("credit"))).sum();
        log(String.format("▶ LI_SC003_TC_001 | child %s | rows %d | invoices %.2f vs %.2f | payments %.2f vs %.2f | not found %s", CHILD, mine.size(), invoices, debit, payments, credit, bad));
        Assert.assertFalse(mine.isEmpty(), "❌ No rows for child " + CHILD);
        Assert.assertTrue(bad.isEmpty(), "❌ Rows not in the Account Statement: " + bad);
        Assert.assertEquals(invoices, debit, 0.02, "❌ Invoice total");
        Assert.assertEquals(payments, credit, 0.02, "❌ Payment total");
    }

    // A payment that is not matched to a child is listed with Child Id 0; how it should be shown is open (QueryLogs Q29)
    @Test(priority = 8, description = "LI_SC003_TC_002 — Every row has a child, except unmatched payments")
    public void sc003_tc002_childId() throws Exception {
        List<List<String>> bad = allRecords().stream().filter(r -> !r.get(0).matches("[1-9]\\d*")).collect(Collectors.toList());
        log("▶ LI_SC003_TC_002 | rows without a child " + bad);
        for (List<String> r : bad) Assert.assertTrue(r.get(0).equals("0") && r.get(2).equals("Online Payment") && r.get(4).isEmpty(), "❌ Row without a valid Child Id: " + r);
    }

    @Test(priority = 9, description = "LI_SC003_TC_003 — Search, sorting, per page and pagination")
    public void sc003_tc003_searchSortPage() throws InterruptedException {
        page.filter("", DATA_MONTH);
        String child = page.getRows(0).get(50).get("Child Id");
        page.search(child);
        List<Map<String, String>> found = page.getRows(0);
        log("▶ LI_SC003_TC_003 | search " + child + " | rows " + found.size());
        Assert.assertTrue(!found.isEmpty() && found.stream().allMatch(r -> r.toString().contains(child)), "❌ Search " + child);
        page.search("zzzqqq");
        Assert.assertEquals(page.getEmptyMessage(), "No matching records found", "❌ No-match message");
        page.search("");
        List<String> problems = new ArrayList<>();
        for (String col : COLUMNS.subList(0, 5)) for (int i = 0; i < 2; i++) {
            boolean asc = page.sortBy(col).contains("asc"), number = Arrays.asList("Child Id", "Booking Amount", "Invoice Number").contains(col);
            List<String> v = page.getRows(0).stream().map(r -> r.get(col)).collect(Collectors.toList()), bad = new ArrayList<>();
            for (int k = 1; k < v.size(); k++) {
                String a = v.get(k - 1), b = v.get(k);
                if (number && (a.isEmpty() || b.isEmpty())) continue;
                int c = number && a.matches("-?[\\d.,]+") && b.matches("-?[\\d.,]+") ? Double.compare(n(a), n(b)) : a.compareToIgnoreCase(b);
                if ((asc ? c : -c) > 0) bad.add(a + " / " + b);
            }
            log("   " + col + (asc ? " asc" : " desc") + " | first " + v.get(0) + " | out of order " + bad.stream().limit(3).collect(Collectors.toList()));
            if (!bad.isEmpty()) problems.add(col + (asc ? " asc " : " desc ") + bad.get(0));
        }
        page.setPageLength(100);
        Assert.assertEquals(page.getRowsOnPage(), 100, "❌ 100 per page");
        page.nextPage();
        Assert.assertEquals(page.getCurrentPage(), 2, "❌ Next page");
        Assert.assertTrue(problems.isEmpty(), "❌ Order: " + problems);
    }
}
