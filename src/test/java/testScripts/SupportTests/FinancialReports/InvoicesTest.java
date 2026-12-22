package testScripts.SupportTests.FinancialReports;

import org.testng.Assert;
import org.testng.Reporter;
import org.testng.SkipException;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.BeforeMethod;
import org.testng.annotations.Test;
import pages.Navigations;
import pages.Support.FinancialReports.InvoicesPage;
import utils.BaseTest;

import java.io.File;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;

// ═══════════════════════════════════════════════════════════════
// INVOICES (Support → Financial Reports → Invoices, /invoices)
// Test cases: TC_Financial_Report_Dec2026.xlsx, sheet TC_Invoices (SC_001_TC_001–022), written 03-Dec-2026
// from TC_Financial_Reports.xlsx + the live screen. Runs as Rakesh (no user switch).
// Automated separately from Update Payments (same screen, different access and purpose — user, 2026-12-03).
//
// Saves approved by the user (2026-12-03): void one fully-due invoice per run (TC_013), revert a part
// credit adjustment and adjust it back (TC_020), adjust one invoice from credit balance when an icon exists
// (TC_012 / TC_015).
// ═══════════════════════════════════════════════════════════════
public class InvoicesTest extends BaseTest {

    private static final List<String> VISIBLE_COLUMNS = Arrays.asList("Invoice #", "Invoice Series", "Child Name", "Center",
            "Amount", "Paid Amount", "Status", "Invoice Date", "Admission Status", "Due Date", "Action");
    private static final List<String> HIDDEN_COLUMNS = Arrays.asList("Child #", "Room", "Program", "Payment Date");
    private static final String VOID_REASON = "QA automation - Invoices void test (approved by Sunita Gautam, 03-Dec-2026)";
    private static final DateTimeFormatter ISO = DateTimeFormatter.ofPattern("yyyy-MM-dd");
    private static final File DOWNLOADS = new File(System.getProperty("user.home"), "Downloads");

    Navigations navigations;
    InvoicesPage page;

    @BeforeClass(alwaysRun = true)
    public void setUp() throws InterruptedException {
        navigations = new Navigations(driver);
        acknowledgePolicyNotificationIfPresent();
        closeNotificationDropdownIfOpen();
    }

    @BeforeMethod(alwaysRun = true)
    public void openScreen() throws InterruptedException {
        dismissAlertIfPresent();
        reopen();
    }

    private void reopen() throws InterruptedException {
        navigations.goToInvoicesReport();
        dismissAlertIfPresent();
        page = new InvoicesPage(driver);
        Assert.assertTrue(page.isPageLoaded(), "❌ Invoices did not load");
        // The server keeps the last filter in the session — start every test from the defaults
        if (!page.getAdmissionId().isEmpty() || !"Due, Overdue".equals(page.getMultiselectButtonText("sr_invoice_status"))
                || !"Current Year".equals(page.getSelectedValue("filter_month"))
                || !"No Filters".equals(page.getMultiselectButtonText("sr_center_id"))
                || !"No Filters".equals(page.getMultiselectButtonText("sr_ownership"))
                || !"No Filters".equals(page.getMultiselectButtonText("sr_city_id"))) {
            page.clickReset();
            page = new InvoicesPage(driver);
        }
    }

    private static double amount(String s) {
        String v = s.replaceAll("[^0-9.\\-]", "");
        return v.isEmpty() ? 0 : Double.parseDouble(v);
    }

    private static LocalDate invoiceDate(String s) {
        return LocalDate.parse(s.substring(0, 10), ISO);
    }

    private void assertDatesWithin(List<String> dates, LocalDate from, LocalDate to, String what) {
        Assert.assertFalse(dates.isEmpty(), "❌ No rows for " + what);
        for (String d : dates) {
            LocalDate x = invoiceDate(d);
            Assert.assertFalse(x.isBefore(from) || x.isAfter(to), "❌ " + what + ": invoice date " + d + " outside " + from + " → " + to);
        }
    }

    private void filterStatus(String status, String period) throws InterruptedException {
        page.multiselectOnly("sr_invoice_status", status);
        page.selectByValue("filter_month", period);
        page.clickFilter();
    }

    private File waitForCsv(String prefix, long start) throws InterruptedException {
        File csv = null;
        for (int i = 0; i < 60 && csv == null; i++) {
            File[] f = DOWNLOADS.listFiles((d, n) -> n.startsWith(prefix) && n.endsWith(".csv"));
            if (f != null) for (File x : f) if (x.lastModified() >= start - 2000 && (csv == null || x.lastModified() > csv.lastModified())) csv = x;
            if (csv == null) Thread.sleep(1000);
        }
        return csv;
    }

    // ════════════════════════════════════════════════════════════════════
    @Test(priority = 1, description = "SC_001_TC_001 — Default view of Invoices")
    public void sc001_tc001_defaultView() {
        Reporter.log("▶ SC_001_TC_001 — Default view", true);
        Assert.assertEquals(page.getMenuPath(), "Support > Financial Reports > Invoices", "❌ Menu path");
        Assert.assertTrue(page.getAllMenuPaths().contains("Children > Billing > Invoices"), "❌ Second menu entry: " + page.getAllMenuPaths());

        String dateOption = page.getSelectedText("filter_month");
        Assert.assertTrue(dateOption.startsWith("Current Year"), "❌ Invoice Date default: " + dateOption);
        Assert.assertEquals(page.getHeading(), "Invoice Records " + dateOption, "❌ Heading");

        String notes = page.getNotes();
        Reporter.log("   Notes: " + notes, true);
        Assert.assertTrue(notes.contains("Void Invoice: Invoice can only be voided if it is entirely due."), "❌ Note Void: " + notes);
        Assert.assertTrue(notes.contains("Adjust Invoice: Amount will be adjusted from credit balance for a child(If any)"), "❌ Note Adjust: " + notes);
        Assert.assertTrue(notes.contains("Adjust Excess Payment: Amount will be adjusted from excess payment balance for a child(If any)"), "❌ Note Excess: " + notes);

        List<String> labels = page.getFilterLabels();
        Reporter.log("   Filter labels: " + labels, true);
        for (String l : Arrays.asList("Admission ID", "Center", "Ownership", "City", "Invoice Status", "Invoice Date"))
            Assert.assertTrue(labels.contains(l), "❌ Filter label missing: " + l + " in " + labels);
        Assert.assertEquals(page.getMultiselectButtonText("sr_center_id"), "No Filters", "❌ Center default");
        Assert.assertEquals(page.getMultiselectButtonText("sr_ownership"), "No Filters", "❌ Ownership default");
        Assert.assertEquals(page.getMultiselectButtonText("sr_city_id"), "No Filters", "❌ City default");
        Assert.assertEquals(page.getMultiselectButtonText("sr_invoice_status"), "Due, Overdue", "❌ Invoice Status default");
        List<String> ownership = page.getMultiselectOptions("sr_ownership");
        Reporter.log("   Ownership options: " + ownership, true);
        Assert.assertTrue(ownership.containsAll(Arrays.asList("COCO", "Franchise", "Onsite")), "❌ Ownership options " + ownership);
        Assert.assertEquals(page.getMultiselectOptions("sr_invoice_status"), Arrays.asList("Due", "Overdue", "Paid", "Voided"), "❌ Status options");
        Assert.assertEquals(page.getAdmissionId(), "", "❌ Admission ID should be empty");
        Assert.assertFalse(page.isMonthRangeVisible(), "❌ Month range should be hidden by default");

        List<String> vis = page.getVisibleColumnHeaders();
        Reporter.log("   Visible columns: " + vis, true);
        Assert.assertEquals(vis.subList(vis.size() - VISIBLE_COLUMNS.size(), vis.size()), VISIBLE_COLUMNS, "❌ Visible columns");
        Assert.assertTrue(page.getAllColumnHeaders().containsAll(HIDDEN_COLUMNS), "❌ Hidden columns: " + page.getAllColumnHeaders());

        List<String> buttons = page.getTableButtons();
        Reporter.log("   Buttons: " + buttons + " | info: " + page.getInfoText() + " | note: " + page.getMaxRowsNote(), true);
        Assert.assertEquals(buttons.get(0), "Download Report", "❌ Download Report button");
        Assert.assertTrue(buttons.size() > 1 && buttons.get(1).matches("Download All [\\d,]+ Records"), "❌ Download All button: " + buttons);
        Assert.assertTrue(page.isSearchVisible(), "❌ Search not visible");
        Assert.assertTrue(page.isPaginationVisible(), "❌ Pagination not visible");
        Assert.assertEquals(page.getPageLength(), 20, "❌ Page length");
        Assert.assertTrue(page.getInfoText().matches("Showing 1 to 20 of [\\d,]+ entries"), "❌ Info: " + page.getInfoText());
        Assert.assertTrue(Arrays.asList("Payment Due", "Payment Overdue").containsAll(new TreeSet<>(page.getColumnValues("Status"))), "❌ Default statuses");
        Reporter.log("✅ SC_001_TC_001 PASSED", true);
    }

    @Test(priority = 2, description = "SC_001_TC_002 — Filter + No data available in table")
    public void sc001_tc002_filterAndNoData() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_002 — Filter + no data", true);
        page.multiselectOnly("sr_invoice_status", "Due");
        page.multiselectOnly("sr_ownership", "COCO");
        page.clickFilter();
        Set<String> st = new TreeSet<>(page.getColumnValues("Status"));
        Reporter.log("   Due + COCO → " + page.getRowCount() + " rows, statuses " + st, true);
        Assert.assertTrue(page.getRowCount() > 0, "❌ No Due COCO invoices");
        Assert.assertEquals(st, Collections.singleton("Payment Due"), "❌ Status filter not applied");
        Assert.assertEquals(page.getMultiselectSelected("sr_ownership"), Collections.singletonList("COCO"), "❌ Ownership not kept");

        page.enterAdmissionId("99999999");
        page.clickFilter();
        Assert.assertEquals(page.getRowCount(), 0, "❌ Rows for a non-existent Admission ID");
        Assert.assertEquals(page.getEmptyTableMessage(), "No data available in table", "❌ Empty message");
        Assert.assertEquals(page.getInfoText(), "Showing 0 to 0 of 0 entries", "❌ Info");
        Reporter.log("✅ SC_001_TC_002 PASSED", true);
    }

    @Test(priority = 3, description = "SC_001_TC_003 — Invoice Status Paid: only Paid rows, no Void / Adjust")
    public void sc001_tc003_statusPaid() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_003 — Status Paid", true);
        filterStatus("Paid", "Current Year");
        Set<String> st = new TreeSet<>(page.getColumnValues("Status"));
        Reporter.log("   Paid → " + page.getRowCount() + " rows, statuses " + st + ", actions " + page.getActionSets(), true);
        Assert.assertTrue(page.getRowCount() > 0, "❌ No Paid invoices this year");
        Assert.assertEquals(st, Collections.singleton("Paid"), "❌ Statuses for Paid: " + st);
        List<String> amt = page.getColumnValues("Amount"), paid = page.getColumnValues("Paid Amount");
        for (int i = 0; i < amt.size(); i++)
            Assert.assertEquals(amount(paid.get(i)), amount(amt.get(i)), 0.01, "❌ Paid row with Paid Amount ≠ Amount: " + amt.get(i) + " / " + paid.get(i));
        Map<String, Long> acts = page.getActionSets();
        Assert.assertTrue(acts.keySet().stream().allMatch(k -> k.startsWith("details") && !k.contains("void") && !k.contains("credit")
                && !k.contains("security") && !k.contains("excess")), "❌ Void / Adjust on a Paid invoice: " + acts);
        // Paid rows can carry "Revert Credit Adjustment for Unpaid Invoice" — open query (QueryLogs Q27), logged only
        Reporter.log("   ⚠ Paid rows with Revert: " + acts.getOrDefault("details+revert", 0L) + " (Q27)", true);
        String id = page.getColumnValues("Invoice #").get(0);
        Assert.assertTrue(page.getPdfHref(id).contains("/api/invoice/downloadpdf?q="), "❌ Invoice # PDF link on a Paid row");
        Reporter.log("✅ SC_001_TC_003 PASSED", true);
    }

    @Test(priority = 4, description = "SC_001_TC_004 — Invoice Status Due / Overdue and their actions")
    public void sc001_tc004_statusDueOverdue() {
        Reporter.log("▶ SC_001_TC_004 — Status Due / Overdue", true);
        Set<String> st = new TreeSet<>(page.getColumnValues("Status"));
        Map<String, Long> acts = page.getActionSets();
        Reporter.log("   Statuses " + st + " | actions " + acts, true);
        Assert.assertTrue(Arrays.asList("Payment Due", "Payment Overdue").containsAll(st), "❌ Statuses: " + st);
        Assert.assertTrue(acts.keySet().stream().allMatch(k -> k.startsWith("details")), "❌ A row has no Invoice Details icon: " + acts);
        Assert.assertTrue(acts.keySet().stream().anyMatch(k -> k.contains("void")), "❌ No Void icon on any due invoice");
        // Source sheet expected an "Update" button too — not on this screen (QueryLogs Q10)
        Reporter.log("✅ SC_001_TC_004 PASSED", true);
    }

    @Test(priority = 5, description = "SC_001_TC_005 — Invoice Status Voided")
    public void sc001_tc005_statusVoided() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_005 — Status Voided", true);
        filterStatus("Voided", "Current Year");
        Set<String> st = new TreeSet<>(page.getColumnValues("Status"));
        Reporter.log("   Voided → " + page.getRowCount() + " rows, statuses " + st + ", last column '" + page.getLastColumnHeader() + "', actions " + page.getActionSets(), true);
        Assert.assertTrue(page.getRowCount() > 0, "❌ No Voided invoices this year");
        Assert.assertTrue(Arrays.asList("Voided", "Void").containsAll(st), "❌ Statuses for Voided: " + st);
        // Two labels for voided invoices ("Voided" and "Void") — open query (QueryLogs Q28), logged only
        Reporter.log("   ⚠ Status labels: " + page.getStatusCounts() + " (Q28)", true);
        Assert.assertTrue(page.getActionSets().keySet().stream().noneMatch(k -> k.contains("void") || k.contains("credit")), "❌ Void / Adjust on a voided invoice");
        // Source sheet: the Action column changes to "Voided On" — open query QueryLogs Q11, logged only
        Reporter.log("   ⚠ Last column header: '" + page.getLastColumnHeader() + "' (sheet expects 'Voided On', Q11)", true);
        Reporter.log("✅ SC_001_TC_005 PASSED", true);
    }

    @Test(priority = 6, description = "SC_001_TC_006 — Search")
    public void sc001_tc006_search() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_006 — Search", true);
        int total = page.getRowCount();
        String id = page.getColumnValues("Invoice #").get(3);
        Map<String, String> row = page.getRow(id);
        page.searchTable(row.get("Child Name"));
        Reporter.log("   '" + row.get("Child Name") + "' → " + page.getRowCount() + " rows", true);
        Assert.assertTrue(page.getRowCount() < total, "❌ Name search did not narrow the list");
        Assert.assertTrue(page.getColumnValues("Invoice #").contains(id), "❌ Name search lost invoice " + id);
        page.searchTable(row.get("Invoice Series"));
        Assert.assertTrue(page.getColumnValues("Invoice Series").contains(row.get("Invoice Series")), "❌ Invoice number search");
        page.searchTable("");
        Assert.assertEquals(page.getRowCount(), total, "❌ Clearing the search");
        page.searchTable("zzqq-no-such-invoice");
        Assert.assertEquals(page.getEmptyTableMessage(), "No matching records found", "❌ No-match message");
        Reporter.log("✅ SC_001_TC_006 PASSED", true);
    }

    @Test(priority = 7, description = "SC_001_TC_007 — Download Report (shown rows)")
    public void sc001_tc007_downloadReport() throws Exception {
        Reporter.log("▶ SC_001_TC_007 — Download Report", true);
        String title = page.getDownloadReportTitle();
        Reporter.log("   Export title: " + title, true);
        Assert.assertTrue(title.matches("Invoices_Report_Current_Year_Jan_\\d{4}_-_Dec_\\d{4}_\\d{2}_\\d{2}_\\d{4}__\\d{6}"), "❌ Export title: " + title);
        Assert.assertFalse(title.contains("nbsp"), "❌ 'nbsp' in the file name");

        page.enterAdmissionId(page.getColumnValues("Child #").get(0));
        page.clickFilter();
        List<String> ids = page.getColumnValues("Invoice #");
        long start = System.currentTimeMillis();
        page.clickDownloadReport();
        File csv = waitForCsv("Invoices_Report", start);
        Assert.assertNotNull(csv, "❌ No Invoices_Report*.csv downloaded");
        List<String> lines = Files.readAllLines(csv.toPath());
        lines.removeIf(String::isEmpty);
        String header = lines.get(0).replace(' ', ' ');
        Reporter.log("   " + csv.getName() + " | " + lines.size() + " lines | " + header, true);
        for (String h : Arrays.asList("Invoice #", "Invoice Series", "Child #", "Child Name", "Center", "Room", "Program", "Amount",
                "Paid Amount", "Status", "Invoice Date", "Payment Date", "Admission Status", "Due Date"))
            Assert.assertTrue(header.contains("\"" + h + "\""), "❌ CSV column missing: " + h);
        Assert.assertFalse(header.contains("Action"), "❌ CSV has the Action column");
        Assert.assertEquals(lines.size() - 1, ids.size(), "❌ CSV rows ≠ grid rows");
        for (String id : ids) Assert.assertTrue(lines.stream().anyMatch(l -> l.startsWith("\"" + id + "\"")), "❌ Invoice " + id + " missing in CSV");
        Reporter.log("✅ SC_001_TC_007 PASSED", true);
    }

    @Test(priority = 8, description = "SC_001_TC_008 — Max 1,000 rows note + Download All <N> Records")
    public void sc001_tc008_downloadAll() throws Exception {
        Reporter.log("▶ SC_001_TC_008 — Download All", true);
        String note = page.getMaxRowsNote();
        Reporter.log("   Note: " + note, true);
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("Total (\\d+) invoices found but max 1000 invoices are shown\\. Please restrict your search criteria").matcher(note);
        Assert.assertTrue(m.find(), "❌ Max-rows note: " + note);
        int total = Integer.parseInt(m.group(1));
        Assert.assertTrue(total > 1000, "❌ Total should be over 1000: " + total);
        Assert.assertEquals(page.getRowCount(), 1000, "❌ Grid should hold 1000 rows");
        Assert.assertTrue(page.getTableButtons().contains("Download All " + total + " Records"), "❌ Download All count ≠ note: " + page.getTableButtons());

        long start = System.currentTimeMillis();
        page.clickDownloadAll();
        File csv = waitForCsv("Invoice", start);
        Assert.assertNotNull(csv, "❌ No Invoice*.csv downloaded by Download All");
        List<String> lines = Files.readAllLines(csv.toPath());
        lines.removeIf(String::isEmpty);
        String header = lines.get(0).replace("\"", "");
        long rows = lines.stream().filter(l -> l.matches("^\\d+,.*")).count();
        Reporter.log("   " + csv.getName() + " | " + rows + " rows | " + header, true);
        Assert.assertTrue(csv.getName().matches("Invoice_Report_\\d{1,2}_[A-Za-z]+_\\d{4}_\\d{6}\\.csv"), "❌ File name: " + csv.getName());
        for (String h : Arrays.asList("Invoice ID", "Invoice Series", "Child ID", "Child Name", "Center", "Room", "Program", "Amount", "Paid Amount",
                "Pending Amount", "Invoice Date", "Invoice Due Date", "Invoice Status", "Admission Status", "Invoice Reference", "Payment Mode",
                "Declaration Date", "Offline Payment Status"))
            Assert.assertTrue(header.toLowerCase().contains(h.toLowerCase()), "❌ Download All column missing: " + h);
        Assert.assertEquals(rows, total, "❌ Download All rows ≠ total in the note");
        // ✅ The last line is a Total row with SUM formulas — they must sit under Amount, Paid Amount and Pending Amount
        List<String> cols = Arrays.asList(header.split(","));
        String totalLine = lines.get(lines.size() - 1);
        Reporter.log("   Total row: " + totalLine, true);
        Assert.assertTrue(totalLine.startsWith("Total,"), "❌ No Total row: " + totalLine);
        List<String> cells = Arrays.asList(totalLine.split(",", -1));
        for (String h : Arrays.asList("Amount", "Paid Amount", "Pending Amount")) {
            int i = cols.indexOf(h);
            String col = String.valueOf((char) ('A' + i));
            Assert.assertTrue(i >= 0 && i < cells.size() && cells.get(i).startsWith("=SUM(" + col),
                    "❌ Total row: no SUM under '" + h + "' (column " + col + "); formulas are " + cells.stream().filter(x -> x.startsWith("=")).collect(java.util.stream.Collectors.toList()));
        }

        // ✅ A small result has no note
        page.enterAdmissionId(page.getColumnValues("Child #").get(0));
        page.clickFilter();
        Assert.assertEquals(page.getMaxRowsNote(), "", "❌ Note shown for a small result");
        Reporter.log("✅ SC_001_TC_008 PASSED", true);
    }

    @Test(priority = 9, description = "SC_001_TC_009 — Pagination (20 per page)")
    public void sc001_tc009_pagination() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_009 — Pagination", true);
        Assert.assertEquals(page.getPageRowCount(), 20, "❌ Rows on page 1");
        List<String> p1 = page.getPageColumnValues("Invoice #");
        page.clickPageNumber("2");
        Assert.assertEquals(page.getCurrentPage(), 2, "❌ Page 2");
        Assert.assertTrue(page.getInfoText().startsWith("Showing 21 to 40 of"), "❌ Info page 2: " + page.getInfoText());
        Assert.assertTrue(Collections.disjoint(p1, page.getPageColumnValues("Invoice #")), "❌ Page 2 repeats page 1");
        page.clickNextPage();
        Assert.assertEquals(page.getCurrentPage(), 3, "❌ Next → page 3");
        page.clickPreviousPage();
        Assert.assertEquals(page.getCurrentPage(), 2, "❌ Previous → page 2");
        Reporter.log("✅ SC_001_TC_009 PASSED", true);
    }

    @Test(priority = 10, description = "SC_001_TC_010 — Column sorting")
    public void sc001_tc010_sorting() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_010 — Sorting", true);
        Assert.assertTrue(page.getHeaderSortClass("Invoice Date").contains("sorting_desc"), "❌ Default sort Invoice Date desc: " + page.getHeaderSortClass("Invoice Date"));
        page.clickColumnHeader("Invoice #");
        List<Long> asc = new ArrayList<>();
        for (String v : page.getOrderedColumnValues("Invoice #")) asc.add(Long.parseLong(v));
        List<Long> s = new ArrayList<>(asc);
        Collections.sort(s);
        Assert.assertEquals(asc, s, "❌ Invoice # ascending");
        page.clickColumnHeader("Invoice #");
        List<Long> desc = new ArrayList<>();
        for (String v : page.getOrderedColumnValues("Invoice #")) desc.add(Long.parseLong(v));
        s.sort(Collections.reverseOrder());
        Assert.assertEquals(desc, s, "❌ Invoice # descending");
        page.clickColumnHeader("Amount");
        List<Double> am = new ArrayList<>();
        for (String v : page.getOrderedColumnValues("Amount")) am.add(amount(v));
        List<Double> sa = new ArrayList<>(am);
        Collections.sort(sa);
        Assert.assertEquals(am, sa, "❌ Amount ascending (numeric)");
        // DataTables sorts the raw, lower-cased text — some names start with a space and sort first
        page.clickColumnHeader("Child Name");
        List<String> n = page.getOrderedRawColumnValues("Child Name");
        List<String> sn = new ArrayList<>(n);
        sn.sort(Comparator.comparing(String::toLowerCase));
        Reporter.log("   Child Name first values: " + n.subList(0, 3), true);
        if (page.getHeaderSortClass("Child Name").contains("sorting_desc")) Collections.reverse(sn);
        Assert.assertEquals(n, sn, "❌ Child Name sort");
        for (String col : Arrays.asList("Invoice Date", "Due Date")) {
            page.clickColumnHeader(col);
            List<String> d = page.getOrderedColumnValues(col);
            List<String> sd = new ArrayList<>(d);
            if (page.getHeaderSortClass(col).contains("sorting_desc")) sd.sort(Collections.reverseOrder());
            else Collections.sort(sd);
            Assert.assertEquals(d, sd, "❌ " + col + " sort");
        }
        Reporter.log("✅ SC_001_TC_010 PASSED", true);
    }

    @Test(priority = 11, description = "SC_001_TC_011 — Invoice Details popover")
    public void sc001_tc011_invoiceDetails() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_011 — Invoice Details", true);
        String child = page.getColumnValues("Child #").get(0);
        page.enterAdmissionId(child);
        page.multiselectOnly("sr_invoice_status", "Due", "Overdue");
        page.clickFilter();
        String id = page.getColumnValues("Invoice #").get(0);
        Map<String, String> row = page.getRow(id);
        String text = page.openInvoiceDetailsPopover(id);
        Reporter.log("   " + id + ": " + text, true);
        Assert.assertTrue(text.toUpperCase().contains("INVOICE DETAILS (" + id + ")"), "❌ Popover title: " + text);
        for (String f : Arrays.asList("Child Name", "Center", "Invoice Status", "Amount", "Paid Amount", "Pending Amount", "Due Date", "Total Reminder Sent"))
            Assert.assertTrue(text.contains(f), "❌ Popover field missing: " + f);
        Assert.assertTrue(text.toUpperCase().contains(row.get("Child Name").toUpperCase()), "❌ Child name");
        Assert.assertTrue(text.contains(row.get("Center")), "❌ Centre");
        Assert.assertTrue(text.contains(row.get("Status")), "❌ Status");
        double pending = amount(row.get("Amount")) - amount(row.get("Paid Amount"));
        Assert.assertTrue(text.replace(",", "").contains(String.format("Pending Amount %.2f", pending)), "❌ Pending Amount ≠ " + pending);
        Reporter.log("✅ SC_001_TC_011 PASSED", true);
    }

    // ═══════════════ Adjust / Void / Revert (save on UAT, approved 03-Dec-2026) ═══════════════
    // Tooltip / confirm / message changed by 16-Dec-2026 (same as Update Payments): tooltip "… Credit Balance (any invoice)
    // - Rs. <x>", confirm "₹<used> credit balance will be adjusted against Invoice #<id>. Continue?", message "₹<used>
    // adjusted to Invoice #<id>. Remaining due: ₹<x>." (used = the smaller of due and credit)
    static final String TIP_AMOUNTS = "Due Amount - Rs\\. ?([\\d,.]+) Credit Balance \\(any invoice\\) - Rs\\. ?([\\d,.]+)";

    private String adjustFromCredit(List<String> r) throws InterruptedException {
        String id = r.get(0);
        String tip = page.getActionTooltip(id, ".adjust_credits_button[data-type=credit_adjust]");
        Reporter.log("   Invoice " + id + " child " + r.get(1) + " | " + tip, true);
        Assert.assertTrue(tip.matches("Adjust Invoice #" + id + " From Credit Balance " + TIP_AMOUNTS), "❌ Tooltip: " + tip);
        java.util.regex.Matcher m = java.util.regex.Pattern.compile(TIP_AMOUNTS).matcher(tip);
        Assert.assertTrue(m.find());
        double due = amount(m.group(1)), credit = amount(m.group(2));
        String used = String.format("₹%,.2f", Math.min(due, credit));
        page.startCapture(true);
        String result = page.clickAdjust(id, "credit_adjust");
        Reporter.log("   Confirms: " + page.getCapturedConfirms() + " | result: " + result + " | " + page.getPageMessage(), true);
        Assert.assertEquals(page.getCapturedConfirms(), Collections.singletonList(
                used + " credit balance will be adjusted against Invoice #" + id + ". Continue?"), "❌ Confirm text");
        Assert.assertEquals(result, "Credits Adjusted", "❌ Adjust result: " + result + " " + page.getPageMessage());
        Assert.assertEquals(page.getPageMessage(), used + " adjusted to Invoice #" + id + ". Remaining due: "
                + String.format("₹%,.2f", Math.max(0, due - credit)) + ".", "❌ Adjust message");
        return tip;
    }

    private Map<String, String> rowAfter(String child, String id) throws InterruptedException {
        reopen();
        page.enterAdmissionId(child);
        page.multiselectOnly("sr_invoice_status", "Due", "Overdue", "Paid", "Voided");
        page.selectByValue("filter_month", "");
        page.clickFilter();
        Map<String, String> r = page.getRow(id);
        Reporter.log("   After: " + r, true);
        return r;
    }

    @Test(priority = 12, description = "SC_001_TC_012 / TC_015 — Adjust invoice from credit balance (full or up to the credit)")
    public void sc001_tc012_adjustFromCreditBalance() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_012 — Adjust from credit balance", true);
        List<List<String>> rows = page.getRowsWithAction("credit");
        Reporter.log("   " + rows.size() + " row(s) with Adjust from Credit Balance", true);
        if (rows.isEmpty()) throw new SkipException("No invoice with a credit balance to adjust (QueryLogs Q12)");
        List<String> r = rows.get(0);
        String tip = adjustFromCredit(r);
        java.util.regex.Matcher m = java.util.regex.Pattern.compile(TIP_AMOUNTS).matcher(tip);
        Assert.assertTrue(m.find());
        double due = amount(m.group(1)), credit = amount(m.group(2));
        Map<String, String> after = rowAfter(r.get(1), r.get(0));
        Assert.assertFalse(after.isEmpty(), "❌ Invoice " + r.get(0) + " not found");
        // ✅ TC_015: only the available credit is used — fully paid when credit ≥ due, else Paid Amount rises by the credit
        if (credit >= due) Assert.assertEquals(after.get("Status"), "Paid", "❌ Fully covered invoice not Paid");
        else Assert.assertEquals(amount(after.get("Paid Amount")), amount(r.get(3)) + credit, 0.01, "❌ Paid Amount after a part adjust");
        Reporter.log("✅ SC_001_TC_012 PASSED — invoice " + r.get(0) + (credit >= due ? " fully" : " part") + " adjusted", true);
    }

    @Test(priority = 13, description = "SC_001_TC_013 — Void a fully-due invoice")
    public void sc001_tc013_voidInvoice() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_013 — Void invoice", true);
        List<List<String>> rows = page.getRowsWithAction("void");
        Assert.assertFalse(rows.isEmpty(), "❌ No invoice with a Void icon");
        rows.sort(Comparator.comparingDouble(r -> amount(r.get(2))));
        List<String> r = rows.get(0);
        String id = r.get(0), child = r.get(1);
        Reporter.log("   Voiding invoice " + id + " (child " + child + ", Rs " + r.get(2) + ", " + r.get(4) + ")", true);
        Assert.assertEquals(page.getActionTooltip(id, ".void_credits_button"), "Void Invoice #" + id, "❌ Void tooltip");

        page.openVoidPopup(id);
        Assert.assertTrue(page.isVoidPopupVisible(), "❌ Void popup not open");
        String popup = page.getVoidPopupText();
        Assert.assertTrue(popup.toUpperCase().contains("VOID INVOICE REASON"), "❌ Void popup: " + popup);
        Assert.assertEquals(page.getVoidHidden("invoice_id"), id, "❌ Popup invoice id");
        Assert.assertEquals(page.getVoidHidden("child_id"), child, "❌ Popup child id");
        page.clickVoidSubmit();
        Assert.assertEquals(page.getVoidReasonError(), "Reason required", "❌ Empty reason");

        page.startCapture(false);
        page.enterVoidReason(VOID_REASON);
        page.clickVoidSubmit();
        Assert.assertEquals(page.getCapturedConfirms(), Collections.singletonList("This will void invoice, Are you sure you want to do it?"), "❌ Confirm text");
        Thread.sleep(1500);
        Assert.assertTrue(page.waitForVoidMessageQuick().isEmpty(), "❌ Cancel on the confirm still voided the invoice");

        page.startCapture(true);
        page.clickVoidSubmit();
        String msg = page.waitForVoidMessage();
        Reporter.log("   Message: " + msg, true);
        Assert.assertTrue(msg.contains("Invoice void successfully"), "❌ Void message: " + msg);

        // ✅ On this screen the Voided filter works — the invoice is now listed as Voided
        Map<String, String> after = rowAfter(child, id);
        Assert.assertEquals(after.get("Status"), "Voided", "❌ Invoice " + id + " not Voided: " + after);
        Reporter.log("✅ SC_001_TC_013 PASSED — invoice " + id + " voided", true);
    }

    @Test(priority = 14, description = "SC_001_TC_014 — Void only on entirely-due invoices")
    public void sc001_tc014_voidOnlyWhenEntirelyDue() {
        Reporter.log("▶ SC_001_TC_014 — Void only when entirely due", true);
        List<List<String>> voidRows = page.getRowsWithAction("void");
        for (List<String> r : voidRows) Assert.assertEquals(amount(r.get(3)), 0.0, 0.001, "❌ Void icon on a partly-paid invoice " + r);
        long partly = page.getColumnValues("Paid Amount").stream().filter(p -> amount(p) > 0).count();
        Reporter.log("   Void rows " + voidRows.size() + ", partly-paid rows " + partly + ", actions " + page.getActionSets(), true);
        if (partly == 0) throw new SkipException("No partly-paid invoice in the default list");
        Reporter.log("✅ SC_001_TC_014 PASSED", true);
    }

    @Test(priority = 15, description = "SC_001_TC_016 — Adjust Excess Payment")
    public void sc001_tc016_adjustExcessPayment() {
        Reporter.log("▶ SC_001_TC_016 — Adjust Excess Payment", true);
        List<List<String>> rows = page.getRowsWithAction("excess");
        Reporter.log("   " + rows.size() + " row(s) with Adjust Excess Payment", true);
        if (rows.isEmpty()) throw new SkipException("No Adjust Excess Payment icon on any row (QueryLogs Q12)");
        Reporter.log("   ⚠ Excess-payment rows exist: " + rows.subList(0, Math.min(3, rows.size())) + " — automate the save once the expected result is confirmed", true);
    }

    @Test(priority = 16, description = "SC_001_TC_017 — Center, City and Ownership filters")
    public void sc001_tc017_centerCityOwnership() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_017 — Center / City / Ownership", true);
        String centre = page.getColumnValues("Center").get(0);
        page.multiselectOnly("sr_center_id", centre);
        page.clickFilter();
        Assert.assertEquals(new TreeSet<>(page.getColumnValues("Center")), Collections.singleton(centre), "❌ Center filter");
        reopen();
        page.multiselectOnly("sr_city_id", "Bengaluru");
        page.clickFilter();
        Set<String> blr = new TreeSet<>(page.getColumnValues("Center"));
        Reporter.log("   Bengaluru → " + page.getRowCount() + " rows, " + blr.size() + " centres", true);
        Assert.assertFalse(blr.isEmpty(), "❌ No Bengaluru invoices");
        reopen();
        Map<String, Set<String>> by = new LinkedHashMap<>();
        for (String o : Arrays.asList("COCO", "Franchise", "Onsite")) {
            page.multiselectOnly("sr_ownership", o);
            page.clickFilter();
            by.put(o, new TreeSet<>(page.getColumnValues("Center")));
            Reporter.log("   " + o + " → " + page.getRowCount() + " rows, " + by.get(o).size() + " centres", true);
            reopen();
        }
        for (String a : by.keySet())
            for (String b : by.keySet())
                if (a.compareTo(b) < 0) {
                    Set<String> both = new TreeSet<>(by.get(a));
                    both.retainAll(by.get(b));
                    Assert.assertTrue(both.isEmpty(), "❌ Centres in both " + a + " and " + b + ": " + both);
                }
        Assert.assertFalse(by.get("COCO").isEmpty(), "❌ No COCO invoices");
        Assert.assertFalse(by.get("Franchise").isEmpty(), "❌ No Franchise invoices");
        Reporter.log("✅ SC_001_TC_017 PASSED", true);
    }

    @Test(priority = 17, description = "SC_001_TC_018 — Invoice Date presets and Custom Date Range")
    public void sc001_tc018_invoiceDate() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_018 — Invoice Date", true);
        List<String> opts = page.getSelectOptions("filter_month");
        Reporter.log("   Options: " + opts, true);
        YearMonth thisMonth = YearMonth.now(), lastMonth = thisMonth.minusMonths(1);
        Assert.assertEquals(opts.get(0), "Select All", "❌ First option");
        Assert.assertTrue(opts.contains("Current Month (" + thisMonth.format(DateTimeFormatter.ofPattern("MMM-yyyy", Locale.ENGLISH)) + ")"), "❌ Current Month option");
        for (String p : Arrays.asList("Current Year", "Current Quarter", "Last Month", "Last Quarter", "Last 3 Months", "Last 6 Months", "Last Year", "Custom Date Range"))
            Assert.assertTrue(opts.stream().anyMatch(o -> o.startsWith(p)), "❌ Option missing: " + p);

        page.selectByValue("filter_month", "Last Month");
        page.clickFilter();
        Assert.assertTrue(page.getHeading().startsWith("Invoice Records Last Month"), "❌ Heading after Last Month: " + page.getHeading());
        assertDatesWithin(page.getColumnValues("Invoice Date"), lastMonth.atDay(1), lastMonth.atEndOfMonth(), "Last Month");

        page.selectByValue("filter_month", "Custom Date Range");
        Assert.assertTrue(page.isMonthRangeVisible(), "❌ Start / End Month not shown");
        YearMonth from = thisMonth.minusMonths(4), to = thisMonth.minusMonths(3);
        page.selectByValue("filter_month_range_1", from.atEndOfMonth().format(ISO));
        page.selectByValue("filter_month_range_2", to.atEndOfMonth().format(ISO));
        page.clickFilter();
        Reporter.log("   Custom " + from + " → " + to + ": " + page.getRowCount() + " rows, heading " + page.getHeading(), true);
        String mon = "MMM yyyy";
        Assert.assertEquals(page.getHeading(), "Invoice Records " + from.format(DateTimeFormatter.ofPattern(mon, Locale.ENGLISH))
                + " - " + to.format(DateTimeFormatter.ofPattern(mon, Locale.ENGLISH)), "❌ Custom heading");
        assertDatesWithin(page.getColumnValues("Invoice Date"), from.atDay(1), to.atEndOfMonth(), "Custom range");
        Reporter.log("✅ SC_001_TC_018 PASSED", true);
    }

    @Test(priority = 18, description = "SC_001_TC_019 — Reset restores the defaults")
    public void sc001_tc019_reset() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_019 — Reset", true);
        page.enterAdmissionId(page.getColumnValues("Child #").get(0));
        page.multiselectOnly("sr_ownership", "COCO");
        page.multiselectOnly("sr_invoice_status", "Paid");
        page.selectByValue("filter_month", "Last Year");
        page.clickFilter();
        page.clickReset();
        Assert.assertEquals(page.getAdmissionId(), "", "❌ Admission ID not cleared");
        Assert.assertEquals(page.getMultiselectButtonText("sr_center_id"), "No Filters", "❌ Center");
        Assert.assertEquals(page.getMultiselectButtonText("sr_ownership"), "No Filters", "❌ Ownership");
        Assert.assertEquals(page.getMultiselectButtonText("sr_city_id"), "No Filters", "❌ City");
        Assert.assertEquals(page.getMultiselectButtonText("sr_invoice_status"), "Due, Overdue", "❌ Status");
        Assert.assertTrue(page.getSelectedText("filter_month").startsWith("Current Year"), "❌ Invoice Date");
        Assert.assertTrue(page.getRowCount() > 1, "❌ Rows not restored");
        Reporter.log("✅ SC_001_TC_019 PASSED", true);
    }

    @Test(priority = 19, description = "SC_001_TC_020 — Revert Credit Adjustment, then adjust back from credit balance")
    public void sc001_tc020_revertCreditAdjustment() throws InterruptedException {
        Reporter.log("▶ SC_001_TC_020 — Revert Credit Adjustment", true);
        List<List<String>> rows = page.getRevertRows();
        Reporter.log("   " + rows.size() + " row(s) with Revert: " + rows, true);
        if (rows.isEmpty()) throw new SkipException("No part-adjusted invoice with a Revert icon");
        List<String> r = rows.get(0);
        String id = r.get(0), child = r.get(1);
        double paidBefore = amount(r.get(3));
        String tip = page.getActionTooltip(id, ".revert_credit_adjustment");
        Reporter.log("   Invoice " + id + " child " + child + " paid " + r.get(3) + " | " + tip, true);
        Assert.assertEquals(tip, "Revert Credit Adjustment for Unpaid Invoice #" + id, "❌ Revert tooltip");
        Assert.assertTrue(paidBefore > 0, "❌ Revert offered on an invoice with nothing adjusted");

        page.startCapture(false);
        page.clickRevert(id);
        Assert.assertEquals(page.getCapturedConfirms(), Collections.singletonList("Are you sure want to revert credit adjustment from invoice?"), "❌ Revert confirm");
        reopen();

        page.startCapture(true);
        String msg = page.clickRevert(id);
        Reporter.log("   Revert message: '" + msg + "'", true);
        Map<String, String> after = rowAfter(child, id);
        Assert.assertEquals(amount(after.get("Paid Amount")), 0.0, 0.01, "❌ Paid Amount after revert");
        List<String> acts = new ArrayList<>(page.getActionSets().keySet());
        Reporter.log("   Actions after revert: " + acts, true);
        Assert.assertTrue(acts.stream().anyMatch(k -> k.contains("void")), "❌ Void not offered again after revert");

        // ✅ Put the data back: adjust the same invoice from the credit balance again
        List<List<String>> credit = page.getRowsWithAction("credit");
        List<String> again = credit.stream().filter(x -> x.get(0).equals(id)).findFirst().orElse(null);
        Assert.assertNotNull(again, "❌ No Adjust from Credit Balance on " + id + " after revert");
        adjustFromCredit(again);
        Map<String, String> restored = rowAfter(child, id);
        Assert.assertEquals(amount(restored.get("Paid Amount")), paidBefore, 0.01, "❌ Paid Amount not restored after adjusting back");
        Reporter.log("✅ SC_001_TC_020 PASSED — invoice " + id + " reverted and adjusted back (" + paidBefore + ")", true);
    }

    @Test(priority = 20, description = "SC_001_TC_021 — Child Name and Invoice # links")
    public void sc001_tc021_rowLinks() throws Exception {
        Reporter.log("▶ SC_001_TC_021 — Row links", true);
        String id = page.getFirstInvoiceWithAdmissionStatus("Active");
        Assert.assertFalse(id.isEmpty(), "❌ No invoice of an Active child");
        Map<String, String> row = page.getRow(id);
        String href = page.getPdfHref(id);
        HttpURLConnection c = (HttpURLConnection) new URL(href).openConnection();
        c.setInstanceFollowRedirects(true);
        int code = c.getResponseCode();
        String type = String.valueOf(c.getContentType());
        Reporter.log("   PDF " + id + " → HTTP " + code + " " + type, true);
        Assert.assertEquals(code, 200, "❌ PDF HTTP status");
        Assert.assertTrue(type.contains("pdf"), "❌ PDF content type: " + type);
        Assert.assertEquals(page.getChildInfoHref(id), "pop_child_info?pop=yes&child_id=" + row.get("Child #"), "❌ Child link");
        page.clickChildName(id);
        String popup = page.getOpenPopupText();
        Reporter.log("   Popup: " + popup.substring(0, Math.min(200, popup.length())), true);
        Assert.assertTrue(popup.contains("#" + row.get("Child #")), "❌ Child Information popup");
        Reporter.log("✅ SC_001_TC_021 PASSED", true);
    }

    @Test(priority = 21, description = "SC_001_TC_022 — Access right (needs a user without the right)")
    public void sc001_tc022_access() {
        String user = System.getProperty("invNoRightUser", "");
        if (user.isEmpty()) throw new SkipException("Right name and a user without it not known yet (QueryLogs Q13)");
    }
}
