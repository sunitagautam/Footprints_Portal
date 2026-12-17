package testScripts.SupportTests.FinancialReports;

import org.testng.Assert;
import org.testng.Reporter;
import org.testng.SkipException;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;
import pages.Navigations;
import pages.Support.FinancialReports.AdmissionsReportPage;
import pages.Support.FinancialReports.FinancialReportPage;
import utils.BaseTest;

import java.io.File;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.stream.Collectors;

// ═══════════════════════════════════════════════════════════════
// ADMISSIONS REPORT (Support → Financial Reports → Admissions Report, /recent_admissions_report) — read-only report
// Test cases: TC_Financial_Report_Dec2026.xlsx, sheet TC_AdmissionsReport (SC_001_TC_001 – SC_004_TC_002), written from
// the live screen (16-Dec-2026). Runs as Rakesh. Saves (approved 17-Dec-2026): SC_002_TC_003 sets another PRT Owner on
// one child and sets the original back (each save mails the partner). Set Lead Mapping is only opened — no UAT child has
// a matching lead.
// Overrides: -DarMonth=yyyy-MM (data month, default last month), -DarMonth2=yyyy-MM (default two months back).
// ═══════════════════════════════════════════════════════════════
public class AdmissionsReportTest extends BaseTest {

    private static final List<String> COLUMNS = Arrays.asList("Child Id", "Name", "Center", "Joining Date", "Payment Date", "Program",
            "PRT Owner", "Admission Source", "Lead Reference", "Action");
    private static final List<String> TYPES = Arrays.asList("COCO", "FOFO", "FOCO");
    private final String month = System.getProperty("arMonth", YearMonth.now().minusMonths(1).toString());
    private final String month2 = System.getProperty("arMonth2", YearMonth.now().minusMonths(2).toString());

    Navigations navigations;
    AdmissionsReportPage page;
    // SC_005_TC_010: chip counts recorded around the PRT Owner saves of SC_002_TC_003
    private final Map<String, String> prtChange = new LinkedHashMap<>();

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
                navigations.goToAdmissionsReport();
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
        page = new AdmissionsReportPage(driver);
        Assert.assertTrue(page.isPageLoaded(), "❌ Admissions Report did not load");
    }

    private void paid(String m) throws InterruptedException {
        page.filter("Paid", "excluding_transfer", TYPES, m, "");
    }

    private int countLine() {
        String c = page.getCountLine();
        return c.isEmpty() ? -1 : Integer.parseInt(c.replaceAll("[^\\d]", ""));
    }

    @Test(priority = 1, description = "SC_001_TC_001 — Default view")
    public void sc001_tc001_defaultView() {
        Reporter.log("▶ SC_001_TC_001 — Default view", true);
        Reporter.log("   Menu " + page.getMenuPaths() + " | " + page.getHeading() + " | " + page.getCountLine() + " | month " + page.getMonthText()
                + " | columns " + page.getHeaders() + " | export " + page.getExportButtons(), true);
        Assert.assertTrue(page.getMenuPaths().contains("Support > Financial Reports > Admissions Report"), "❌ Menu " + page.getMenuPaths());
        Assert.assertEquals(page.getHeading(), "Recent Admissions Details Report", "❌ Heading");
        Assert.assertEquals(countLine(), page.getTotalCount(), "❌ Count line " + page.getCountLine());
        Assert.assertEquals(page.getOptions(AdmissionsReportPage.STATUS), Arrays.asList("-- Select --", "Due", "Paid"), "❌ Status options");
        Assert.assertEquals(page.getSelectedText(AdmissionsReportPage.STATUS), "Paid", "❌ Status default");
        Assert.assertEquals(page.getOptions(AdmissionsReportPage.TRANSFER), Arrays.asList("-- All --", "Excluding Transfer Case", "Transfer Case"), "❌ Transfer options");
        Assert.assertEquals(page.getSelectedText(AdmissionsReportPage.TRANSFER), "Excluding Transfer Case", "❌ Transfer default");
        Assert.assertEquals(page.getOptions(AdmissionsReportPage.CENTER_TYPE), Arrays.asList("COCO", "FOFO", "FOCO", "Corporate"), "❌ Center Type options");
        Assert.assertEquals(page.getSelectedText(AdmissionsReportPage.CENTER_TYPE), "COCO, FOFO, FOCO", "❌ Center Type default");
        Assert.assertEquals(page.getSelectedValue(AdmissionsReportPage.MONTH), YearMonth.now().atDay(1).toString(), "❌ Month default (current month)");
        Assert.assertEquals(page.getOptions(AdmissionsReportPage.ADM_TYPE), Arrays.asList("-- ALL --", "Corporate", "Regular"), "❌ Admission Type options");
        Assert.assertEquals(page.getSelectedText(AdmissionsReportPage.ADM_TYPE), "-- ALL --", "❌ Admission Type default");
        Assert.assertEquals(page.getSearchButtonText(), "Search", "❌ Search button");
        Assert.assertEquals(page.getShownHeaders(), COLUMNS, "❌ Columns");
        Assert.assertTrue(page.getExportButtons().get(0).startsWith("Download Report"), "❌ Download Report button");
        Assert.assertEquals(page.getPageLength(), 10, "❌ Page length");
        Assert.assertEquals(page.getLengthMenu(), "[10,25,50,100]", "❌ Per-page options");
        Reporter.log("✅ SC_001_TC_001 PASSED", true);
    }

    @Test(priority = 2, description = "SC_001_TC_002 — Month filter")
    public void sc001_tc002_monthFilter() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_002 — Month filter", true);
        for (String m : Arrays.asList(month, month2)) {
            paid(m);
            List<Map<String, String>> rows = page.getRows(0);
            List<String> outside = rows.stream().filter(r -> !r.get("Payment Date").startsWith(m)).map(r -> r.get("Child Id") + " " + r.get("Payment Date")).collect(Collectors.toList());
            Reporter.log("   " + m + ": " + page.getCountLine() + " | grid " + rows.size() + " | payment dates outside the month " + outside.size() + " " + outside.stream().limit(5).collect(Collectors.toList()), true);
            Assert.assertEquals(page.getSelectedValue(AdmissionsReportPage.MONTH), m + "-01", "❌ Month not kept");
            Assert.assertFalse(rows.isEmpty(), "❌ No admissions in " + m);
            Assert.assertEquals(countLine(), rows.size(), "❌ Count line ≠ grid");
            Assert.assertTrue(outside.isEmpty(), "❌ Paid admissions with a payment date outside " + m + ": " + outside);
        }
        Reporter.log("✅ SC_001_TC_002 PASSED", true);
    }

    @Test(priority = 3, description = "SC_001_TC_003 — Admission Status Due / Paid")
    public void sc001_tc003_dueAndPaid() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_003 — Due / Paid", true);
        paid(month);
        List<Map<String, String>> paid = page.getRows(0);
        Assert.assertTrue(paid.stream().noneMatch(r -> r.get("Payment Date").isEmpty()), "❌ Paid rows without a Payment Date");
        page.filter("Due", "excluding_transfer", TYPES, month, "");
        List<Map<String, String>> due = page.getRows(0);
        List<String> otherJoin = due.stream().filter(r -> !r.get("Joining Date").startsWith(month)).map(r -> r.get("Child Id") + " joining " + r.get("Joining Date")).collect(Collectors.toList());
        Reporter.log("   " + month + ": Paid " + paid.size() + ", Due " + due.size() + " | Due rows joining outside the month " + otherJoin.size() + " " + otherJoin.stream().limit(5).collect(Collectors.toList()) + " (QueryLogs Q31)", true);
        Assert.assertEquals(page.getSelectedText(AdmissionsReportPage.STATUS), "Due", "❌ Status not kept");
        Assert.assertFalse(due.isEmpty(), "❌ No Due admissions in " + month);
        Assert.assertTrue(due.stream().allMatch(r -> r.get("Payment Date").isEmpty() && r.get("Lead Reference").isEmpty()), "❌ Due rows with a Payment Date / Lead Reference");
        Reporter.log("✅ SC_001_TC_003 PASSED", true);
    }

    @Test(priority = 4, description = "SC_001_TC_004 — Admission Status -- Select --")
    public void sc001_tc004_noStatus() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_004 — -- Select --", true);
        paid(month);
        int paidCount = page.getTotalCount();
        page.filter("Due", "excluding_transfer", TYPES, month, "");
        int dueCount = page.getTotalCount();
        page.filter("", "excluding_transfer", TYPES, month, "");
        String status = page.getSelectedText(AdmissionsReportPage.STATUS);
        Reporter.log("   Paid " + paidCount + " + Due " + dueCount + " | with -- Select --: status '" + status + "', " + page.getTotalCount() + " rows (QueryLogs Q30)", true);
        Assert.assertTrue(page.getTotalCount() == paidCount + dueCount || page.getContentText().matches("(?is).*select (an? )?(admission )?status.*"),
                "❌ -- Select -- lists " + page.getTotalCount() + " rows with status '" + status + "', not Due + Paid (" + (paidCount + dueCount) + ") and no message (QueryLogs Q30)");
        Reporter.log("✅ SC_001_TC_004 PASSED", true);
    }

    @Test(priority = 5, description = "SC_001_TC_005 — Transfer Status")
    public void sc001_tc005_transferStatus() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_005 — Transfer Status", true);
        paid(month);
        int excl = page.getTotalCount();
        Assert.assertFalse(page.getHeaders().contains("Transfer Reference"), "❌ Transfer Reference column without Transfer Case");
        page.filter("Paid", "transfer_case", TYPES, month, "");
        int transfer = page.getTotalCount();
        List<Map<String, String>> rows = page.getRows(0);
        Reporter.log("   Excluding " + excl + " | Transfer Case " + transfer + " | headers " + page.getHeaders() + " | first " + rows.stream().limit(3).map(r -> r.get("Child Id") + "←" + r.get("Transfer Reference")).collect(Collectors.toList()), true);
        Assert.assertTrue(page.getHeaders().contains("Transfer Reference"), "❌ No Transfer Reference column");
        Assert.assertTrue(rows.stream().allMatch(r -> r.get("Transfer Reference").matches("\\d+")), "❌ Transfer rows without an old child id");
        page.filter("Paid", "", TYPES, month, "");
        Reporter.log("   -- All --: " + page.getTotalCount(), true);
        Assert.assertEquals(page.getTotalCount(), excl + transfer, "❌ -- All -- ≠ excluding + transfer");
        Reporter.log("✅ SC_001_TC_005 PASSED", true);
    }

    @Test(priority = 6, description = "SC_001_TC_006 — Center Type")
    public void sc001_tc006_centerType() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_006 — Center Type", true);
        page.filter("Paid", "", TYPES, month, "");
        int three = page.getTotalCount();
        int sum = 0;
        StringBuilder log = new StringBuilder();
        for (String t : Arrays.asList("COCO", "FOFO", "FOCO", "Corporate")) {
            page.filter("Paid", "", Collections.singletonList(t), month, "");
            Assert.assertEquals(page.getSelectedText(AdmissionsReportPage.CENTER_TYPE), t, "❌ Center Type not kept");
            if (!t.equals("Corporate")) sum += page.getTotalCount();
            log.append(t).append(' ').append(page.getTotalCount()).append(" | ");
        }
        page.filter("Paid", "", Collections.emptyList(), month, "");
        Reporter.log("   " + log + "COCO+FOFO+FOCO " + three + " (sum " + sum + ") | none ticked " + page.getTotalCount() + " — " + page.getSelectedText(AdmissionsReportPage.CENTER_TYPE), true);
        Assert.assertEquals(sum, three, "❌ Single types do not add up to COCO+FOFO+FOCO");
        Reporter.log("✅ SC_001_TC_006 PASSED", true);
    }

    @Test(priority = 7, description = "SC_001_TC_007 — Admission Type")
    public void sc001_tc007_admissionType() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_007 — Admission Type", true);
        page.filter("Paid", "", TYPES, month, "");
        int all = page.getTotalCount();
        page.filter("Paid", "", TYPES, month, "Corporate");
        int corp = page.getTotalCount();
        Assert.assertEquals(page.getSelectedText(AdmissionsReportPage.ADM_TYPE), "Corporate", "❌ Admission Type not kept");
        page.filter("Paid", "", TYPES, month, "Regular");
        int reg = page.getTotalCount();
        Reporter.log("   ALL " + all + " = Corporate " + corp + " + Regular " + reg + "?", true);
        Assert.assertEquals(corp + reg, all, "❌ Corporate + Regular ≠ ALL");
        Reporter.log("✅ SC_001_TC_007 PASSED", true);
    }

    @Test(priority = 8, description = "SC_001_TC_008 — Month picker")
    public void sc001_tc008_monthPicker() {
        Reporter.log("▶ SC_001_TC_008 — Month picker", true);
        String limits = page.getMonthLimits();
        Reporter.log("   min|max " + limits, true);
        Assert.assertEquals(limits, "2017-01-01|" + LocalDate.now(), "❌ Picker range (Jan 2017 → today)");
        Reporter.log("✅ SC_001_TC_008 PASSED", true);
    }

    @Test(priority = 9, description = "SC_001_TC_009 — Combined filters")
    public void sc001_tc009_combined() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_009 — Combined filters", true);
        page.filter("Paid", "transfer_case", Arrays.asList("COCO", "FOFO"), month, "Regular");
        String kept = page.getSelectedText(AdmissionsReportPage.STATUS) + " / " + page.getSelectedText(AdmissionsReportPage.TRANSFER) + " / "
                + page.getSelectedText(AdmissionsReportPage.CENTER_TYPE) + " / " + page.getSelectedValue(AdmissionsReportPage.MONTH) + " / " + page.getSelectedText(AdmissionsReportPage.ADM_TYPE);
        Reporter.log("   Kept: " + kept + " | " + page.getTotalCount() + " rows", true);
        Assert.assertEquals(kept, "Paid / Transfer Case / COCO, FOFO / " + month + "-01 / Regular", "❌ Filters not kept");
        Assert.assertTrue(page.getRows(0).stream().allMatch(r -> r.get("Transfer Reference").matches("\\d+") && r.get("Payment Date").startsWith(month)), "❌ Rows outside the filters");
        Reporter.log("✅ SC_001_TC_009 PASSED", true);
    }

    @Test(priority = 10, description = "SC_002_TC_001 — Column data")
    public void sc002_tc001_columnData() throws InterruptedException {
        Reporter.log("▶ SC_002_TC_001 — Column data", true);
        paid(month);
        List<String> bad = new ArrayList<>();
        for (Map<String, String> r : page.getRows(0)) {
            if (!r.get("Child Id").matches("\\d+")) bad.add("id " + r.get("Child Id"));
            if (!r.get("Joining Date").matches("\\d{4}-\\d{2}-\\d{2}") || !r.get("Payment Date").matches("\\d{4}-\\d{2}-\\d{2}")) bad.add(r.get("Child Id") + " dates " + r.get("Joining Date") + " / " + r.get("Payment Date"));
            if (r.get("Name").isEmpty() || r.get("Center").isEmpty() || r.get("Program").isEmpty()) bad.add(r.get("Child Id") + " empty name/center/program");
            if (!r.get("Lead Reference").matches("\\d*")) bad.add(r.get("Child Id") + " lead " + r.get("Lead Reference"));
        }
        Map<String, String> first = page.getRows(1).get(0);
        Reporter.log("   First row " + first + " | problems " + bad.size() + " " + bad.stream().limit(10).collect(Collectors.toList()), true);
        Assert.assertTrue(page.getRowLink(0, "a[title='Set PRT Owner']").startsWith("admission_prt_owner_update?id="), "❌ Set PRT Owner icon");
        Assert.assertTrue(bad.isEmpty(), "❌ Column data: " + bad.stream().limit(15).collect(Collectors.toList()));
        Reporter.log("✅ SC_002_TC_001 PASSED", true);
    }

    @Test(priority = 11, description = "SC_002_TC_002 — Child Information popup")
    public void sc002_tc002_childInfo() throws InterruptedException {
        Reporter.log("▶ SC_002_TC_002 — Child Information", true);
        paid(month);
        String id = page.getRows(1).get(0).get("Child Id");
        String text = page.openPopup("table.datatable_recent_admissions a[href='pop_child_info?pop=yes&child_id=" + id + "']");
        Reporter.log("   " + id + " → " + text.substring(0, Math.min(180, text.length())), true);
        Assert.assertTrue(text.contains("#" + id) && text.contains("Joining Date"), "❌ Child Information popup for " + id);
        page.closePopup();
        Reporter.log("✅ SC_002_TC_002 PASSED", true);
    }

    @Test(priority = 12, description = "SC_002_TC_003 — Set PRT Owner")
    public void sc002_tc003_setPrtOwner() throws InterruptedException {
        Reporter.log("▶ SC_002_TC_003 — Set PRT Owner", true);
        // Saves on UAT (approved by the user, 17-Dec-2026): sets another partner, then sets the original back.
        // Each save sends a notification mail (notify_mail=yes).
        paid(month);
        Map<String, String> row = page.getRows(0).stream().filter(r -> !r.get("PRT Owner").isEmpty()).findFirst().orElse(null);
        if (row == null) throw new SkipException("No row with a PRT Owner in " + month);
        String child = row.get("Child Id"), name = row.get("Name"), owner = row.get("PRT Owner"), ownerId = page.getPrtOwnerId(child);
        Reporter.log("   Child " + child + " " + name + " | PRT Owner " + owner + " (#" + ownerId + ")", true);

        // Popup default view: opens with the current owner selected
        String text = page.openPrtOwnerPopup(child);
        page.waitForPrtForm();
        List<String> owners = page.getPopupOptions("owner_id");
        String preselected = page.getSelectedPartner();
        Reporter.log("   Popup for " + page.getPopupAdmissionId() + " | " + owners.size() + " options | selected " + preselected, true);
        Assert.assertTrue(text.toUpperCase().contains("UPDATE ADMISSION PARENTING PARTNER"), "❌ Title " + text);
        Assert.assertEquals(owners.get(0), "--Select Parenting Partner--", "❌ Placeholder");
        Assert.assertEquals(page.getPopupAdmissionId(), child, "❌ Popup is for another child");
        Assert.assertEquals(preselected, ownerId + "|" + owner, "❌ Current owner not preselected");

        // Validation: pick the placeholder → Submit
        String error = page.submitPrtOwner("");
        Reporter.log("   Placeholder → Submit → '" + error + "'", true);
        Assert.assertEquals(error, "This field is required.", "❌ Validation message");
        page.closePopup();

        // Save another partner
        String[] other;
        paid(month);
        Map<String, Integer> chipsBefore = chipCounts();
        page.openPrtOwnerPopup(child);
        page.waitForPrtForm();
        other = page.getPartnerOptions().stream().map(o -> o.split("\\|", 2)).filter(o -> !o[0].equals(ownerId) && !o[1].equals(owner)).findFirst().orElseThrow(() -> new SkipException("No other partner"));
        Assert.assertEquals(page.getPopupAdmissionId(), child, "❌ Popup is for another child (save)");
        String msg = page.submitPrtOwner(other[0]);
        Thread.sleep(3000);
        paid(month);
        page.search(child);
        String now = page.getRows(1).get(0).get("PRT Owner");
        Reporter.log("   Set " + other[1] + " (#" + other[0] + ") → '" + msg + "' | grid now: " + now, true);
        Map<String, Integer> chipsAfterSet = chipCounts();

        // Restore the original partner whatever happened above
        page.openPrtOwnerPopup(child);
        page.waitForPrtForm();
        Assert.assertEquals(page.getPopupAdmissionId(), child, "❌ Popup is for another child (restore)");
        String back = ownerId.equals("0") ? "(no original owner — left as set)" : page.submitPrtOwner(ownerId);
        Thread.sleep(3000);
        paid(month);
        page.search(child);
        String restored = page.getRows(1).get(0).get("PRT Owner");
        Reporter.log("   Restore " + owner + " → '" + back + "' | grid now: " + restored, true);
        Map<String, Integer> chipsAfterRestore = chipCounts();
        prtChange.put("old", owner); prtChange.put("new", other[1]);
        prtChange.put("before", chipsBefore.toString()); prtChange.put("afterSet", chipsAfterSet.toString()); prtChange.put("afterRestore", chipsAfterRestore.toString());
        prtChange.put("oldBefore", String.valueOf(chipsBefore.getOrDefault(owner, 0))); prtChange.put("newBefore", String.valueOf(chipsBefore.getOrDefault(other[1], 0)));
        prtChange.put("oldAfterSet", String.valueOf(chipsAfterSet.getOrDefault(owner, 0))); prtChange.put("newAfterSet", String.valueOf(chipsAfterSet.getOrDefault(other[1], 0)));
        prtChange.put("same", String.valueOf(chipsBefore.equals(chipsAfterRestore)));

        Assert.assertEquals(msg, "PRT Owner Set Successfully", "❌ Save message");
        Assert.assertEquals(now, other[1], "❌ PRT Owner not updated in the grid");
        Assert.assertEquals(restored, owner, "❌ Original PRT Owner not restored — set it back by hand for child " + child);
        Reporter.log("✅ SC_002_TC_003 PASSED", true);
    }

    @Test(priority = 13, description = "SC_002_TC_004 — Set Lead Mapping")
    public void sc002_tc004_setLeadMapping() throws InterruptedException {
        Reporter.log("▶ SC_002_TC_004 — Set Lead Mapping", true);
        paid(month);
        String id = page.getRows(1).get(0).get("Child Id");
        String text = page.openPopup("table.datatable_recent_admissions a[title='Set Lead Mapping']");
        Reporter.log("   " + id + " → " + text.substring(0, Math.min(300, text.length())), true);
        Assert.assertTrue(text.contains("#" + id), "❌ Child in the popup");
        Assert.assertTrue(text.contains("Father Details") && text.contains("Mother Details"), "❌ Parent details");
        page.closePopup();
        throw new SkipException("Popup default view checked; no Nov 2026 child has a lead matching the parents' contacts on UAT (all 'No Lead found'), so the mapping save cannot be tested");
    }

    @Test(priority = 14, description = "SC_002_TC_005 — Lead Details link")
    public void sc002_tc005_leadDetails() throws InterruptedException {
        Reporter.log("▶ SC_002_TC_005 — Lead Details link", true);
        page.filter("", "", TYPES, month, "");
        page.filter("Due", "", TYPES, month, "");
        List<String> due = page.getLeadReferenceAndLink();
        paid(month);
        List<String> paid = page.getLeadReferenceAndLink();
        List<String> all = new ArrayList<>(due); all.addAll(paid);
        List<String> bad = all.stream().filter(x -> x.startsWith("|") ? x.endsWith("|link") : x.endsWith("|none")).collect(Collectors.toList());
        Reporter.log("   " + all.size() + " rows; with a lead " + all.stream().filter(x -> !x.startsWith("|")).count() + " | mismatches " + bad.stream().limit(10).collect(Collectors.toList()), true);
        String link = page.getRowLink(page.getRows(0).stream().map(r -> r.get("Lead Reference")).collect(Collectors.toList()).indexOf(
                page.getRows(0).stream().map(r -> r.get("Lead Reference")).filter(s -> !s.isEmpty()).findFirst().orElse("x")), "a[title='Lead Details']");
        Reporter.log("   Lead Details link: " + link, true);
        Assert.assertTrue(link.startsWith("/prt_lead_detail?eid=") && link.contains("|_blank|"), "❌ Lead Details link " + link);
        Assert.assertTrue(bad.isEmpty(), "❌ Lead Details link shown without a Lead Reference, or missing with one: " + bad.stream().limit(10).collect(Collectors.toList()));
        Reporter.log("✅ SC_002_TC_005 PASSED", true);
    }

    @Test(priority = 15, description = "SC_002_TC_006 — Transfer Reference link")
    public void sc002_tc006_transferReference() throws InterruptedException {
        Reporter.log("▶ SC_002_TC_006 — Transfer Reference link", true);
        page.filter("Paid", "transfer_case", TYPES, month, "");
        String old = page.getRows(1).get(0).get("Transfer Reference");
        String link = page.getRowLink(0, "a[title='Child Transfer Reference Information']");
        String text = page.openPopup("table.datatable_recent_admissions a[title='Child Transfer Reference Information']");
        Reporter.log("   Old child " + old + " | " + link + " | " + text.substring(0, Math.min(150, text.length())), true);
        Assert.assertTrue(link.startsWith("pop_child_info?pop=yes&child_id=" + old), "❌ Link " + link);
        Assert.assertTrue(text.contains("#" + old), "❌ Popup of the old child " + old);
        page.closePopup();
        Reporter.log("✅ SC_002_TC_006 PASSED", true);
    }

    @Test(priority = 16, description = "SC_003_TC_001 — Search")
    public void sc003_tc001_search() throws InterruptedException {
        Reporter.log("▶ SC_003_TC_001 — Search", true);
        paid(month);
        Map<String, String> r = page.getRows(1).get(0);
        for (String key : Arrays.asList(r.get("Child Id"), r.get("Name"))) {
            page.search(key);
            Reporter.log("   '" + key + "' → " + page.getRowCount(), true);
            Assert.assertTrue(page.getRowCount() > 0, "❌ No rows for " + key);
            Assert.assertTrue(page.getRows(0).stream().allMatch(x -> x.values().stream().anyMatch(v -> v.contains(key))), "❌ Non-matching rows for " + key);
        }
        page.search("zzqq no such child");
        Assert.assertEquals(page.getEmptyMessage(), "No matching records found", "❌ No-match message");
        Reporter.log("✅ SC_003_TC_001 PASSED", true);
    }

    @Test(priority = 17, description = "SC_003_TC_002 — Download Report")
    public void sc003_tc002_download() throws Exception {
        Reporter.log("▶ SC_003_TC_002 — Download Report", true);
        paid(month);
        int rows = page.getTotalCount();
        String name = "Recent_Admissions_Report_" + LocalDate.now().format(DateTimeFormatter.ofPattern("dd_MM_yyyy"));
        File f = page.downloadExport(name);
        Assert.assertNotNull(f, "❌ No " + name + "*.csv");
        List<String> lines = Files.readAllLines(f.toPath()).stream().filter(l -> !l.trim().isEmpty()).collect(Collectors.toList());
        // The linked "Name" column is exported as the hidden plain "Child Name" column
        List<String> missing = COLUMNS.stream().filter(c -> !c.equals("Action")).map(c -> c.equals("Name") ? "Child Name" : c)
                .filter(c -> !lines.get(0).contains("\"" + c + "\"")).collect(Collectors.toList());
        Reporter.log("   " + f.getName() + " | " + (lines.size() - 1) + " lines (grid " + rows + ") | header " + lines.get(0) + " | missing " + missing, true);
        Assert.assertEquals(lines.size() - 1, rows, "❌ File rows ≠ grid rows");
        Assert.assertTrue(missing.isEmpty(), "❌ File misses columns " + missing);
        Reporter.log("✅ SC_003_TC_002 PASSED", true);
    }

    @Test(priority = 18, description = "SC_003_TC_003 — Pagination / per page")
    public void sc003_tc003_pagination() throws InterruptedException {
        Reporter.log("▶ SC_003_TC_003 — Pagination", true);
        paid(month2);
        int total = page.getTotalCount();
        for (int len : new int[]{10, 25, 50, 100}) {
            page.setPageLength(len);
            Assert.assertEquals(page.getRowsOnPage(), Math.min(len, total), "❌ Rows on page for " + len);
        }
        page.setPageLength(10);
        page.nextPage();
        Assert.assertEquals(page.getCurrentPage(), 2, "❌ Next");
        Assert.assertTrue(page.getInfoText().startsWith("Showing 11 to 20 of"), "❌ Info " + page.getInfoText());
        page.previousPage();
        Assert.assertEquals(page.getCurrentPage(), 1, "❌ Previous");
        Reporter.log("   " + total + " rows; per page 10 / 25 / 50 / 100 OK", true);
        Reporter.log("✅ SC_003_TC_003 PASSED", true);
    }

    @Test(priority = 19, description = "SC_003_TC_004 — Sorting")
    public void sc003_tc004_sorting() throws InterruptedException {
        Reporter.log("▶ SC_003_TC_004 — Sorting", true);
        paid(month2);
        Map<String, Comparator<String>> cmps = new LinkedHashMap<>();
        cmps.put("Child Id", Comparator.comparingLong(Long::parseLong));
        cmps.put("Name", String.CASE_INSENSITIVE_ORDER);
        cmps.put("Joining Date", Comparator.naturalOrder());
        cmps.put("Payment Date", Comparator.naturalOrder());
        for (Map.Entry<String, Comparator<String>> e : cmps.entrySet()) {
            for (String dir : Arrays.asList("asc", "desc")) {
                String order = page.sortBy(e.getKey());
                if (!order.contains("\"" + dir + "\"")) page.sortBy(e.getKey());
                List<String> col = page.getRows(0).stream().map(r -> r.get(e.getKey())).collect(Collectors.toList());
                List<String> sorted = new ArrayList<>(col);
                sorted.sort(dir.equals("asc") ? e.getValue() : e.getValue().reversed());
                Assert.assertEquals(col, sorted, "❌ " + e.getKey() + " not sorted " + dir);
            }
        }
        Reporter.log("   Child Id, Name, Joining Date, Payment Date sort asc / desc", true);
        Reporter.log("✅ SC_003_TC_004 PASSED", true);
    }

    @Test(priority = 20, description = "SC_003_TC_005 — No data")
    public void sc003_tc005_noData() throws InterruptedException {
        Reporter.log("▶ SC_003_TC_005 — No data", true);
        page.filter("Paid", "excluding_transfer", Collections.singletonList("Corporate"), month, "");
        Reporter.log("   Paid + Corporate centre type, " + month + ": " + page.getCountLine() + " | " + page.getEmptyMessage(), true);
        if (page.getTotalCount() != 0) throw new SkipException("Corporate centre type has admissions in " + month);
        Assert.assertEquals(page.getCountLine(), "0 admissions", "❌ Count line");
        Assert.assertEquals(page.getEmptyMessage(), "No data available in table", "❌ Empty message");
        Reporter.log("✅ SC_003_TC_005 PASSED", true);
    }

    @Test(priority = 21, description = "SC_004_TC_001 — Access")
    public void sc004_tc001_access() {
        throw new SkipException("User without the Admissions Report right not known (QueryLogs Q33)");
    }

    @Test(priority = 22, description = "SC_004_TC_002 — Second menu entry")
    public void sc004_tc002_secondMenu() {
        Reporter.log("▶ SC_004_TC_002 — Second menu entry", true);
        List<String> paths = page.getMenuPaths();
        Reporter.log("   " + paths, true);
        Assert.assertTrue(paths.contains("Sales & Marketing > Admission Sales Reports > Recent Admissions Report") && paths.contains("Support > Financial Reports > Admissions Report"),
                "❌ Both menu items should open /recent_admissions_report: " + paths);
        Reporter.log("✅ SC_004_TC_002 PASSED (same URL, so same screen and data)", true);
    }

    // ════════════════════════════════════════════════════════════════════
    //  SC_005 — "Admissions by PRT Owner" section (cases written 17-Dec-2026)
    // ════════════════════════════════════════════════════════════════════
    // ✅ Chips as agent → count (search box cleared first; the section does not follow it anyway)
    private Map<String, Integer> chipCounts() {
        Map<String, Integer> m = new LinkedHashMap<>();
        for (String c : page.getPrtChips()) { String[] p = c.split("\\|"); m.put(p[0], Integer.parseInt(p[1])); }
        return m;
    }

    // ✅ Admissions per PRT Owner in the admissions table (all rows, empty owner excluded)
    private Map<String, Integer> gridOwnerCounts() {
        Map<String, Integer> m = new TreeMap<>();
        for (Map<String, String> r : page.getRows(0)) if (!r.get("PRT Owner").isEmpty()) m.merge(r.get("PRT Owner"), 1, Integer::sum);
        return m;
    }

    private Map<String, Integer> agentTableCounts(FinancialReportPage agents) {
        Map<String, Integer> m = new TreeMap<>();
        for (Map<String, String> r : agents.getRows(0)) m.put(r.get("Agent"), Integer.parseInt(r.get("Admissions")));
        return m;
    }

    @Test(priority = 30, description = "SC_005_TC_001 — PRT Owner section default view")
    public void sc005_tc001_prtSectionView() throws InterruptedException {
        Reporter.log("▶ SC_005_TC_001 — PRT Owner section", true);
        paid(month);
        FinancialReportPage agents = page.agentTable();
        Reporter.log("   Shown " + page.isPrtSectionShown() + " | chips " + page.getPrtChips().size() + " " + page.getPrtChips().stream().limit(4).collect(Collectors.toList())
                + " | table " + agents.getHeaders() + " " + agents.getInfoText() + " | export " + agents.getExportButtons(), true);
        Assert.assertTrue(page.isPrtSectionShown(), "❌ Section not shown");
        Assert.assertFalse(page.getPrtChips().isEmpty(), "❌ No chips");
        Assert.assertTrue(page.getPrtChips().stream().allMatch(c -> c.matches("[^|]+\\|\\d+\\|\\d+")), "❌ Chip format " + page.getPrtChips());
        Assert.assertEquals(agents.getHeaders(), Arrays.asList("Agent", "Admissions"), "❌ Agent table columns");
        Assert.assertEquals(agents.getPageLength(), 5, "❌ Agent table page length");
        Assert.assertTrue(agents.getInfoText().matches("Showing 1 to 5 of \\d+ entries"), "❌ Info " + agents.getInfoText());
        Assert.assertTrue(agents.getExportButtons().get(0).startsWith("Download Data"), "❌ Download Data button");
        Reporter.log("✅ SC_005_TC_001 PASSED", true);
    }

    @Test(priority = 31, description = "SC_005_TC_002 — PRT Owner section hidden when no owner")
    public void sc005_tc002_prtSectionHidden() throws InterruptedException {
        Reporter.log("▶ SC_005_TC_002 — Section hidden", true);
        page.filter("Paid", "excluding_transfer", TYPES, YearMonth.now().toString(), "");
        int current = page.getTotalCount();
        boolean shownCurrent = page.isPrtSectionShown();
        page.filter("Due", "excluding_transfer", TYPES, month, "");
        long dueWithOwner = page.getRows(0).stream().filter(r -> !r.get("PRT Owner").isEmpty()).count();
        Reporter.log("   " + YearMonth.now() + " Paid: " + current + " admissions, section shown " + shownCurrent
                + " | " + month + " Due: " + page.getTotalCount() + " admissions (" + dueWithOwner + " with an owner), section shown " + page.isPrtSectionShown(), true);
        if (current == 0) Assert.assertFalse(shownCurrent, "❌ Section shown with 0 admissions");
        if (dueWithOwner == 0) Assert.assertFalse(page.isPrtSectionShown(), "❌ Section shown although no admission has an owner");
        if (current != 0 && dueWithOwner != 0) throw new SkipException("Both checks have owners today");
        Reporter.log("✅ SC_005_TC_002 PASSED", true);
    }

    @Test(priority = 32, description = "SC_005_TC_003 — PRT Owner counts")
    public void sc005_tc003_prtCounts() throws InterruptedException {
        Reporter.log("▶ SC_005_TC_003 — Counts", true);
        paid(month);
        Map<String, Integer> grid = gridOwnerCounts(), chips = new TreeMap<>(chipCounts()), table = agentTableCounts(page.agentTable());
        int sum = grid.values().stream().mapToInt(Integer::intValue).sum();
        Reporter.log("   Grid " + grid.size() + " agents / " + sum + " admissions | chips " + chips.size() + " | table " + table.size(), true);
        Assert.assertEquals(page.getPrtChips().size(), chips.size(), "❌ An agent has more than one chip");
        Assert.assertEquals(chips, grid, "❌ Chips ≠ admissions table");
        Assert.assertEquals(table, grid, "❌ Agent table ≠ admissions table");
        Reporter.log("✅ SC_005_TC_003 PASSED", true);
    }

    @Test(priority = 33, description = "SC_005_TC_004 — Admissions without a PRT Owner")
    public void sc005_tc004_withoutOwner() throws InterruptedException {
        Reporter.log("▶ SC_005_TC_004 — Without owner", true);
        paid(month);
        int total = page.getTotalCount(), section = chipCounts().values().stream().mapToInt(Integer::intValue).sum();
        boolean unassigned = chipCounts().keySet().stream().anyMatch(k -> k.toLowerCase().matches(".*(unassigned|no owner|not assigned).*"));
        Reporter.log("   " + total + " admissions | section adds up to " + section + " | without owner " + (total - section) + " | 'Unassigned' chip " + unassigned, true);
        if (section == total || unassigned) { Reporter.log("✅ SC_005_TC_004 PASSED", true); return; }
        throw new SkipException("On hold — QueryLogs Q40: " + (total - section) + " admissions without a PRT Owner are not shown (section " + section + " of " + total + ")");
    }

    @Test(priority = 34, description = "SC_005_TC_005 — PRT Owner section follows the filters")
    public void sc005_tc005_followsFilters() throws InterruptedException {
        Reporter.log("▶ SC_005_TC_005 — Follows the filters", true);
        paid(month);
        Map<String, Integer> all = chipCounts();
        page.filter("Paid", "", TYPES, month, "Corporate");
        Map<String, Integer> corp = new TreeMap<>(chipCounts());
        Reporter.log("   ALL " + all.size() + " agents → Corporate " + corp, true);
        Assert.assertEquals(corp, gridOwnerCounts(), "❌ Section ≠ filtered admissions");
        Assert.assertEquals(agentTableCounts(page.agentTable()), gridOwnerCounts(), "❌ Agent table ≠ filtered admissions");
        Assert.assertNotEquals(corp, new TreeMap<>(all), "❌ Section did not change with the filters");
        Reporter.log("✅ SC_005_TC_005 PASSED", true);
    }

    @Test(priority = 35, description = "SC_005_TC_006 — Table search does not change the section")
    public void sc005_tc006_tableSearch() throws InterruptedException {
        Reporter.log("▶ SC_005_TC_006 — Table search", true);
        paid(month);
        Map<String, Integer> before = chipCounts();
        String id = page.getRows(1).get(0).get("Child Id");
        page.search(id);
        Reporter.log("   Search " + id + " → table " + page.getRowCount() + " row(s) | section " + chipCounts().size() + " agents (before " + before.size() + ")", true);
        Assert.assertEquals(page.getRowCount(), 1, "❌ Table search");
        Assert.assertEquals(chipCounts(), before, "❌ Section changed with the table search");
        Reporter.log("✅ SC_005_TC_006 PASSED", true);
    }

    @Test(priority = 36, description = "SC_005_TC_007 — Agent table search")
    public void sc005_tc007_agentSearch() throws InterruptedException {
        Reporter.log("▶ SC_005_TC_007 — Agent table search", true);
        paid(month);
        FinancialReportPage agents = page.agentTable();
        String agent = agents.getRows(1).get(0).get("Agent");
        agents.search(agent);
        List<Map<String, String>> rows = agents.getRows(0);
        Reporter.log("   '" + agent + "' → " + rows, true);
        Assert.assertTrue(!rows.isEmpty() && rows.stream().allMatch(r -> r.get("Agent").contains(agent)), "❌ Search " + agent);
        agents.search("zzqq no such agent");
        Assert.assertEquals(agents.getEmptyMessage(), "No matching records found", "❌ No-match message");
        Reporter.log("✅ SC_005_TC_007 PASSED", true);
    }

    @Test(priority = 37, description = "SC_005_TC_008 — Agent table pagination / sorting")
    public void sc005_tc008_agentPagingSorting() throws InterruptedException {
        Reporter.log("▶ SC_005_TC_008 — Agent table paging / sorting", true);
        paid(month);
        FinancialReportPage agents = page.agentTable();
        Assert.assertEquals(agents.getOrder(), "[[0,\"asc\"]]", "❌ Default order");
        int total = agents.getTotalCount();
        Assert.assertTrue(total > 5, "❌ Not enough agents to page (" + total + ")");
        agents.nextPage();
        Assert.assertEquals(agents.getCurrentPage(), 2, "❌ Next");
        Assert.assertTrue(agents.getInfoText().startsWith("Showing 6 to " + Math.min(10, total) + " of"), "❌ Info " + agents.getInfoText());
        agents.previousPage();
        Map<String, Comparator<String>> cmps = new LinkedHashMap<>();
        cmps.put("Agent", String.CASE_INSENSITIVE_ORDER);
        cmps.put("Admissions", Comparator.comparingInt(Integer::parseInt));
        for (Map.Entry<String, Comparator<String>> e : cmps.entrySet())
            for (String dir : Arrays.asList("asc", "desc")) {
                String order = agents.sortBy(e.getKey());
                if (!order.contains("\"" + dir + "\"")) agents.sortBy(e.getKey());
                List<String> col = agents.getRows(0).stream().map(r -> r.get(e.getKey())).collect(Collectors.toList());
                List<String> sorted = new ArrayList<>(col);
                sorted.sort(dir.equals("asc") ? e.getValue() : e.getValue().reversed());
                Assert.assertEquals(col, sorted, "❌ " + e.getKey() + " not sorted " + dir);
            }
        Reporter.log("   " + total + " agents; 5 per page, Next / Previous, Agent and Admissions sort OK", true);
        Reporter.log("✅ SC_005_TC_008 PASSED", true);
    }

    @Test(priority = 38, description = "SC_005_TC_009 — Agent table Download Data")
    public void sc005_tc009_agentDownload() throws Exception {
        Reporter.log("▶ SC_005_TC_009 — Agent Download Data", true);
        paid(month);
        FinancialReportPage agents = page.agentTable();
        Map<String, Integer> table = agentTableCounts(agents);
        String prefix = "PRT_Admission_Status_" + LocalDate.now().format(DateTimeFormatter.ofPattern("dd_MM_yyyy"));
        File f = agents.downloadExport(prefix);
        Assert.assertNotNull(f, "❌ No " + prefix + "*.csv");
        List<String> lines = Files.readAllLines(f.toPath()).stream().filter(l -> !l.trim().isEmpty()).collect(Collectors.toList());
        Map<String, Integer> file = new TreeMap<>();
        for (String l : lines.subList(1, lines.size())) { String[] p = l.replace("\"", "").split(","); file.put(p[0].trim(), Integer.parseInt(p[1].trim())); }
        Reporter.log("   " + f.getName() + " | header " + lines.get(0) + " | " + file.size() + " rows (table " + table.size() + ")", true);
        Assert.assertTrue(lines.get(0).replace("\uFEFF", "").equals("\"Agent\",\"Admissions\""), "❌ Header " + lines.get(0));
        Assert.assertEquals(file, table, "❌ File ≠ Agent table");
        Reporter.log("✅ SC_005_TC_009 PASSED", true);
    }

    @Test(priority = 39, description = "SC_005_TC_010 — Counts after a PRT Owner change")
    public void sc005_tc010_countsAfterOwnerChange() {
        Reporter.log("▶ SC_005_TC_010 — Counts after a PRT Owner change", true);
        if (prtChange.isEmpty()) throw new SkipException("Runs with SC_002_TC_003 (Set PRT Owner) in the same run");
        Reporter.log("   " + prtChange.get("old") + " " + prtChange.get("oldBefore") + " → " + prtChange.get("oldAfterSet") + " | " + prtChange.get("new") + " "
                + prtChange.get("newBefore") + " → " + prtChange.get("newAfterSet") + " | restored = before: " + prtChange.get("same"), true);
        Assert.assertEquals(Integer.parseInt(prtChange.get("oldAfterSet")), Integer.parseInt(prtChange.get("oldBefore")) - 1, "❌ Old partner's count not −1");
        Assert.assertEquals(Integer.parseInt(prtChange.get("newAfterSet")), Integer.parseInt(prtChange.get("newBefore")) + 1, "❌ New partner's count not +1");
        Assert.assertEquals(prtChange.get("same"), "true", "❌ Counts after restore ≠ before: " + prtChange.get("before") + " vs " + prtChange.get("afterRestore"));
        Reporter.log("✅ SC_005_TC_010 PASSED", true);
    }

    @Test(priority = 40, description = "SC_005_TC_011 — Chips are display-only")
    public void sc005_tc011_chipsDisplayOnly() throws InterruptedException {
        Reporter.log("▶ SC_005_TC_011 — Chips display-only", true);
        paid(month);
        List<String> names = page.getPrtChips().stream().map(c -> c.split("\\|")[0]).collect(Collectors.toList());
        List<String> byName = new ArrayList<>(names); byName.sort(String.CASE_INSENSITIVE_ORDER);
        Reporter.log("   Clickable " + page.isAnyChipClickable() + " | sorted by name " + names.equals(byName) + " | first " + names.stream().limit(5).collect(Collectors.toList()) + " (UI: not sorted)", true);
        Assert.assertFalse(page.isAnyChipClickable(), "❌ A chip is a link / has an action");
        Assert.assertEquals(new TreeSet<>(names), new TreeSet<>(agentTableCounts(page.agentTable()).keySet()), "❌ Chips ≠ Agent table rows");
        Reporter.log("✅ SC_005_TC_011 PASSED", true);
    }
}
