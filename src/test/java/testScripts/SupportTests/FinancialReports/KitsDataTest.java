package testScripts.SupportTests.FinancialReports;

import org.testng.Assert;
import org.testng.Reporter;
import org.testng.SkipException;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;
import pages.Navigations;
import pages.Support.FinancialReports.KitsDataPage;
import utils.BaseTest;

import java.io.File;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

// ═══════════════════════════════════════════════════════════════
// KITS DATA (GST FORMAT) (Support → Financial Reports → Kits Data(GST Format), /kit_finance_data) — read-only report
// Test cases: TC_Financial_Report_Dec2026.xlsx, sheet TC_KitsData (SC_001_TC_001–014), written from the live screen
// (03-Dec / 16-Dec-2026). Runs as Rakesh. Nothing is saved.
// Overrides: -DkitMonth=yyyy-MM-01 (data month, default last month), -DkitEmptyMonth=yyyy-MM-01 (month with no data).
// ═══════════════════════════════════════════════════════════════
public class KitsDataTest extends BaseTest {

    private static final List<String> SHOWN = Arrays.asList("Sales Receipt No", "Sales Receipt Date", "Memo", "Line Item",
            "Line Item Description", "Line Item Amount", "Line Item Tax Code", "Line Item Tax Amount", "Place of Supply");
    private static final List<String> NEVER = Arrays.asList("Customer", "Deposit To", "Global Tax Calculation", "Line Item Quantity",
            "Line Item Rate", "Line Item Class");
    private static final Map<String, Double> KIT_RATE = new LinkedHashMap<>();
    static {
        KIT_RATE.put("Book Set (HSN:490300)", 0.0);
        KIT_RATE.put("New Book-set (HSN:490300)", 0.0);
        KIT_RATE.put("Read-O-Stick and Learning Material (HSN:854370)", 18.0);
        KIT_RATE.put("Learning Toy (HSN:950300)", 5.0);
    }
    private static final DateTimeFormatter MON = DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH);
    private static final DateTimeFormatter MON_FILE = DateTimeFormatter.ofPattern("MMM_yyyy", Locale.ENGLISH);

    private final YearMonth lastMonth = YearMonth.now().minusMonths(1);
    private final String dataMonth = System.getProperty("kitMonth", lastMonth.atDay(1).toString());

    Navigations navigations;
    KitsDataPage page;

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
                navigations.goToKitsData();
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
        page = new KitsDataPage(driver);
        Assert.assertTrue(page.isPageLoaded(), "❌ Kits Data did not load");
    }

    private static double n(String s) {
        try { return Double.parseDouble(s.replace(",", "").trim()); } catch (Exception e) { return 0; }
    }

    private static String monthLabel(String iso) { return YearMonth.parse(iso.substring(0, 7)).format(MON); }

    @Test(priority = 1, description = "SC_001_TC_001 — Default view")
    public void sc001_tc001_defaultView() {
        Reporter.log("▶ SC_001_TC_001 — Default view", true);
        Assert.assertTrue(page.getMenuPaths().contains("Support > Financial Reports > Kits Data(GST Format)"), "❌ Menu: " + page.getMenuPaths());
        Assert.assertEquals(page.getHeading(), "Kits Data (GST Format)", "❌ Heading");
        List<String> values = page.getOptionValues(KitsDataPage.MONTH);
        List<String> expected = new ArrayList<>(Collections.singletonList(""));
        for (YearMonth m = YearMonth.now(); !m.isBefore(YearMonth.of(2025, 1)); m = m.minusMonths(1)) expected.add(m.atDay(1).toString());
        Reporter.log("   Months: " + page.getOptions(KitsDataPage.MONTH).size() + " | selected " + page.getSelectedText(KitsDataPage.MONTH) + " | " + page.getCountLine(), true);
        Assert.assertEquals(page.getOptions(KitsDataPage.MONTH).get(0), "--Select--", "❌ First option");
        Assert.assertEquals(values, expected, "❌ Month options (current month back to Jan 2025)");
        Assert.assertEquals(page.getSelectedValue(KitsDataPage.MONTH), lastMonth.atDay(1).toString(), "❌ Default month = last month");
        Assert.assertEquals(page.getGenerateButtonText(), "Generate Report", "❌ Generate Report button");
        Assert.assertEquals(page.getShownHeaders(), SHOWN, "❌ Visible columns");
        Assert.assertEquals(page.getNeverHeaders(), NEVER, "❌ Hidden columns");
        Assert.assertTrue(page.getExportButtons().get(0).startsWith("Download Report"), "❌ Download button " + page.getExportButtons());
        Assert.assertTrue(page.getInfoText().startsWith("Showing"), "❌ Info " + page.getInfoText());
        Assert.assertTrue(page.getCountLine().endsWith("for " + lastMonth.format(MON)), "❌ Count line " + page.getCountLine());
        Reporter.log("✅ SC_001_TC_001 PASSED", true);
    }

    @Test(priority = 2, description = "SC_001_TC_002 — Month filter")
    public void sc001_tc002_monthFilter() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_002 — Month filter", true);
        YearMonth m = YearMonth.now().minusMonths(2);
        page.generate(m.atDay(1).toString());
        List<Map<String, String>> rows = page.getRows(0);
        Set<String> months = rows.stream().map(r -> r.get("Sales Receipt Date").substring(0, 2) + "-" + r.get("Sales Receipt Date").substring(6)).collect(Collectors.toCollection(TreeSet::new));
        Reporter.log("   " + m.format(MON) + ": " + rows.size() + " rows | " + page.getCountLine() + " | date months " + months, true);
        Assert.assertEquals(page.getSelectedValue(KitsDataPage.MONTH), m.atDay(1).toString(), "❌ Month not kept");
        Assert.assertFalse(rows.isEmpty(), "❌ No data for " + m);
        Assert.assertEquals(months, Collections.singleton(String.format("%02d-%d", m.getMonthValue(), m.getYear())), "❌ Receipts outside " + m);
        Reporter.log("✅ SC_001_TC_002 PASSED", true);
    }

    @Test(priority = 3, description = "SC_001_TC_003 — Month with no data")
    public void sc001_tc003_monthWithNoData() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_003 — Month with no data", true);
        List<String> candidates = new ArrayList<>();
        String forced = System.getProperty("kitEmptyMonth", "");
        if (!forced.isEmpty()) candidates.add(forced);
        else for (YearMonth m = YearMonth.of(2025, 1); m.isBefore(YearMonth.now().minusMonths(1)); m = m.plusMonths(1)) candidates.add(m.atDay(1).toString());
        for (String m : candidates) {
            page.generate(m);
            if (page.getTotalCount() == 0) {
                Reporter.log("   " + m + ": " + page.getEmptyMessage() + " | " + page.getCountLine() + " | " + page.getInfoText(), true);
                Assert.assertEquals(page.getEmptyMessage(), "No data available in table", "❌ Empty message");
                Assert.assertTrue(page.getCountLine().startsWith("0 line items for " + monthLabel(m)), "❌ Count line " + page.getCountLine());
                Reporter.log("✅ SC_001_TC_003 PASSED", true);
                return;
            }
            Reporter.log("   " + m + ": " + page.getTotalCount() + " rows", true);
        }
        throw new SkipException("Every month Jan 2025 → " + lastMonth + " has kit data; pass -DkitEmptyMonth=");
    }

    @Test(priority = 4, description = "SC_001_TC_004 — --Select-- month")
    public void sc001_tc004_selectMonth() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_004 — --Select--", true);
        page.generate("");
        String sel = page.getSelectedValue(KitsDataPage.MONTH);
        Reporter.log("   After Generate with --Select--: month " + sel + " | " + page.getCountLine() + " (QueryLogs Q20: falls back to last month, no message)", true);
        Assert.assertTrue(sel.equals(lastMonth.atDay(1).toString()) || page.getContentText().matches("(?is).*select (a )?month.*"),
                "❌ Neither the last month nor a 'select a month' message: " + sel);
        Reporter.log("✅ SC_001_TC_004 PASSED", true);
    }

    @Test(priority = 5, description = "SC_001_TC_005 — Line items and tax codes")
    public void sc001_tc005_lineItemsAndTax() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_005 — Line items and tax codes", true);
        page.generate(dataMonth);
        List<Map<String, String>> rows = page.getRows(0);
        Map<String, Set<String>> codes = new TreeMap<>();
        List<String> bad = new ArrayList<>();
        for (Map<String, String> r : rows) {
            String item = r.get("Line Item"), code = r.get("Line Item Tax Code");
            codes.computeIfAbsent(item, k -> new TreeSet<>()).add(code);
            if (!KIT_RATE.containsKey(item)) { bad.add("unknown item " + item + " (" + r.get("Sales Receipt No") + ")"); continue; }
            double rate = KIT_RATE.get(item);
            boolean codeOk = rate == 0 ? code.startsWith("Exempt") : code.startsWith(String.format("%.1f%%", rate));
            if (!codeOk || !code.matches(".*\\b(IGST|GST)\\b.*")) bad.add(r.get("Sales Receipt No") + " " + item + " code " + code);
            double expTax = Math.round(n(r.get("Line Item Amount")) * rate) / 100.0;
            if (Math.abs(n(r.get("Line Item Tax Amount")) - expTax) > 0.011) bad.add(r.get("Sales Receipt No") + " " + item + " tax " + r.get("Line Item Tax Amount") + " ≠ " + expTax);
        }
        Reporter.log("   " + dataMonth + ": " + rows.size() + " rows | items / codes " + codes + " | problems " + bad.size() + " " + bad.stream().limit(10).collect(Collectors.toList()), true);
        Assert.assertFalse(rows.isEmpty(), "❌ No rows for " + dataMonth);
        Assert.assertTrue(bad.isEmpty(), "❌ Line item / tax problems: " + bad.stream().limit(15).collect(Collectors.toList()));
        Reporter.log("✅ SC_001_TC_005 PASSED", true);
    }

    @Test(priority = 6, description = "SC_001_TC_006 — Search")
    public void sc001_tc006_search() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_006 — Search", true);
        page.generate(dataMonth);
        String receipt = page.getRows(1).get(0).get("Sales Receipt No");
        page.search(receipt);
        List<Map<String, String>> rows = page.getRows(0);
        Reporter.log("   '" + receipt + "' → " + rows.size() + " rows", true);
        Assert.assertFalse(rows.isEmpty(), "❌ No rows for " + receipt);
        Assert.assertTrue(rows.stream().allMatch(r -> r.values().stream().anyMatch(v -> v.contains(receipt))), "❌ Non-matching rows");
        page.search("zzqq no such receipt");
        Assert.assertEquals(page.getRowCount(), 0, "❌ Rows for a non-existent text");
        Assert.assertEquals(page.getEmptyMessage(), "No matching records found", "❌ No-match message");
        Reporter.log("✅ SC_001_TC_006 PASSED", true);
    }

    @Test(priority = 7, description = "SC_001_TC_007 — Download Report")
    public void sc001_tc007_download() throws Exception {
        Reporter.log("▶ SC_001_TC_007 — Download Report", true);
        page.generate(dataMonth);
        int total = page.getTotalCount();
        String prefix = "Kit_Finance_Report_" + YearMonth.parse(dataMonth.substring(0, 7)).format(MON_FILE);
        File csv = page.downloadExport(prefix);
        Assert.assertNotNull(csv, "❌ No " + prefix + "*.csv downloaded");
        List<String> lines = Files.readAllLines(csv.toPath());
        long data = lines.stream().skip(1).filter(l -> !l.trim().isEmpty()).count();
        List<String> missing = page.getHeaders().stream().filter(h -> !lines.get(0).contains("\"" + h + "\"")).collect(Collectors.toList());
        Reporter.log("   " + csv.getName() + " | " + data + " data rows (grid " + total + ") | header " + lines.get(0) + " | missing " + missing, true);
        Assert.assertTrue(csv.getName().matches(prefix + "( \\(\\d+\\))?\\.csv"), "❌ File name " + csv.getName());
        Assert.assertEquals(data, total, "❌ CSV rows ≠ grid rows");
        Assert.assertTrue(missing.isEmpty(), "❌ CSV misses columns " + missing);
        Reporter.log("✅ SC_001_TC_007 PASSED", true);
    }

    @Test(priority = 8, description = "SC_001_TC_008 — Pagination / per page")
    public void sc001_tc008_pagination() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_008 — Pagination", true);
        page.generate(dataMonth);
        int total = page.getTotalCount();
        Reporter.log("   Default length " + page.getPageLength() + " | menu " + page.getLengthMenu() + " | " + page.getInfoText(), true);
        Assert.assertEquals(page.getLengthMenu(), "[10,25,50,100]", "❌ Per-page options");
        for (int len : new int[]{10, 25, 50, 100}) {
            page.setPageLength(len);
            Assert.assertEquals(page.getRowsOnPage(), Math.min(len, total), "❌ Rows on page for " + len);
        }
        page.setPageLength(10);
        Assert.assertTrue(total > 10, "❌ Not enough rows to page (" + total + ")");
        page.nextPage();
        Assert.assertEquals(page.getCurrentPage(), 2, "❌ Next");
        Assert.assertTrue(page.getInfoText().matches("Showing 11[–-]20 of [\\d,]+ entries"), "❌ Info " + page.getInfoText());
        page.previousPage();
        Assert.assertEquals(page.getCurrentPage(), 1, "❌ Previous");
        Reporter.log("   Default page length 20 is not in the per-page list (10 / 25 / 50 / 100)", true);
        Reporter.log("✅ SC_001_TC_008 PASSED", true);
    }

    @Test(priority = 9, description = "SC_001_TC_009 — Sorting")
    public void sc001_tc009_sorting() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_009 — Sorting", true);
        page.generate(dataMonth);
        for (String h : Arrays.asList("Sales Receipt No", "Sales Receipt Date", "Line Item Amount")) {
            for (String dir : Arrays.asList("asc", "desc")) {
                String order = page.sortBy(h);
                if (!order.contains("\"" + dir + "\"")) order = page.sortBy(h);
                List<String> col = page.getRows(0).stream().map(r -> r.get(h)).collect(Collectors.toList());
                List<String> sorted = new ArrayList<>(col);
                Comparator<String> cmp = h.equals("Line Item Amount") ? Comparator.comparingDouble(KitsDataTest::n)
                        : h.equals("Sales Receipt Date") ? Comparator.comparing(s -> s.length() == 10 ? s.substring(6) + s.substring(0, 2) + s.substring(3, 5) : s)
                        : Comparator.naturalOrder();
                sorted.sort(dir.equals("asc") ? cmp : cmp.reversed());
                Reporter.log("   " + h + " " + dir + " → order " + order + " | first " + col.subList(0, Math.min(3, col.size())), true);
                Assert.assertEquals(col, sorted, "❌ " + h + " not sorted " + dir);
            }
        }
        Reporter.log("✅ SC_001_TC_009 PASSED", true);
    }

    @Test(priority = 10, description = "SC_001_TC_010 — Date format")
    public void sc001_tc010_dateFormat() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_010 — Date format", true);
        page.generate(dataMonth);
        List<String> dates = page.getRows(0).stream().map(r -> r.get("Sales Receipt Date")).distinct().collect(Collectors.toList());
        Reporter.log("   Dates: " + dates.stream().limit(5).collect(Collectors.toList()) + " — MM-dd-yyyy (QueryLogs Q21)", true);
        Assert.assertTrue(dates.stream().allMatch(d -> d.matches("\\d{2}-\\d{2}-\\d{4}")), "❌ Date format " + dates);
        Reporter.log("✅ SC_001_TC_010 PASSED", true);
    }

    @Test(priority = 11, description = "SC_001_TC_011 — Access")
    public void sc001_tc011_access() {
        throw new SkipException("User without the Kits Data right not known (QueryLogs Q13)");
    }

    @Test(priority = 12, description = "SC_001_TC_012 — Kit lines on PI/ invoices")
    public void sc001_tc012_piInvoiceLines() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_012 — Kit lines on PI/ invoices", true);
        String month = System.getProperty("kitPiMonth", YearMonth.now().atDay(1).toString());
        page.generate(month);
        List<Map<String, String>> pi = page.getRows(0).stream().filter(r -> r.get("Sales Receipt No").startsWith("PI/")).collect(Collectors.toList());
        Reporter.log("   " + month + ": " + pi.size() + " PI/ lines | " + pi.stream().limit(6).map(r -> r.get("Sales Receipt No") + " " + r.get("Memo") + " " + r.get("Line Item") + " " + r.get("Line Item Amount")).collect(Collectors.toList()), true);
        if (pi.isEmpty()) throw new SkipException("No PI/ kit lines in " + month + "; pass -DkitPiMonth=");
        List<String> notKit = pi.stream().filter(r -> !KIT_RATE.containsKey(r.get("Line Item"))).map(r -> r.get("Sales Receipt No") + " " + r.get("Line Item")).collect(Collectors.toList());
        Assert.assertTrue(notKit.isEmpty(), "❌ Non-kit lines listed: " + notKit);
        Reporter.log("✅ SC_001_TC_012 PASSED (Account Statement comparison: manual)", true);
    }

    @Test(priority = 13, description = "SC_001_TC_013 — Tax Amount of exempt lines")
    public void sc001_tc013_exemptTaxAmount() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_013 — Exempt tax amount", true);
        page.generate(dataMonth);
        Map<String, Long> amounts = page.getRows(0).stream().filter(r -> r.get("Line Item Tax Code").startsWith("Exempt"))
                .collect(Collectors.groupingBy(r -> r.get("Line Item Tax Amount").isEmpty() ? "(blank)" : r.get("Line Item Tax Amount"), TreeMap::new, Collectors.counting()));
        Reporter.log("   Exempt lines by Tax Amount: " + amounts + " (QueryLogs Q34: blank instead of 0.00)", true);
        Assert.assertFalse(amounts.isEmpty(), "❌ No exempt lines");
        Assert.assertTrue(amounts.keySet().stream().allMatch(a -> a.equals("(blank)") || n(a) == 0), "❌ Exempt line with a tax amount: " + amounts);
        Reporter.log("✅ SC_001_TC_013 PASSED", true);
    }

    @Test(priority = 14, description = "SC_001_TC_014 — Line item count")
    public void sc001_tc014_lineItemCount() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_014 — Line item count", true);
        page.generate(dataMonth);
        String line = page.getCountLine();
        Reporter.log("   " + line + " | " + page.getInfoText(), true);
        Assert.assertEquals(line, String.format("%d line items for %s", page.getTotalCount(), monthLabel(dataMonth)), "❌ Count line");
        Assert.assertTrue(page.getInfoText().replace(",", "").endsWith(" of " + page.getTotalCount() + " entries"), "❌ Info " + page.getInfoText());
        Reporter.log("✅ SC_001_TC_014 PASSED", true);
    }
}
