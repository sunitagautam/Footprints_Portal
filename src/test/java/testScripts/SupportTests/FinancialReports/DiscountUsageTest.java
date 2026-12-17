package testScripts.SupportTests.FinancialReports;

import org.testng.Assert;
import org.testng.Reporter;
import org.testng.SkipException;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;
import pages.Navigations;
import pages.Support.FinancialReports.DiscountUsagePage;
import utils.BaseTest;

import java.io.File;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

// ═══════════════════════════════════════════════════════════════
// DISCOUNT USAGE REPORT (Support → Financial Reports → Discount Usage Report, /discount_usage) — read-only report
// Test cases: TC_Financial_Report_Dec2026.xlsx, sheet TC_DiscountUsageReport (SC_001_TC_001–019), from
// TC_Financial_Reports.xlsx updated to the live screen (03-Dec-2026). Runs as Rakesh. Nothing is saved: the Apply
// Management Discount popup is opened and submitted empty (validation only); applying a coupon (TC_016 / TC_017) and
// "Sync from ChargeBee" (QueryLogs Q17) are not done.
// Overrides: -DduCenter="Sector 122, Noida".
// ═══════════════════════════════════════════════════════════════
public class DiscountUsageTest extends BaseTest {

    private static final List<String> COLUMNS = Arrays.asList("Child Name", "Child ID", "Admission Date", "Centre Name", "Monthly Discount Title",
            "Monthly Discount", "Monthly Discount Amount", "Annual Discount Title", "Annual Discount", "Annual Discount Amount",
            "Reference (Staff/Sibling)", "Reference Type", "Total Discount", "Management Coupon Comment", "Expiry Date");
    // Download Data = the 15 grid columns + 4 plan / coupon columns (header "Monthly Discount  Amount" has a double space)
    private static final List<String> CSV_EXTRA = Arrays.asList("Monthly Plan", "Monthly Coupon", "Yearly Plan", "Yearly Coupon");
    private static final Map<String, String> TYPES = new LinkedHashMap<>();
    static {
        TYPES.put("Single Parent", "Single Parent");
        TYPES.put("Sibling", "Sibling");
        TYPES.put("Staff", "Staff");
        TYPES.put("MGMT", "Management Quota New");
        TYPES.put("Management Quota", "Management Quota Old");
    }
    private final String center = System.getProperty("duCenter", "Sector 122, Noida");

    Navigations navigations;
    DiscountUsagePage page;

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
                navigations.goToDiscountUsage();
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
        page = new DiscountUsagePage(driver);
        Assert.assertTrue(page.isPageLoaded(), "❌ Discount Usage Report did not load");
        if (!page.getSelectedValue(DiscountUsagePage.BILLING).isEmpty() || !page.getSelectedText(DiscountUsagePage.TYPE).isEmpty()
                || !page.getSelectedValue(DiscountUsagePage.CENTER).isEmpty())
            page.filter("", Collections.emptyList(), "");
    }

    private static double n(String s) {
        try { return Double.parseDouble(s.replaceAll("[^\\d.\\-]", "")); } catch (Exception e) { return 0; }
    }

    private Map<String, Long> count(List<Map<String, String>> rows, String col) {
        return rows.stream().collect(Collectors.groupingBy(r -> r.get(col), TreeMap::new, Collectors.counting()));
    }

    @Test(priority = 1, description = "SC_001_TC_001 — Default view")
    public void sc001_tc001_defaultView() {
        Reporter.log("▶ SC_001_TC_001 — Default view", true);
        Assert.assertTrue(page.getMenuPaths().contains("Support > Financial Reports > Discount Usage Report"), "❌ Menu: " + page.getMenuPaths());
        Assert.assertEquals(page.getHeading(), "Discount Usage Report", "❌ Heading");
        Reporter.log("   Notes " + page.getNotes() + " | totals '" + page.getTotals() + "' | " + page.getInfoText() + " | export " + page.getExportButtons(), true);
        Assert.assertEquals(page.getOptions(DiscountUsagePage.BILLING), Arrays.asList("All", "Monthly", "Annual"), "❌ Billing Type options");
        Assert.assertEquals(page.getSelectedText(DiscountUsagePage.BILLING), "All", "❌ Billing Type default");
        Assert.assertEquals(page.getOptions(DiscountUsagePage.TYPE), new ArrayList<>(TYPES.values()), "❌ Discount Type options");
        Assert.assertEquals(page.getSelectedText(DiscountUsagePage.TYPE), "", "❌ Discount Type default (No Filters)");
        Assert.assertEquals(page.getSelectedText(DiscountUsagePage.CENTER), "ALL", "❌ Center default");
        Assert.assertEquals(page.getManagementButtonState(), "disabled|Please select center first to apply management discount", "❌ Apply Management Discount button (ALL centres)");
        // The table defines 19 columns: the 15 below + 4 plan / coupon columns used only by the export
        List<String> headers = page.getHeaders();
        Reporter.log("   Columns " + headers + " | never " + page.getNeverHeaders(), true);
        List<String> missingCols = COLUMNS.stream().filter(c -> !headers.contains(c)).collect(Collectors.toList());
        Assert.assertTrue(missingCols.isEmpty(), "❌ Columns missing " + missingCols);
        Assert.assertTrue(headers.containsAll(CSV_EXTRA), "❌ Export-only columns " + CSV_EXTRA);
        Assert.assertTrue(page.getExportButtons().get(0).startsWith("Download Data"), "❌ Download Data button");
        Assert.assertEquals(page.getPageLength(), 20, "❌ Page length");
        Reporter.log("   Totals for ALL centres: " + page.getTotals() + " (03-Dec: shown only for one centre)", true);
        Reporter.log("✅ SC_001_TC_001 PASSED", true);
    }

    @Test(priority = 2, description = "SC_001_TC_002 — Filter + no data")
    public void sc001_tc002_filterNoData() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_002 — Filter + no data", true);
        page.filter("Annual", Collections.singletonList("MGMT"), "");
        int rows = page.getTotalCount();
        Reporter.log("   Annual + Management Quota New: " + rows + " rows | " + page.getEmptyMessage(), true);
        Assert.assertEquals(page.getSelectedText(DiscountUsagePage.BILLING), "Annual", "❌ Billing not kept");
        Assert.assertEquals(page.getSelectedText(DiscountUsagePage.TYPE), "Management Quota New", "❌ Type not kept");
        if (rows == 0) Assert.assertEquals(page.getEmptyMessage(), "No data available in table", "❌ Empty message");
        else Assert.assertTrue(page.getRows(0).stream().allMatch(r -> !r.get("Annual Discount Title").isEmpty()), "❌ Rows without an annual discount");
        Reporter.log("✅ SC_001_TC_002 PASSED", true);
    }

    @Test(priority = 3, description = "SC_001_TC_003 — Billing Type")
    public void sc001_tc003_billingType() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_003 — Billing Type", true);
        int all = page.getTotalCount();
        for (String b : Arrays.asList("Monthly", "Annual")) {
            page.filter(b, Collections.emptyList(), "");
            List<Map<String, String>> rows = page.getRows(0);
            long without = rows.stream().filter(r -> r.get(b + " Discount Title").isEmpty()).count();
            Reporter.log("   " + b + ": " + rows.size() + " of " + all + " | rows without a " + b.toLowerCase() + " discount: " + without, true);
            Assert.assertTrue(rows.size() > 0 && rows.size() <= all, "❌ Count for " + b);
            Assert.assertEquals(without, 0, "❌ " + b + " rows without a " + b.toLowerCase() + " discount title");
        }
        Reporter.log("✅ SC_001_TC_003 PASSED", true);
    }

    @Test(priority = 4, description = "SC_001_TC_004 — Discount Type")
    public void sc001_tc004_discountType() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_004 — Discount Type", true);
        int all = page.getTotalCount();
        int sum = 0;
        for (Map.Entry<String, String> t : TYPES.entrySet()) {
            page.filter("", Collections.singletonList(t.getKey()), "");
            List<Map<String, String>> rows = page.getRows(0);
            sum += rows.size();
            Reporter.log("   " + t.getValue() + ": " + rows.size() + " | Reference Type " + count(rows, "Reference Type") + " | monthly titles " + count(rows, "Monthly Discount Title").keySet().stream().limit(6).collect(Collectors.toList()), true);
            Assert.assertEquals(page.getSelectedText(DiscountUsagePage.TYPE), t.getValue(), "❌ Type not kept");
            Assert.assertTrue(rows.size() <= all, "❌ More rows than ALL");
            Assert.assertTrue(rows.stream().allMatch(r -> r.get("Reference Type").equals(t.getKey())), "❌ " + t.getValue() + " lists other types: " + count(rows, "Reference Type"));
        }
        page.filter("", new ArrayList<>(TYPES.keySet()), "");
        Reporter.log("   All five ticked: " + page.getTotalCount() + " (sum of single types " + sum + ", no filter " + all + ")", true);
        Assert.assertEquals(page.getTotalCount(), sum, "❌ Several types ≠ sum of single types");
        Reporter.log("✅ SC_001_TC_004 PASSED", true);
    }

    @Test(priority = 5, description = "SC_001_TC_005 — Center filter + totals")
    public void sc001_tc005_centerTotals() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_005 — Center filter + totals", true);
        page.filter("", Collections.emptyList(), center);
        Set<String> centres = page.getRows(0).stream().map(r -> r.get("Centre Name")).collect(Collectors.toSet());
        Reporter.log("   " + center + ": " + page.getTotalCount() + " rows | " + page.getTotals() + " | centres " + centres, true);
        Assert.assertEquals(page.getSelectedText(DiscountUsagePage.CENTER), center, "❌ Centre not kept");
        Assert.assertEquals(centres, Collections.singleton(center), "❌ Other centres");
        Assert.assertTrue(page.getTotals().matches("Total admissions ?: ?[\\d,]+ \\| Total discounted admissions ?: ?[\\d,]+ \\([\\d.]+%\\) \\| Total discount ?: ?[\\d,.]+"), "❌ Totals " + page.getTotals());
        Reporter.log("✅ SC_001_TC_005 PASSED", true);
    }

    private double[] totals() {
        Matcher m = Pattern.compile("Total admissions ?: ?([\\d,]+) \\| Total discounted admissions ?: ?([\\d,]+) \\(([\\d.]+)%\\) \\| Total discount ?: ?([\\d,.]+)").matcher(page.getTotals());
        Assert.assertTrue(m.find(), "❌ Totals " + page.getTotals());
        return new double[]{n(m.group(1)), n(m.group(2)), n(m.group(3)), n(m.group(4))};
    }

    @Test(priority = 6, description = "SC_001_TC_006 — Total admissions")
    public void sc001_tc006_totalAdmissions() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_006 — Total admissions", true);
        page.filter("", Collections.emptyList(), center);
        double[] t = totals();
        Reporter.log("   " + center + ": Total admissions " + (int) t[0] + " ≥ discounted rows " + page.getTotalCount(), true);
        Assert.assertTrue(t[0] >= page.getTotalCount(), "❌ Total admissions below the discounted rows");
        Reporter.log("✅ SC_001_TC_006 PASSED (comparison with the centre's active admissions: manual)", true);
    }

    @Test(priority = 7, description = "SC_001_TC_007 — Total discounted admissions %")
    public void sc001_tc007_discountedPercent() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_007 — Discounted %", true);
        page.filter("", Collections.emptyList(), center);
        double[] t = totals();
        long children = page.getRows(0).stream().map(r -> r.get("Child ID")).distinct().count();
        double pct = Math.round(t[1] / t[0] * 10000) / 100.0;
        Reporter.log("   " + (int) t[1] + " discounted (" + t[2] + "%) | grid " + page.getTotalCount() + " rows, " + children + " children | computed " + pct + "%", true);
        Assert.assertEquals((long) t[1], children, "❌ Discounted admissions ≠ children in the grid");
        Assert.assertEquals(t[2], pct, 0.011, "❌ Percentage");
        Reporter.log("✅ SC_001_TC_007 PASSED", true);
    }

    @Test(priority = 8, description = "SC_001_TC_008 — Total discount")
    public void sc001_tc008_totalDiscount() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_008 — Total discount", true);
        page.filter("", Collections.emptyList(), center);
        double[] t = totals();
        List<Map<String, String>> rows = page.getRows(0);
        double amounts = rows.stream().mapToDouble(r -> n(r.get("Monthly Discount Amount")) + n(r.get("Annual Discount Amount"))).sum();
        double totalCol = rows.stream().mapToDouble(r -> n(r.get("Total Discount"))).sum();
        Reporter.log("   Total discount " + t[3] + " | Σ monthly + annual amounts " + amounts + " | Σ Total Discount column " + totalCol, true);
        Assert.assertTrue(Math.abs(t[3] - amounts) < 0.01 || Math.abs(t[3] - totalCol) < 0.01, "❌ Total discount ≠ sum of the rows");
        Reporter.log("✅ SC_001_TC_008 PASSED", true);
    }

    @Test(priority = 9, description = "SC_001_TC_009 — Search")
    public void sc001_tc009_search() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_009 — Search", true);
        Map<String, String> r = page.getRows(1).get(0);
        for (String key : Arrays.asList(r.get("Child Name"), r.get("Child ID"))) {
            page.search(key);
            Reporter.log("   '" + key + "' → " + page.getRowCount(), true);
            Assert.assertTrue(page.getRowCount() > 0, "❌ No rows for " + key);
            Assert.assertTrue(page.getRows(0).stream().allMatch(x -> x.values().stream().anyMatch(v -> v.contains(key))), "❌ Non-matching rows for " + key);
        }
        page.search("zzqq no such child");
        Assert.assertEquals(page.getEmptyMessage(), "No matching records found", "❌ No-match message");
        Reporter.log("✅ SC_001_TC_009 PASSED", true);
    }

    @Test(priority = 10, description = "SC_001_TC_010 — Download Data")
    public void sc001_tc010_download() throws Exception {
        Reporter.log("▶ SC_001_TC_010 — Download Data", true);
        page.filter("", Collections.emptyList(), center);
        int rows = page.getTotalCount();
        File f = page.downloadExport("discount_usage_report_");
        Assert.assertNotNull(f, "❌ No discount_usage_report_*.csv");
        List<String> lines = Files.readAllLines(f.toPath()).stream().filter(l -> !l.trim().isEmpty()).collect(Collectors.toList());
        String header = lines.get(0).replaceAll("\\s+", " ");
        List<String> expected = new ArrayList<>(COLUMNS); expected.addAll(CSV_EXTRA);
        List<String> missing = expected.stream().filter(c -> !header.contains("\"" + c + "\"")).collect(Collectors.toList());
        if (lines.get(0).contains("Monthly Discount  Amount")) Reporter.log("   ⚠ CSV header \"Monthly Discount  Amount\" has a double space (UI)", true);
        String stamp = LocalDate.now().format(DateTimeFormatter.ofPattern("yyyy_MMM_dd", Locale.ENGLISH));
        Reporter.log("   " + f.getName() + " | " + (lines.size() - 1) + " lines (grid " + rows + ") | header " + lines.get(0) + " | missing " + missing, true);
        Assert.assertTrue(f.getName().startsWith("discount_usage_report_" + stamp + "_"), "❌ File name " + f.getName());
        Assert.assertEquals(lines.size() - 1, rows, "❌ File rows ≠ grid rows");
        Assert.assertTrue(missing.isEmpty(), "❌ File misses columns " + missing);
        Reporter.log("✅ SC_001_TC_010 PASSED", true);
    }

    @Test(priority = 11, description = "SC_001_TC_011 — Pagination")
    public void sc001_tc011_pagination() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_011 — Pagination", true);
        Assert.assertEquals(page.getRowsOnPage(), 20, "❌ 20 per page");
        page.nextPage();
        Assert.assertEquals(page.getCurrentPage(), 2, "❌ Next");
        Assert.assertTrue(page.getInfoText().startsWith("Showing 21 to 40 of"), "❌ Info " + page.getInfoText());
        page.previousPage();
        Assert.assertEquals(page.getCurrentPage(), 1, "❌ Previous");
        Assert.assertEquals(page.getLengthMenu(), "[10,25,50,100]", "❌ Per-page options");
        Reporter.log("   " + page.getInfoText() + " | per page 10 / 25 / 50 / 100 (default 20 not in the list)", true);
        Reporter.log("✅ SC_001_TC_011 PASSED", true);
    }

    @Test(priority = 12, description = "SC_001_TC_012 — Sorting")
    public void sc001_tc012_sorting() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_012 — Sorting", true);
        page.filter("", Collections.emptyList(), center);
        DateTimeFormatter d = DateTimeFormatter.ofPattern("MMMM d, yyyy", Locale.ENGLISH);
        Map<String, Comparator<String>> cmps = new LinkedHashMap<>();
        cmps.put("Child Name", String.CASE_INSENSITIVE_ORDER);
        cmps.put("Admission Date", Comparator.comparing(s -> LocalDate.parse(s, d)));
        cmps.put("Monthly Discount Amount", Comparator.comparingDouble(DiscountUsageTest::n));
        for (Map.Entry<String, Comparator<String>> e : cmps.entrySet()) {
            for (String dir : Arrays.asList("asc", "desc")) {
                String order = page.sortBy(e.getKey());
                if (!order.contains("\"" + dir + "\"")) order = page.sortBy(e.getKey());
                List<String> col = page.getRows(0).stream().map(r -> r.get(e.getKey())).collect(Collectors.toList());
                List<String> sorted = new ArrayList<>(col);
                sorted.sort(dir.equals("asc") ? e.getValue() : e.getValue().reversed());
                Reporter.log("   " + e.getKey() + " " + dir + " → " + col.subList(0, Math.min(3, col.size())), true);
                Assert.assertEquals(col, sorted, "❌ " + e.getKey() + " not sorted " + dir);
            }
        }
        Reporter.log("✅ SC_001_TC_012 PASSED", true);
    }

    @Test(priority = 13, description = "SC_001_TC_013 — Highlighted records")
    public void sc001_tc013_highlighted() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_013 — Highlighted records", true);
        List<String> hl = page.getHighlightedRows();
        Reporter.log("   " + hl.size() + " highlighted rows (ALL centres) " + hl.stream().limit(5).collect(Collectors.toList()), true);
        if (hl.isEmpty()) throw new SkipException("No highlighted row");
        Assert.assertTrue(hl.stream().allMatch(h -> h.matches(".+\\|.*not associated.*")), "❌ Highlighted row without the reason tooltip: " + hl.stream().limit(5).collect(Collectors.toList()));
        Reporter.log("✅ SC_001_TC_013 PASSED", true);
    }

    @Test(priority = 14, description = "SC_001_TC_014 — Management Coupon popup")
    public void sc001_tc014_managementPopup() throws InterruptedException {
        page.filter("", Collections.emptyList(), center);
        Assert.assertTrue(page.getManagementButtonState().startsWith("enabled"), "❌ Button not enabled for a centre: " + page.getManagementButtonState());
        Reporter.log("▶ SC_001_TC_014 — Management Coupon popup", true);
        String text = page.openManagementPopup();
        Reporter.log("   " + page.getManagementButtonHref() + " | " + text.substring(0, Math.min(400, text.length())) + " | fields " + page.getPopupFields(), true);
        Assert.assertTrue(text.contains("Management Coupon"), "❌ Title: " + text);
        for (String f : Arrays.asList("SELECT#child_id", "SELECT#mgmt_coupon", "TEXTAREA#comment", "BUTTON#btn_mgmt_coupon"))
            Assert.assertTrue(page.getPopupFields().stream().anyMatch(x -> x.startsWith(f.split("#")[0]) && x.endsWith("#" + f.split("#")[1])), "❌ Field " + f + " in " + page.getPopupFields());
        Assert.assertTrue(page.getPopupOptions("mgmt_coupon").stream().anyMatch(o -> o.matches("Rs\\.\\s?250(\\.00)? off.*")), "❌ Coupon options " + page.getPopupOptions("mgmt_coupon"));
        Assert.assertTrue(text.matches(".*Coupon Used: \\d+ \\(\\d+ Coupons? Left\\).*"), "❌ Coupon Used line");
        page.closePopup();
        Reporter.log("✅ SC_001_TC_014 PASSED", true);
    }

    @Test(priority = 15, description = "SC_001_TC_015 — Management Coupon validation")
    public void sc001_tc015_managementValidation() throws InterruptedException {
        page.filter("", Collections.emptyList(), center);
        Assert.assertTrue(page.getManagementButtonState().startsWith("enabled"), "❌ Button not enabled for a centre: " + page.getManagementButtonState());
        Reporter.log("▶ SC_001_TC_015 — Management Coupon validation", true);
        page.openManagementPopup();
        List<String> errors = page.submitEmptyManagementPopup();
        Reporter.log("   Errors: " + errors, true);
        for (String e : Arrays.asList("Please select child.", "Please select coupon.", "Please select expiry month.", "Comment is required."))
            Assert.assertTrue(errors.contains(e), "❌ Missing '" + e + "' in " + errors);
        page.closePopup();
        Reporter.log("✅ SC_001_TC_015 PASSED", true);
    }

    @Test(priority = 16, description = "SC_001_TC_016 — Apply management discount")
    public void sc001_tc016_applyDiscount() {
        throw new SkipException("Saves a management coupon — not run without approval");
    }

    @Test(priority = 17, description = "SC_001_TC_017 — Quota reached")
    public void sc001_tc017_quotaReached() {
        throw new SkipException("Needs a centre with 0 coupons left and a save attempt — not run without approval");
    }

    @Test(priority = 18, description = "SC_001_TC_018 — Row links")
    public void sc001_tc018_rowLinks() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_018 — Row links", true);
        Map<String, String> r = page.getRows(1).get(0);
        String name = page.getRowLink(0, "a[title='Account Statement']");
        String sync = page.getRowLink(0, ".chargebee_update_button");
        Reporter.log("   " + r.get("Child ID") + " name link " + name + " | sync icon " + sync, true);
        Assert.assertEquals(name, "account_statement?child_id=" + r.get("Child ID") + "|_blank|Account Statement", "❌ Child Name link");
        Assert.assertTrue(sync.endsWith("|Sync from ChargeBee"), "❌ Sync from ChargeBee icon " + sync);
        int i = page.firstRowWith("a[title='Sibling Reference Information'], a[title='Staff Reference Information']");
        if (i >= 0) {
            String ref = page.getRowLink(i, "a[title='Sibling Reference Information'], a[title='Staff Reference Information']");
            Reporter.log("   Reference link (row " + i + "): " + ref, true);
            Assert.assertTrue(ref.startsWith("pop_child_info?pop=yes&child_id="), "❌ Reference link " + ref);
            String text = page.openPopup("table.discount_child_table a[title='Sibling Reference Information'], table.discount_child_table a[title='Staff Reference Information']");
            Assert.assertTrue(text.contains("#"), "❌ Child Information popup: " + text);
            page.closePopup();
        }
        Reporter.log("✅ SC_001_TC_018 PASSED (Sync from ChargeBee not clicked — QueryLogs Q17)", true);
    }

    @Test(priority = 19, description = "SC_001_TC_019 — Access")
    public void sc001_tc019_access() {
        throw new SkipException("User without the Discount Usage right not known (QueryLogs Q13)");
    }
}
