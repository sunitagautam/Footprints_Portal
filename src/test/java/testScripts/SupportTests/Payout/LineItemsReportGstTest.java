package testScripts.SupportTests.Payout;

import org.testng.Assert;
import org.testng.Reporter;
import org.testng.annotations.Test;
import pages.Support.Payout.LineItemsReportGstPage;
import pages.Support.Payout.PayoutMonthlyCalculationsPage;

import java.io.File;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

import static pages.Support.Payout.LineItemsReportGstPage.*;

// ═══════════════════════════════════════════════════════════════
// LINE ITEMS REPORT (GST) (Support → Payout)
// Test cases: TC_Support_Payout.xlsx, sheet TC_LineItemsReportGST. Expected results: payout document, Screen 7.
// Runs as Aijaz Ahmed. READ-ONLY. Not automated: LG_SC005_TC_001 (access, done for all Payout screens together).
// Overrides: -DlgMonth (2026-11), -DlgCenter (Sector 122, Noida), -DlgPromoCenter (DLF Phase 4), -DlgNoGst (Vidyaranyapura).
// ═══════════════════════════════════════════════════════════════
public class LineItemsReportGstTest extends PayoutBaseTest {

    private static final String YM = System.getProperty("lgMonth", "2026-11"), M = YM + "-01",
            CENTER_1 = System.getProperty("lgCenter", "Sector 122, Noida"), PROMO = System.getProperty("lgPromoCenter", "DLF Phase 4"),
            NO_GST = System.getProperty("lgNoGst", "Vidyaranyapura");
    private static final String FILE_MONTH = YearMonth.parse(YM).format(DateTimeFormatter.ofPattern("MMMM_yyyy", Locale.ENGLISH));
    LineItemsReportGstPage page;

    @Override protected String screenKey() { return "Payout Line Items Report GST"; }
    @Override protected String right() { return "Billing_Module"; }

    @Override protected void open() throws Exception {
        navigations.goToPayoutLineItemsReportGst();
        page = new LineItemsReportGstPage(driver);
        Assert.assertTrue(page.isPageLoaded(), "❌ Line Items Report (GST) did not load");
    }

    private static void log(String s) { Reporter.log(s, true); }
    private static double n(String s) { String t = s.replaceAll("[^\\d.\\-]", ""); return t.isEmpty() || t.equals("-") ? 0 : Double.parseDouble(t); }

    private List<List<String>> load(String center) {
        String id = page.getCenterId(center);
        Assert.assertFalse(id.isEmpty(), "❌ Center not in the list: " + center);
        page.filter(id, M);
        List<List<String>> rows = page.getAllRows();
        Assert.assertFalse(rows.isEmpty(), "❌ No rows for " + center);
        return rows;
    }

    /** Rows of a file without blank lines and header */
    private static List<List<String>> data(String csv) {
        List<List<String>> l = PayoutMonthlyCalculationsPage.parseCsv(csv.replace("\uFEFF", "")).stream().filter(r -> r.size() > 1).collect(Collectors.toList());
        return l;
    }

    // ════════════════ View and filters ════════════════
    @Test(priority = 1, description = "LG_SC001_TC_001 — Default view")
    public void sc001_tc001_defaultView() {
        log("▶ LG_SC001_TC_001 | menu " + page.getMenuPaths() + " | " + page.getSelectedText(CENTER) + " | " + page.getSelectedText(MONTH) + " | columns " + page.getHeaders().size());
        Assert.assertEquals(page.getHeading(), "Line Items Report (GST)", "❌ Heading");
        Assert.assertEquals(page.getSelectedText(CENTER), "--Select--", "❌ Default center");
        Assert.assertEquals(page.getSelectedValue(MONTH), YearMonth.now().minusMonths(1) + "-01", "❌ Default month = last month");
        Assert.assertTrue(page.getContentText().contains("Please select center to browse records"), "❌ Hint");
        Assert.assertTrue(page.getContentText().contains("Maximum 500 records are displayed on screen."), "❌ Note");
        Assert.assertFalse(page.getContentText().contains("Download All Center Reports"), "❌ Download buttons without a center");
        Assert.assertEquals(page.getHeaders().size(), 58, "❌ Number of columns");
        Assert.assertEquals(page.getTotalCount(), 0, "❌ Rows");
    }

    // Whether a message should ask for a center is open (QueryLogs, Line Items Report (GST) – no center)
    @Test(priority = 2, description = "LG_SC001_TC_002 — Go without a center")
    public void sc001_tc002_noCenter() {
        page.filter("", M);
        log("▶ LG_SC001_TC_002 | rows " + page.getTotalCount() + " | " + page.getEmptyMessage() + " | asks for a center: " + page.getContentText().contains("Please Select Center."));
        Assert.assertEquals(page.getTotalCount(), 0, "❌ Rows without a center");
    }

    @Test(priority = 3, description = "LG_SC001_TC_003 — Center and month")
    public void sc001_tc003_center() {
        List<List<String>> rows = load(CENTER_1);
        String text = page.getContentText();
        List<List<String>> bad = rows.stream().filter(r -> !r.get(CENTER_NAME).equals(CENTER_1) || r.get(TYPE).equals("Invoice") && !r.get(PAID_ON).startsWith(YM)).collect(Collectors.toList());
        log("▶ LG_SC001_TC_003 | rows " + rows.size() + " | " + rows.stream().collect(Collectors.groupingBy(r -> r.get(TYPE), Collectors.counting())) + " | groups " + page.getGroupNames());
        for (String t : Arrays.asList("Download Selected Center Report", "Download All Center Reports", "Downloading all center reports will take some time."))
            Assert.assertTrue(text.contains(t), "❌ Missing: " + t);
        Assert.assertTrue(page.getGroupNames().matches("(?i).*Monthly.*Yearly.*Others.*Transport.*Total.*"), "❌ Groups " + page.getGroupNames());
        Assert.assertTrue(bad.isEmpty(), "❌ Another center, or an invoice not paid in " + YM + ": " + bad.stream().limit(3).collect(Collectors.toList()));
    }

    @Test(priority = 4, description = "LG_SC001_TC_004 — Center without a GST number")
    public void sc001_tc004_noGst() {
        String id = page.getCenterId(NO_GST);
        Assert.assertEquals(page.getConfiguredGst(id), "", "❌ Test data: " + NO_GST + " has a GST number now");
        page.filter(id, M);
        String text = page.getContentText();
        int i = text.indexOf("Requested Center");
        log("▶ LG_SC001_TC_004 | " + NO_GST + " | rows " + page.getTotalCount() + " | " + page.getEmptyMessage() + " | message " + (i < 0 ? "none" : text.substring(i, Math.min(text.length(), i + 60))));
        Assert.assertEquals(page.getTotalCount(), 0, "❌ Rows");
        Assert.assertTrue(text.contains("Requested Center does not have GST number"), "❌ No message that the center has no GST number");
    }

    // ════════════════ Amounts ════════════════
    @Test(priority = 5, description = "LG_SC002_TC_001 — GST calculation and invoice amounts")
    public void sc002_tc001_calculation() {
        List<List<String>> rows = load(CENTER_1);
        List<String> sums = new ArrayList<>();
        for (List<String> r : rows) {
            double taxable = 0;
            for (int g : new int[]{MONTHLY, YEARLY, OTHERS}) {
                double t = n(r.get(g));
                taxable += t;
                // Taxable value, then IGST / CGST / SGST rate, then IGST / CGST / SGST amount
                if (Math.abs(n(r.get(g + 4))) > 0 || Math.abs(n(r.get(g + 5)) - t * 0.09) > 0.02 || Math.abs(n(r.get(g + 6)) - t * 0.09) > 0.02) sums.add("GST " + r.get(INVOICE_NO) + r.get(CREDIT_NO));
            }
            if (Math.abs(taxable - n(r.get(TOTAL_TAXABLE))) > 0.02) sums.add("Taxable " + r.get(INVOICE_NO));
            double total = n(r.get(TOTAL_TAXABLE)) + n(r.get(TOTAL_IGST)) + n(r.get(TOTAL_CGST)) + n(r.get(TOTAL_SGST)) + n(r.get(TOTAL_EXEMPT));
            if (Math.abs(total - n(r.get(TOTAL_FEES))) > 0.02) sums.add("Total " + r.get(INVOICE_NO));
        }
        Map<String, String> paid = page.getPaidInvoices(page.getCenterId(CENTER_1), YM, "Last 6 Months");
        Map<String, String> report = totals(rows);
        Set<String> missing = new TreeSet<>(paid.keySet()), extra = new TreeSet<>(report.keySet());
        missing.removeAll(report.keySet());
        extra.removeAll(paid.keySet());
        List<String> high = differences(report, paid, true);
        log("▶ LG_SC002_TC_001 | rows " + rows.size() + " | wrong sums " + sums + " | invoices " + report.size() + " | missing " + missing + " | extra " + extra);
        log("   total higher than the invoice: " + high.size() + " " + high.stream().limit(6).collect(Collectors.toList()));
        Assert.assertTrue(sums.isEmpty(), "❌ Sums " + sums);
        Assert.assertTrue(missing.isEmpty() && extra.isEmpty(), "❌ Invoices missing " + missing + ", extra " + extra);
        Assert.assertTrue(high.isEmpty(), "❌ " + high.size() + " invoices with a total higher than the invoice: " + high);
    }

    private static Map<String, String> totals(List<List<String>> rows) {
        Map<String, String> m = new LinkedHashMap<>();
        rows.stream().filter(r -> r.get(TYPE).equals("Invoice")).forEach(r -> m.put(r.get(INVOICE_NO), r.get(TOTAL_FEES)));
        return m;
    }

    /** Invoices whose report total is more than 1 rupee (round off) higher / lower than the invoice amount */
    private static List<String> differences(Map<String, String> report, Map<String, String> paid, boolean higher) {
        List<String> out = new ArrayList<>();
        report.forEach((no, total) -> {
            if (!paid.containsKey(no)) return;
            double d = n(total) - n(paid.get(no));
            if ((higher ? d : -d) > 1) out.add(no + " " + total + " / " + paid.get(no));
        });
        return out;
    }

    @Test(priority = 6, description = "LG_SC002_TC_002 — Invoice and Credit Note rows")
    public void sc002_tc002_rowTypes() {
        List<List<String>> rows = load(CENTER_1), credits = rows.stream().filter(r -> r.get(TYPE).equals("Credit Note")).collect(Collectors.toList());
        List<List<String>> wrong = rows.stream().filter(r -> r.get(TYPE).equals("Invoice") ? r.get(INVOICE_NO).isEmpty() || !r.get(CREDIT_NO).isEmpty() : r.get(CREDIT_NO).isEmpty() || !r.get(INVOICE_NO).isEmpty()).collect(Collectors.toList());
        List<String> empty = credits.stream().filter(r -> n(r.get(TOTAL_FEES)) == 0).map(r -> r.get(CREDIT_NO) + " (" + r.get(CHILD_ID) + ")").collect(Collectors.toList());
        log("▶ LG_SC002_TC_002 | credit notes " + credits.size() + " | without an amount " + empty.size() + " " + empty);
        Assert.assertTrue(wrong.isEmpty(), "❌ Wrong number column: " + wrong);
        Assert.assertFalse(credits.isEmpty(), "❌ No credit note to check");
        Assert.assertTrue(empty.isEmpty(), "❌ " + empty.size() + " of " + credits.size() + " credit notes have no amount: " + empty);
    }

    @Test(priority = 7, description = "LG_SC002_TC_003 — GST No = Financial Configurations")
    public void sc002_tc003_gstNo() {
        Set<String> gst = load(CENTER_1).stream().map(r -> r.get(GST_NO)).collect(Collectors.toSet());
        String configured = page.getConfiguredGst(page.getCenterId(CENTER_1));
        log("▶ LG_SC002_TC_003 | report " + gst + " | Financial Configurations " + configured);
        Assert.assertEquals(gst, Collections.singleton(configured), "❌ GST No");
    }

    @Test(priority = 8, description = "LG_SC002_TC_004 — Invoices paid partly with a promotional credit")
    public void sc002_tc004_promotional() {
        Map<String, String> report = totals(load(PROMO));
        Map<String, String> paid = page.getPaidInvoices(page.getCenterId(PROMO), YM, "Last 3 Months");
        long compared = report.keySet().stream().filter(paid::containsKey).count();
        List<String> low = differences(report, paid, false);
        log("▶ LG_SC002_TC_004 | " + PROMO + " | invoices " + report.size() + ", compared " + compared + " | total lower than the invoice " + low);
        Assert.assertTrue(compared > report.size() * 0.8, "❌ Only " + compared + " of " + report.size() + " invoices found on the Invoices screen");
        Assert.assertTrue(low.isEmpty(), "❌ " + low.size() + " invoices with a total lower than the invoice: " + low);
    }

    // ════════════════ Downloads ════════════════
    @Test(priority = 9, description = "LG_SC003_TC_001 — Download Selected Center Report")
    public void sc003_tc001_selectedCenter() throws Exception {
        List<List<String>> rows = load(CENTER_1);
        File f = page.download("Download Selected Center Report", "gst_item_report_", 60);
        Assert.assertNotNull(f, "❌ No file downloaded");
        List<List<String>> csv = data(Files.readString(f.toPath()));
        log("▶ LG_SC003_TC_001 | " + f.getName() + " | columns " + csv.get(0).size() + " | rows " + (csv.size() - 1) + " | not in the file: Event Description");
        Assert.assertTrue(f.getName().matches("gst_item_report_.*_" + FILE_MONTH.toLowerCase() + "( \\(\\d+\\))?\\.csv"), "❌ File name " + f.getName());
        List<List<String>> expected = rows.stream().map(r -> { List<String> x = new ArrayList<>(r); x.remove(EVENT); return x; }).map(LineItemsReportGstTest::clean).collect(Collectors.toList());
        Assert.assertEquals(new HashSet<>(csv.subList(1, csv.size()).stream().map(LineItemsReportGstTest::clean).collect(Collectors.toList())), new HashSet<>(expected), "❌ Rows differ from the grid");
        Assert.assertEquals(csv.size() - 1, rows.size(), "❌ Number of rows");
    }

    private static List<String> clean(List<String> r) { return r.stream().map(c -> c.replace("&amp;", "&").replaceAll("\\s+", " ").trim()).collect(Collectors.toList()); }

    @Test(priority = 10, description = "LG_SC003_TC_002 — Download All Center Reports")
    public void sc003_tc002_allCenters() throws Exception {
        int rows = load(CENTER_1).size();
        File f = page.download("Download All Center Reports", "all_center_data_" + FILE_MONTH, 120);
        Assert.assertNotNull(f, "❌ No ZIP downloaded in 2 minutes");
        Map<String, Integer> centers = new LinkedHashMap<>();
        List<String> bad = new ArrayList<>();
        try (ZipFile z = new ZipFile(f)) {
            for (ZipEntry e : Collections.list(z.entries())) {
                List<List<String>> csv = data(new String(z.getInputStream(e).readAllBytes(), StandardCharsets.UTF_8));
                Set<String> names = csv.stream().skip(1).map(r -> r.get(CENTER_NAME)).collect(Collectors.toSet());
                if (names.size() != 1 || csv.stream().skip(1).anyMatch(r -> r.get(GST_NO).isEmpty())) bad.add(e.getName() + " " + names);
                else centers.put(names.iterator().next(), csv.size() - 1);
            }
        }
        log("▶ LG_SC003_TC_002 | " + f.getName() + " | files " + (centers.size() + bad.size()) + " | rows " + centers.values().stream().mapToInt(i -> i).sum() + " | most rows " + Collections.max(centers.values()) + " | " + CENTER_1 + " " + centers.get(CENTER_1));
        Assert.assertTrue(bad.isEmpty(), "❌ Files without one center / GST No: " + bad);
        Assert.assertTrue(centers.size() > 200, "❌ Only " + centers.size() + " centers");
        Assert.assertEquals(centers.get(CENTER_1), Integer.valueOf(rows), "❌ Rows of " + CENTER_1);
    }

    @Test(priority = 11, description = "LG_SC003_TC_003 — Download CSV")
    public void sc003_tc003_gridCsv() throws Exception {
        int rows = load(CENTER_1).size();
        File f = page.downloadGridCsv();
        Assert.assertNotNull(f, "❌ No file downloaded");
        List<List<String>> csv = data(Files.readString(f.toPath()));
        long taxable = csv.get(0).stream().filter("Taxable Value"::equals).count();
        // The file name is misspelt and the group names are not in the file: reported as UI points
        log("▶ LG_SC003_TC_003 | " + f.getName() + " | columns " + csv.get(0).size() + " | rows " + (csv.size() - 1) + " | columns named only \"Taxable Value\": " + taxable);
        Assert.assertEquals(csv.size() - 1, rows, "❌ Rows in the file");
        Assert.assertEquals(csv.get(0).size(), 58, "❌ Columns in the file");
    }

    // ════════════════ Table ════════════════
    @Test(priority = 12, description = "LG_SC004_TC_001 — Search, sorting, per page and pagination")
    public void sc004_tc001_searchSortPage() throws InterruptedException {
        List<List<String>> rows = load(CENTER_1);
        String child = rows.get(0).get(CHILD_ID);
        page.search(child);
        int found = page.getRowCount();
        log("▶ LG_SC004_TC_001 | search " + child + " | rows " + found);
        Assert.assertTrue(found > 0 && found < rows.size(), "❌ Search " + child);
        page.search("zzzqqq");
        Assert.assertEquals(page.getEmptyMessage(), "No matching records found", "❌ No-match message");
        page.search("");
        List<String> problems = new ArrayList<>();
        for (String col : Arrays.asList("Child Name", "Invoice Date/ Credit Note Date", "Child ID")) for (int i = 0; i < 2; i++) {
            boolean asc = page.sortBy(col).contains("asc");
            List<String> v = page.getRows(0).stream().map(r -> r.get(col)).collect(Collectors.toList());
            for (int k = 1; k < v.size(); k++) {
                int c = col.equals("Child ID") ? Double.compare(n(v.get(k - 1)), n(v.get(k))) : v.get(k - 1).compareToIgnoreCase(v.get(k));
                if ((asc ? c : -c) > 0) { problems.add(col + (asc ? " asc " : " desc ") + v.get(k - 1) + " / " + v.get(k)); break; }
            }
        }
        log("   order problems " + problems);
        page.setPageLength(25);
        Assert.assertEquals(page.getRowsOnPage(), 25, "❌ 25 per page");
        page.nextPage();
        Assert.assertEquals(page.getCurrentPage(), 2, "❌ Next page");
        page.previousPage();
        Assert.assertEquals(page.getCurrentPage(), 1, "❌ Previous page");
        Assert.assertTrue(problems.isEmpty(), "❌ Order: " + problems);
    }
}
