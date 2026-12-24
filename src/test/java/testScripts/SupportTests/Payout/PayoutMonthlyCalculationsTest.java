package testScripts.SupportTests.Payout;

import org.testng.Assert;
import org.testng.Reporter;
import org.testng.annotations.Test;
import pages.Support.Payout.FinancialConfigurationsPage;
import pages.Support.Payout.PayoutMonthlyCalculationsPage;

import java.io.File;
import java.nio.file.Files;
import java.time.YearMonth;
import java.util.*;
import java.util.stream.Collectors;

import static pages.Support.Payout.PayoutMonthlyCalculationsPage.MONTH;

// ═══════════════════════════════════════════════════════════════
// FRANCHISE PAYOUT CALCULATION REPORT (Support → Payout → Franchise Monthly Calculations)
// Test cases: TC_Support_Payout.xlsx, sheet TC_MonthlyCalculations. Runs as Aijaz Ahmed. READ-ONLY.
// Not automated: MC_SC002_TC_007 (opening balance), MC_SC003_TC_001 / 002 ("Make this Payout Done": only on real 2023 payouts, not approved), MC_SC003_TC_003
// (regenerate: needs Backend_Update and approval), MC_SC004_TC_001 (user without the right).
// Overrides: -DmcMonth (sheet month with data, default 2026-10-01), -DmcLatest (latest month with data, default 2026-11-01).
// ═══════════════════════════════════════════════════════════════
public class PayoutMonthlyCalculationsTest extends PayoutBaseTest {

    private static final String SHEET_MONTH = System.getProperty("mcMonth", "2026-10-01"), LATEST = System.getProperty("mcLatest", "2026-11-01");
    private static final String QB = "P378", QB2 = "P322", CENTER = "Sector 122, Noida", CENTER_ID = "210";
    private static final List<String> ADD = Arrays.asList("OpeningBalance", "Non-GST Annual", "GST Annual", "Transport", "Non-GST Tuition Fee", "GST Tuition Fee",
            "Non-GST Adhoc Charges", "GST Adhoc Charges", "CSGT", "SGST", "IGST", "WelcomeKit", "Refunds", "Round Off", "Security");
    private static final List<String> SUB = Arrays.asList("PaymentsReceived", "TuitionCredits", "TuitionCredits CGST", "TuitionCredits SGST",
            "TuitionCredits IGST", "TransportCredits");
    // Modified By / Modified On are only for users with Backend_Update; Aijaz Ahmed does not have it
    private static final List<String> COLUMNS = Arrays.asList("Center Name", "Center QB Code", "Payout Completed", "Action");
    PayoutMonthlyCalculationsPage page;

    @Override protected String screenKey() { return "Payout Monthly Calculations"; }
    @Override protected String right() { return "Franchise_Franchise"; }

    @Override protected void open() throws Exception {
        navigations.goToPayoutMonthlyCalculations();
        page = new PayoutMonthlyCalculationsPage(driver);
        Assert.assertTrue(page.isPageLoaded(), "❌ Franchise Payout Calculation Report did not load");
    }

    private static void log(String s) { Reporter.log(s, true); }

    private static double n(String s) {
        String t = s.replace(",", "").trim();
        return t.isEmpty() || t.equals("-") ? 0 : Double.parseDouble(t);
    }

    private List<List<String>> sheet(String month, String qb) {
        page.selectMonth(month);
        String url = page.getSheetLink(qb), text = page.readSheet(url);
        Assert.assertTrue(text.startsWith("Name,ID,"), "❌ " + url + " is not the CSV sheet, it starts with: " + text.trim().substring(0, Math.min(80, text.trim().length())));
        return PayoutMonthlyCalculationsPage.parseCsv(text);
    }

    private static List<Map<String, String>> children(List<List<String>> s) {
        List<String> h = s.get(0);
        return s.stream().skip(1).filter(r -> r.size() == h.size() && r.get(1).matches("\\d+")).map(r -> {
            Map<String, String> m = new HashMap<>();
            for (int i = 0; i < h.size(); i++) m.put(h.get(i), r.get(i));
            return m;
        }).collect(Collectors.toList());
    }

    /** Value (2nd column) of the first row whose label starts with the text */
    private static double val(List<List<String>> s, String label) {
        return n(s.stream().filter(r -> r.size() > 1 && r.get(0).startsWith(label)).findFirst().orElseThrow(() -> new AssertionError("❌ No line " + label)).get(1));
    }

    // ════════════════ List ════════════════
    @Test(priority = 1, description = "MC_SC001_TC_001 — Default view")
    public void sc001_tc001_defaultView() {
        log("▶ MC_SC001_TC_001 | menu " + page.getMenuPaths() + " | " + page.getSelectedText(MONTH) + " | " + page.getHeaders() + " | rows " + page.getTotalCount());
        Assert.assertEquals(page.getHeading(), "Franchise Payout Calculation Report", "❌ Heading");
        Assert.assertEquals(page.getSelectedValue(MONTH), YearMonth.now() + "-01", "❌ Default month = current month");
        Assert.assertEquals(page.getHeaders(), COLUMNS, "❌ Columns");
        Assert.assertEquals(page.getPageLength(), 10, "❌ Rows per page");
        Assert.assertTrue(page.getExportButtons().get(0).startsWith("Download Report"), "❌ Download Report button");
        List<String> months = page.getOptionValues(MONTH);
        Assert.assertEquals(months.get(0), "2023-07-01", "❌ First month");
        Assert.assertEquals(months.get(months.size() - 1), YearMonth.now() + "-01", "❌ Last month");
    }

    @Test(priority = 2, description = "MC_SC001_TC_002 — Month filter")
    public void sc001_tc002_monthFilter() {
        page.selectMonth(LATEST);
        List<Map<String, String>> rows = page.getRows(0);
        Map<String, Long> done = rows.stream().collect(Collectors.groupingBy(r -> r.get("Payout Completed"), Collectors.counting()));
        log("▶ MC_SC001_TC_002 | " + LATEST + " | " + page.getHeaders() + " | rows " + rows.size() + " " + done);
        Assert.assertTrue(rows.size() > 100, "❌ Too few centers: " + rows.size());
        Assert.assertTrue(Arrays.asList("Yes", "No").containsAll(done.keySet()), "❌ Payout Completed values " + done);
        page.selectMonth("2023-07-01");
        Assert.assertEquals(page.getEmptyMessage(), "No data available in table", "❌ Empty month message");
    }

    @Test(priority = 3, description = "MC_SC001_TC_003 — Search, sorting and pagination")
    public void sc001_tc003_searchSortPage() throws InterruptedException {
        page.selectMonth(LATEST);
        page.search(QB);
        List<Map<String, String>> r = page.getRows(0);
        Assert.assertEquals(r.size(), 1, "❌ Search " + QB + ": " + r);
        Assert.assertEquals(r.get(0).get("Center Name"), CENTER, "❌ Center of " + QB);
        page.search("zzzqqq");
        Assert.assertEquals(page.getEmptyMessage(), "No matching records found", "❌ No-match message");
        page.search("");
        for (String col : Arrays.asList("Center Name", "Center QB Code")) for (int i = 0; i < 2; i++) {
            boolean asc = page.sortBy(col).contains("asc");
            List<String> v = page.getRows(0).stream().map(x -> x.get(col).toLowerCase()).collect(Collectors.toList()), bad = new ArrayList<>();
            for (int k = 1; k < v.size(); k++) if ((asc ? 1 : -1) * v.get(k - 1).compareTo(v.get(k)) > 0) bad.add(v.get(k - 1) + " / " + v.get(k));
            log("▶ MC_SC001_TC_003 | " + col + (asc ? " asc" : " desc") + " | out of order " + bad);
            Assert.assertTrue(bad.isEmpty(), "❌ " + col + " order: " + bad);
        }
        page.nextPage();
        Assert.assertEquals(page.getCurrentPage(), 2, "❌ Next page");
        page.previousPage();
        Assert.assertEquals(page.getCurrentPage(), 1, "❌ Previous page");
    }

    @Test(priority = 4, description = "MC_SC001_TC_004 — Download Report")
    public void sc001_tc004_download() throws Exception {
        page.selectMonth(LATEST);
        int rows = page.getTotalCount();
        File f = page.downloadExport("Franchise_Settlement_Calculation_Report_");
        Assert.assertNotNull(f, "❌ No file downloaded");
        List<String> l = Files.readAllLines(f.toPath());
        log("▶ MC_SC001_TC_004 | " + f.getName() + " | " + l.get(0) + " | rows " + (l.size() - 1));
        Assert.assertTrue(f.getName().matches("Franchise_Settlement_Calculation_Report_\\d{2}_\\d{2}_\\d{4}.*\\.csv"), "❌ File name " + f.getName());
        Assert.assertEquals(l.size() - 1, rows, "❌ Rows in the file");
        // An empty Action column in the file is reported as a UI suggestion
        Assert.assertTrue(l.get(0).replace("\uFEFF", "").startsWith("\"Center Name\",\"Center QB Code\",\"Payout Completed\""), "❌ Columns in the file");
    }

    @Test(priority = 5, description = "MC_SC001_TC_005 — Modified By and Modified On are hidden without Backend_Update")
    public void sc001_tc005_modifiedColumns() {
        for (String m : Arrays.asList(LATEST, SHEET_MONTH, "2023-08-01")) {
            page.selectMonth(m);
            log("▶ MC_SC001_TC_005 | " + m + " | " + page.getHeaders());
            Assert.assertEquals(page.getHeaders(), COLUMNS, "❌ Columns in " + m);
        }
    }

    // The icon is only counted, never clicked
    @Test(priority = 6, description = "MC_SC001_TC_006 — Rows with the Make this Payout Done icon")
    public void sc001_tc006_payoutDoneIcon() {
        for (String m : Arrays.asList("2023-08-01", LATEST)) {
            page.selectMonth(m);
            long no = page.getRows(0).stream().filter(r -> r.get("Payout Completed").equals("No")).count();
            int icons = page.countRowsWith("a.mark_completed");
            log("▶ MC_SC001_TC_006 | " + m + " | Payout Completed = No " + no + " | rows with the icon " + icons);
            Assert.assertEquals(icons, no, "❌ The icon must be only on rows with No, " + m);
        }
    }

    // ════════════════ Calculation sheet ════════════════
    @Test(priority = 7, description = "MC_SC002_TC_001 — Sheet of the latest month opens")
    public void sc002_tc001_latestSheet() {
        page.selectMonth(LATEST);
        List<String> links = page.getAllSheetLinks();
        Map<String, Long> folders = links.stream().collect(Collectors.groupingBy(u -> u.replaceAll("[^/]+$", ""), Collectors.counting()));
        log("▶ MC_SC002_TC_001 | " + LATEST + " | sheet folders " + folders);
        Assert.assertFalse(links.contains(""), "❌ A center has no sheet link");
        List<String> bad = new ArrayList<>();
        for (int i : new int[]{0, links.size() / 2, links.size() - 1}) if (!page.readSheet(links.get(i)).startsWith("Name,ID,")) bad.add(links.get(i));
        Assert.assertTrue(bad.isEmpty(), "❌ Links that do not open the CSV sheet (QueryLogs Q21): " + bad);
    }

    @Test(priority = 8, description = "MC_SC002_TC_002 — Content of the sheet")
    public void sc002_tc002_sheetContent() {
        List<List<String>> s = sheet(SHEET_MONTH, QB);
        List<Map<String, String>> kids = children(s);
        Set<String> labels = s.stream().map(r -> r.get(0)).collect(Collectors.toSet());
        log("▶ MC_SC002_TC_002 | " + SHEET_MONTH + " " + QB + " | children " + kids.size() + " | columns " + s.get(0));
        Assert.assertTrue(kids.size() > 0, "❌ No child rows");
        for (Map<String, String> k : kids) Assert.assertEquals(k.get("P0"), QB, "❌ Child of another center: " + k.get("ID"));
        Assert.assertTrue(s.get(0).containsAll(ADD) && s.get(0).containsAll(SUB) && s.get(0).contains("ClosingBalance"), "❌ Missing amount columns");
        for (String x : Arrays.asList("Total Receipts", "Net Revenue for sharing", "Franchisee Share of Revenue", "Net Amount Payable before GST", "Net Amount Payable After GST",
                "Invoice from Footprints Childcare Pvt. Ltd. To Franchisee", "Invoice from Footprints Preschools and Daycare Pvt. Ltd. To Franchisee", "Welcome Kits Invoice"))
            Assert.assertTrue(labels.contains(x), "❌ Missing section " + x);
    }

    // Formula from the payout document; fits all 380 rows of the 4 sheets read on 2026-12-24. WelcomeKit already includes the kit GST.
    @Test(priority = 9, description = "MC_SC002_TC_003 — Closing balance of every child")
    public void sc002_tc003_childBalance() {
        List<Map<String, String>> kids = children(sheet(SHEET_MONTH, QB));
        Assert.assertFalse(kids.isEmpty(), "❌ No child rows");
        List<String> bad = new ArrayList<>();
        for (Map<String, String> k : kids) {
            double c = ADD.stream().mapToDouble(x -> n(k.get(x))).sum() - SUB.stream().mapToDouble(x -> n(k.get(x))).sum();
            if (Math.abs(c - n(k.get("ClosingBalance"))) > 0.02) bad.add(k.get("ID") + " " + k.get("ClosingBalance") + " expected " + String.format("%.2f", c));
        }
        log("▶ MC_SC002_TC_003 | children " + kids.size() + " | wrong " + bad);
        Assert.assertTrue(bad.isEmpty(), "❌ Closing balance: " + bad);
    }

    private static double sum(List<Map<String, String>> kids, String... columns) {
        return kids.stream().mapToDouble(k -> Arrays.stream(columns).mapToDouble(c -> n(k.get(c))).sum()).sum();
    }

    private static void check(List<String> bad, String what, double shown, double expected) {
        if (Math.abs(shown - expected) > 0.03) bad.add(String.format("%s: %.2f, expected %.2f", what, shown, expected));
    }

    // Formulas: payout document FRANCHISE_PAYOUT_SCREENS.md, Screen 4
    @Test(priority = 10, description = "MC_SC002_TC_004 — Payout summary")
    public void sc002_tc004_summary() throws Exception {
        List<String> bad = new ArrayList<>();
        double pctOfQb = 0;
        for (String qb : Arrays.asList(QB, QB2)) {
            List<List<String>> s = sheet(SHEET_MONTH, qb);
            List<Map<String, String>> kids = children(s);
            double net = val(s, "Net Receipts"), revenue = val(s, "Net Revenue for sharing"), kit = -val(s, "Less: Welcome Kit"), gst = -val(s, "Less: GST [");
            check(bad, qb + " Total Receipts", val(s, "Total Receipts"), sum(kids, "PaymentsReceived"));
            check(bad, qb + " Net Receipts", net, val(s, "Total Receipts") - sum(kids, "Refunds"));
            check(bad, qb + " Kit charges", kit, sum(kids, "WelcomeKit"));
            check(bad, qb + " Kit GST", -val(s, "Less: Kit GST"), sum(kids, "Kit CGST", "Kit SGST", "Kit IGST"));
            // A 0 transport line is not a bug (user, 2026-12-24, Q44): only logged
            log("   " + qb + " | children transport " + sum(kids, "Transport") + " | Less: Transport fee " + val(s, "Less: Transport fee"));
            check(bad, qb + " GST", gst, sum(kids, "CSGT", "SGST", "IGST"));
            // Kit GST is deducted although it is already in the kit charges: reported, QueryLogs Q45
            check(bad, qb + " Net Revenue for sharing", revenue, net - kit + val(s, "Less: Kit GST") + val(s, "Less: Transport fee") - gst);
            List<String> share = s.stream().filter(r -> r.get(0).endsWith("% Footprints Share")).findFirst().orElseThrow();
            double pct = n(share.get(0).replaceAll("%.*", "")), fr = val(s, "Franchisee Share of Revenue");
            if (qb.equals(QB)) pctOfQb = pct;
            check(bad, qb + " Footprints Share", n(share.get(1)), revenue * pct / 100);
            check(bad, qb + " Franchisee Share", fr, revenue - n(share.get(1)));
            check(bad, qb + " Kit share 12.75%", val(s, "Add: Welcome Kit"), kit * 0.1275);
            check(bad, qb + " Amount Payable before other Reimbursement Expenses", val(s, "Amount Payable before other"), fr + val(s, "Add: Welcome Kit") + val(s, "Add: Transport Fee") + val(s, "Add: CGST"));
            log("▶ MC_SC002_TC_004 | " + qb + " | revenue " + revenue + " | share " + pct + "% | kit GST " + val(s, "Less: Kit GST") + " | problems so far " + bad);
        }
        navigations.goToPayoutFinancialConfigurations();
        FinancialConfigurationsPage fc = new FinancialConfigurationsPage(driver);
        fc.isPageLoaded();
        String configured = fc.getCenter(CENTER_ID).get("Total Share %");
        check(bad, QB + " share % vs Financial Configurations", pctOfQb, n(configured.replace("%", "")));
        Assert.assertTrue(bad.isEmpty(), "❌ " + bad);
    }

    // Rounded to whole rupees: IPR = revenue x FP Childcare %, +12% GST; Admission Service Fee = revenue x FP Preschools and Daycare %
    @Test(priority = 11, description = "MC_SC002_TC_005 step 2 — Service invoices vs the configured shares")
    public void sc002_tc005_serviceInvoices() throws Exception {
        List<List<String>> s = sheet(SHEET_MONTH, QB);
        double revenue = val(s, "Net Revenue for sharing");
        List<String> ipr = s.stream().filter(r -> r.get(0).startsWith("IPR")).findFirst().orElseThrow();
        List<String> fee = s.stream().filter(r -> r.get(0).matches("Adi?mission Service Fee")).findFirst().orElseThrow();
        navigations.goToPayoutFinancialConfigurations();
        FinancialConfigurationsPage fc = new FinancialConfigurationsPage(driver);
        fc.isPageLoaded();
        Map<String, String> c = fc.getCenter(CENTER_ID);
        double a = n(c.get("FP Childcare Share %").replace("%", "")), b = n(c.get("FP Preschools and Daycare Share %").replace("%", ""));
        log("▶ MC_SC002_TC_005 | " + QB + " | shares " + a + " / " + b + " | " + ipr + " | " + fee);
        List<String> bad = new ArrayList<>();
        check(bad, "IPR amount", n(ipr.get(2)), Math.round(revenue * a / 100));
        check(bad, "IPR GST", n(ipr.get(3)), Math.round(n(ipr.get(2)) * 12 / 100));
        check(bad, "IPR Inc. GST", n(ipr.get(4)), n(ipr.get(2)) + n(ipr.get(3)));
        check(bad, "Admission Service Fee", n(fee.get(2)), Math.round(revenue * b / 100));
        Assert.assertTrue(bad.isEmpty(), "❌ " + bad);
    }

    @Test(priority = 12, description = "MC_SC002_TC_005 — Final Total: Amount + GST = Inc. GST")
    public void sc002_tc005_finalTotal() {
        List<String> bad = new ArrayList<>();
        for (String qb : Arrays.asList(QB, QB2)) for (String m : Arrays.asList(SHEET_MONTH, java.time.LocalDate.parse(SHEET_MONTH).minusMonths(1).toString())) {
            List<List<String>> s = sheet(m, qb);
            List<String> t = s.stream().filter(r -> r.get(0).equals("Total")).reduce((a, b) -> b).orElseThrow();
            List<String> books = s.stream().filter(r -> r.get(0).equals("Book Sets")).findFirst().orElseThrow();
            log("▶ MC_SC002_TC_005 | " + m + " " + qb + " | " + t + " | Book Sets " + books.get(2));
            if (Math.abs(n(t.get(2)) + n(t.get(3)) - n(t.get(4))) > 0.02) bad.add(m + " " + qb + ": " + t.get(2) + " + " + t.get(3) + " but " + t.get(4));
        }
        Assert.assertTrue(bad.isEmpty(), "❌ Final Total (QueryLogs Q20): " + bad);
    }

    @Test(priority = 13, description = "MC_SC002_TC_006 — Reconciliation")
    public void sc002_tc006_reconciliation() {
        List<String> bad = new ArrayList<>();
        for (String qb : Arrays.asList(QB, QB2)) {
            List<List<String>> s = sheet(SHEET_MONTH, qb);
            double service = s.stream().filter(r -> r.get(0).startsWith("IPR") || r.get(0).matches("Adi?mission Service Fee")).mapToDouble(r -> n(r.get(4))).sum();
            double invoicing = val(s, "Less: Total Invoicing");
            log("▶ MC_SC002_TC_006 | " + qb + " | Total Invoicing " + invoicing + " | service invoices " + service + " | Difference " + val(s, "Difference"));
            check(bad, qb + " Total Invoicing (QueryLogs Q46)", invoicing, service - val(s, "Less: Welcome Kit"));
        }
        Assert.assertTrue(bad.isEmpty(), "❌ " + bad);
    }

    // The link is hidden on every row (QueryLogs Q24): what the page answers is recorded
    @Test(priority = 14, description = "MC_SC003_TC_004 — Hidden Franchise Calculation Report page (recorded)")
    public void sc003_tc004_hiddenReport() {
        page.selectMonth(LATEST);
        int visible = page.countRowsWith("a[title='Franchise Calculation Report']:not(.hide)"), regen = page.countRowsWith(".regenrate_it");
        String t = page.openAndGetText("https://test-franchise.footprintseducation.in/franchise_monthly_calculation?settlement_date=" + LATEST + "&center_id=" + CENTER_ID);
        log("▶ MC_SC003_TC_004 | visible links " + visible + " | regenerate icons " + regen + " | page: " + t.substring(0, Math.min(160, t.length())));
        Assert.assertEquals(visible, 0, "❌ The hidden link is now visible: update the test case");
        Assert.assertEquals(regen, 0, "❌ The regenerate icon is now shown: MC_SC003_TC_003 can be automated");
    }
}
