package testScripts.SupportTests.FinancialReports;

import org.testng.Assert;
import org.testng.Reporter;
import org.testng.SkipException;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;
import pages.Navigations;
import pages.Support.FinancialReports.PlansPricingPage;
import utils.BaseTest;

import java.io.File;
import java.nio.file.Files;
import java.util.*;
import java.util.stream.Collectors;

// ═══════════════════════════════════════════════════════════════
// PLANS & PRICING (Support → Financial Reports → Plans & Pricing, /child_financial_info) — read-only report
// Test cases: TC_Financial_Report_Dec2026.xlsx, sheet TC_PlansPricing (SC_001_TC_001–014), written from the live
// screen (03-Dec / 16-Dec-2026). Runs as Rakesh. Nothing is saved: Create Monthly Coupon is opened and closed; its
// Submit and Remove Coupon wait for QueryLogs Q36.
// Overrides: -DppCenter="Sector 122, Noida".
// ═══════════════════════════════════════════════════════════════
public class PlansPricingTest extends BaseTest {

    private static final List<String> COLUMNS = Arrays.asList("Child Id", "Name", "Center", "Program", "Monthly Plan", "Monthly Plan Amt",
            "Addons", "Coupons", "Yearly Plan", "Yearly Plan Amt", "Transport", "Net Amount", "Payment Date", "Joining Date",
            "Next Monthly Billing", "Next Yearly Billing", "Actions", "Payment Plan", "Billing Frequency", "Current Status",
            "Monthly Payer", "Annual Payer", "Doubtful Reason", "Something_Wrong");
    private static final List<String> REASONS = Arrays.asList("Next billing date is set in past due to any reason",
            "Last billing date is less than desired period", "Incorrect Yearly Plan Date", "Single/Sibling discount coupons and admission record not in sync", "Child Fee Card not in sync");
    private final String center = System.getProperty("ppCenter", "Sector 122, Noida");

    Navigations navigations;
    PlansPricingPage page;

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
                navigations.goToPlansPricing();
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
        page = new PlansPricingPage(driver);
        Assert.assertTrue(page.isPageLoaded(), "❌ Plans & Pricing did not load");
        if (!page.getSelectedText(PlansPricingPage.CENTER).equals("--Select Center--")) page.selectCenter("");
    }

    private static double n(String s) {
        try { return Double.parseDouble(s.replaceAll("[^\\d.\\-]", "")); } catch (Exception e) { return 0; }
    }

    @Test(priority = 1, description = "SC_001_TC_001 — Default view")
    public void sc001_tc001_defaultView() {
        Reporter.log("▶ SC_001_TC_001 — Default view", true);
        Assert.assertTrue(page.getMenuPaths().contains("Support > Financial Reports > Plans & Pricing"), "❌ Menu: " + page.getMenuPaths());
        Assert.assertEquals(page.getHeading(), "Children Financial Information Report", "❌ Heading");
        List<String> notes = page.getNotes();
        Reporter.log("   Notes " + notes + " | center " + page.getSelectedText(PlansPricingPage.CENTER) + " | doubtful " + page.isDoubtfulTicked()
                + " | " + page.getInfoText() + " | export " + page.getExportButtonText(), true);
        Assert.assertEquals(notes.size(), 3, "❌ Notes");
        Assert.assertTrue(notes.get(0).contains("Child Name in red") && notes.get(1).contains("Plan in red") && notes.get(2).contains("Transport/addons in red"), "❌ Notes " + notes);
        Assert.assertEquals(page.getSelectedText(PlansPricingPage.CENTER), "--Select Center--", "❌ Center default");
        Assert.assertTrue(page.isDoubtfulTicked(), "❌ Only Doubtful Records not ticked");
        Assert.assertEquals(page.getHeaders(), COLUMNS, "❌ Columns");
        Assert.assertEquals(page.getNeverHeaders(), Arrays.asList("Monthly Plan", "Yearly Plan"), "❌ Hidden columns");
        Assert.assertEquals(page.getExportButtonText(), "Download All Records including undoubted Records", "❌ Export button");
        Assert.assertEquals(page.getPageLength(), 10, "❌ Page length");
        Assert.assertEquals(page.getOrder(), "[[23,\"desc\"]]", "❌ Default order (Something_Wrong desc)");
        Reporter.log("✅ SC_001_TC_001 PASSED", true);
    }

    @Test(priority = 2, description = "SC_001_TC_002 — Center filter")
    public void sc001_tc002_centerFilter() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_002 — Center filter", true);
        int all = page.getTotalCount();
        page.selectCenter(center);
        Set<String> centres = page.getRows(0).stream().map(r -> r.get("Center")).collect(Collectors.toSet());
        Reporter.log("   All " + all + " → " + center + " " + page.getTotalCount() + " | centres " + centres, true);
        Assert.assertEquals(page.getSelectedText(PlansPricingPage.CENTER), center, "❌ Centre not kept");
        Assert.assertTrue(page.getTotalCount() > 0 && page.getTotalCount() < all, "❌ Count " + page.getTotalCount());
        Assert.assertEquals(centres, Collections.singleton(center), "❌ Other centres listed");
        Reporter.log("✅ SC_001_TC_002 PASSED", true);
    }

    @Test(priority = 3, description = "SC_001_TC_003 — Only Doubtful Records")
    public void sc001_tc003_onlyDoubtful() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_003 — Only Doubtful Records", true);
        // All centres: only doubtful children can be shown — clicking keeps the box ticked and shows a message (by design)
        Assert.assertTrue(page.isDoubtfulTicked(), "❌ Not ticked on first load");
        int allDoubtful = page.getTotalCount();
        page.clickDoubtfulLabel();
        String msg = page.getUpdateMessage();
        Reporter.log("   All centres: " + allDoubtful + " rows, click → ticked=" + page.isDoubtfulTicked() + ", " + page.getTotalCount() + " rows | message '" + msg + "'", true);
        Assert.assertTrue(page.isDoubtfulTicked(), "❌ Unticked for all centres");
        Assert.assertEquals(msg, "You can only see Doubtful Records for all centers. For other records, please choose a center from the list!", "❌ Message");
        // One centre: the page reloads unticked with every child of the centre; the box toggles the doubtful filter
        page.selectCenter(center);
        int all = page.getRowCount();
        Assert.assertFalse(page.isDoubtfulTicked(), "❌ Ticked after choosing a centre");
        page.clickDoubtfulLabel();
        int doubtful = page.getRowCount();
        boolean onlyDoubtful = page.getRows(0).stream().allMatch(r -> r.get("Something_Wrong").equals("Doubtful"));
        Assert.assertTrue(page.isDoubtfulTicked(), "❌ Not ticked after the click");
        Assert.assertTrue(onlyDoubtful && doubtful <= all, "❌ Ticked list is not only doubtful children");
        page.clickDoubtfulLabel();
        Reporter.log("   " + center + ": unticked " + all + " → ticked " + doubtful + " (doubtful only) → unticked " + page.getRowCount(), true);
        Assert.assertFalse(page.isDoubtfulTicked(), "❌ Not unticked again");
        Assert.assertEquals(page.getRowCount(), all, "❌ Rows not restored");
        Reporter.log("✅ SC_001_TC_003 PASSED", true);
    }

    @Test(priority = 4, description = "SC_001_TC_004 — Doubtful reasons")
    public void sc001_tc004_doubtfulReasons() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_004 — Doubtful reasons", true);
        page.selectCenter(center);
        page.clickDoubtfulLabel(); // a centre opens unticked: tick it
        List<Map<String, String>> rows = page.getRows(0);
        Map<String, Long> reasons = rows.stream().collect(Collectors.groupingBy(r -> r.get("Doubtful Reason"), TreeMap::new, Collectors.counting()));
        Reporter.log("   " + rows.size() + " rows | Something_Wrong " + rows.stream().map(r -> r.get("Something_Wrong")).collect(Collectors.toSet()) + " | reasons " + reasons, true);
        Assert.assertTrue(rows.stream().allMatch(r -> r.get("Something_Wrong").equals("Doubtful")), "❌ Non-doubtful row while ticked");
        List<String> unknown = reasons.keySet().stream().filter(t -> t.isEmpty() || REASONS.stream().noneMatch(t::contains)).collect(Collectors.toList());
        Assert.assertTrue(unknown.isEmpty(), "❌ Empty / unknown Doubtful Reason " + unknown);
        Reporter.log("✅ SC_001_TC_004 PASSED", true);
    }

    @Test(priority = 5, description = "SC_001_TC_005 — Red markers")
    public void sc001_tc005_redMarkers() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_005 — Red markers", true);
        page.selectCenter(center);
        page.setPageLength(100);
        List<String> red = page.getRedNamesOnPage();
        Reporter.log("   Red names on the first 100 rows: " + red.size() + " " + red.stream().limit(8).collect(Collectors.toList()), true);
        Assert.assertFalse(red.isEmpty(), "❌ No red names to check");
        List<Map<String, String>> rows = page.getRows(100);
        List<String> noPlan = rows.stream().filter(r -> red.contains(r.get("Name")))
                .filter(r -> !r.get("Monthly Plan").isEmpty() && !r.get("Monthly Plan Amt").isEmpty() && r.get("Transport").isEmpty())
                .map(r -> r.get("Child Id") + " " + r.get("Monthly Plan")).collect(Collectors.toList());
        Reporter.log("   Red names with a plan set and no transport (reason not visible): " + noPlan, true);
        Reporter.log("✅ SC_001_TC_005 PASSED", true);
    }

    @Test(priority = 6, description = "SC_001_TC_006 — Net Amount")
    public void sc001_tc006_netAmount() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_006 — Net Amount", true);
        page.selectCenter(center);
        List<Map<String, String>> plain = page.getRows(0).stream()
                .filter(r -> r.get("Addons").isEmpty() && r.get("Coupons").isEmpty() && r.get("Transport").isEmpty() && !r.get("Monthly Plan Amt").isEmpty())
                .collect(Collectors.toList());
        List<String> bad = plain.stream().filter(r -> Math.abs(n(r.get("Net Amount")) - n(r.get("Monthly Plan Amt"))) > 0.01)
                .map(r -> r.get("Child Id") + " plan " + r.get("Monthly Plan Amt") + " net " + r.get("Net Amount")).collect(Collectors.toList());
        Reporter.log("   " + plain.size() + " rows without addons / coupons / transport | mismatches " + bad, true);
        if (plain.isEmpty()) throw new SkipException("No row without addons / coupons / transport in " + center);
        Assert.assertTrue(bad.isEmpty(), "❌ Net Amount ≠ Monthly Plan Amt: " + bad);
        Reporter.log("✅ SC_001_TC_006 PASSED (rows with coupons / transport: manual)", true);
    }

    @Test(priority = 7, description = "SC_001_TC_007 — Notes action")
    public void sc001_tc007_notes() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_007 — Notes", true);
        String text = page.openPopup("table.datatable_child_financial_info a[href^='pop_add_notes']");
        Reporter.log("   Popup: " + text.substring(0, Math.min(200, text.length())) + " | fields " + page.getPopupFields(), true);
        Assert.assertTrue(text.toLowerCase().contains("note"), "❌ Notes popup: " + text);
        page.closePopup();
        Reporter.log("✅ SC_001_TC_007 PASSED (no note added)", true);
    }

    @Test(priority = 8, description = "SC_001_TC_008 — Billing Setup Update action")
    public void sc001_tc008_billingSetupUpdate() {
        Reporter.log("▶ SC_001_TC_008 — Billing Setup Update", true);
        String id = page.getRows(1).get(0).get("Child Id");
        String link = page.getRowLinkHref(id, "a[href^='backend_billing_update']");
        Reporter.log("   " + id + ": " + link, true);
        Assert.assertTrue(link.startsWith("backend_billing_update?child_id=" + id + "|_blank"), "❌ Link " + link);
        Reporter.log("✅ SC_001_TC_008 PASSED", true);
    }

    @Test(priority = 9, description = "SC_001_TC_009 — Download")
    public void sc001_tc009_download() throws Exception {
        Reporter.log("▶ SC_001_TC_009 — Download", true);
        page.selectCenter(center);
        File f = page.downloadExport("");
        Assert.assertNotNull(f, "❌ Nothing downloaded");
        List<String> lines = Files.readAllLines(f.toPath()).stream().filter(l -> !l.trim().isEmpty()).collect(Collectors.toList());
        // Actions (icons) and Something_Wrong (internal filter column) are not expected in the file
        List<String> missing = COLUMNS.stream().filter(c -> !c.equals("Actions") && !c.equals("Something_Wrong") && !lines.get(0).contains("\"" + c + "\"")).collect(Collectors.toList());
        Reporter.log("   " + f.getName() + " | " + (lines.size() - 1) + " lines (doubtful on screen " + page.getTotalCount() + ") | header " + lines.get(0) + " | missing " + missing, true);
        // Several doubtful reasons are separate lines on screen; in the file they run together (QueryLogs Q38)
        List<String> joined = lines.stream().filter(l -> l.matches(".*\\)[A-Z][a-z]+ (billing|Yearly|Fee|discount).*|.*reason[A-Z].*")).map(l -> l.split(",")[0]).collect(Collectors.toList());
        Reporter.log("   Rows with reasons run together: " + joined.size() + " " + joined.stream().limit(10).collect(Collectors.toList()), true);
        Assert.assertEquals(lines.size() - 1, page.getTotalCount(), "❌ File rows ≠ children of the centre");
        Assert.assertTrue(missing.isEmpty(), "❌ File misses columns " + missing + " (QueryLogs Q39)");
        Assert.assertTrue(joined.isEmpty(), "❌ Doubtful reasons run together in the file for " + joined.stream().limit(10).collect(Collectors.toList()) + " (QueryLogs Q38)");
        Reporter.log("✅ SC_001_TC_009 PASSED", true);
    }

    @Test(priority = 10, description = "SC_001_TC_010 — Search / sorting / pagination")
    public void sc001_tc010_searchSortPage() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_010 — Search / sorting / pagination", true);
        String id = page.getRows(1).get(0).get("Child Id");
        page.search(id);
        Assert.assertTrue(page.getRows(0).stream().anyMatch(r -> r.get("Child Id").equals(id)), "❌ Search " + id);
        page.search("zzqq no such child");
        Assert.assertEquals(page.getEmptyMessage(), "No matching records found", "❌ No-match message");
        page.search("");
        page.selectCenter(center);
        for (String dir : Arrays.asList("asc", "desc")) {
            String order = page.sortBy("Child Id");
            if (!order.contains("\"" + dir + "\"")) page.sortBy("Child Id");
            List<Long> ids = page.getRows(0).stream().map(r -> Long.parseLong(r.get("Child Id"))).collect(Collectors.toList());
            List<Long> sorted = new ArrayList<>(ids);
            sorted.sort(dir.equals("asc") ? Comparator.naturalOrder() : Comparator.reverseOrder());
            Assert.assertEquals(ids, sorted, "❌ Child Id not sorted " + dir);
        }
        Assert.assertEquals(page.getRowsOnPage(), Math.min(10, page.getTotalCount()), "❌ 10 per page");
        if (page.getTotalCount() > 10) {
            page.nextPage();
            Assert.assertEquals(page.getCurrentPage(), 2, "❌ Next");
        }
        Reporter.log("   Search '" + id + "', sorting, pagination OK (" + page.getTotalCount() + " rows in " + center + ")", true);
        Reporter.log("✅ SC_001_TC_010 PASSED", true);
    }

    @Test(priority = 11, description = "SC_001_TC_011 — Name link")
    public void sc001_tc011_nameLink() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_011 — Name link", true);
        Map<String, String> r = page.getRows(1).get(0);
        String text = page.openPopup("table.datatable_child_financial_info a[href='pop_child_info?pop=yes&child_id=" + r.get("Child Id") + "']");
        Reporter.log("   " + r.get("Child Id") + " → " + text.substring(0, Math.min(150, text.length())), true);
        Assert.assertTrue(text.contains("#" + r.get("Child Id")), "❌ Child Information popup for " + r.get("Child Id"));
        page.closePopup();
        Reporter.log("✅ SC_001_TC_011 PASSED", true);
    }

    @Test(priority = 12, description = "SC_001_TC_012 — Access")
    public void sc001_tc012_access() {
        throw new SkipException("User without the Plans & Pricing right not known (QueryLogs Q13)");
    }

    @Test(priority = 13, description = "SC_001_TC_013 — Create Monthly Coupon")
    public void sc001_tc013_createMonthlyCoupon() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_013 — Create Monthly Coupon", true);
        String text = page.openPopup("table.datatable_child_financial_info a[href^='create_new_coupon']");
        List<String> coupons = page.getPopupOptions("new_coupon_apply");
        Reporter.log("   Popup: " + text.substring(0, Math.min(160, text.length())) + " | options " + coupons + " | fields " + page.getPopupFields(), true);
        Assert.assertTrue(text.contains("Create Monthly Coupon"), "❌ Title");
        Assert.assertTrue(text.matches(".*Coupon will be effective from next billing date \\d{2} [A-Za-z]+, \\d{4}\\..*"), "❌ Effective-date line");
        Assert.assertEquals(coupons.get(0), "Apply New Coupon", "❌ Placeholder");
        Assert.assertTrue(coupons.size() > 1 && coupons.subList(1, coupons.size()).stream().allMatch(c -> c.startsWith("NORMALIZE-")), "❌ Coupons " + coupons);
        Assert.assertTrue(page.getPopupFields().contains("BUTTON#create_coupon"), "❌ Submit button");
        page.closePopup();
        throw new SkipException("Popup default view checked; Submit (empty / with a coupon) waits for QueryLogs Q36");
    }

    @Test(priority = 14, description = "SC_001_TC_014 — Remove Coupon")
    public void sc001_tc014_removeCoupon() {
        throw new SkipException("Remove Coupon saves — waits for QueryLogs Q36");
    }
}
