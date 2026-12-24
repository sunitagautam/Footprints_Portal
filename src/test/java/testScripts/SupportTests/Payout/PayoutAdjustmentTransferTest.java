package testScripts.SupportTests.Payout;

import org.testng.Assert;
import org.testng.Reporter;
import org.testng.annotations.Test;
import pages.Support.Payout.PayoutAdjustmentTransferPage;
import pages.Support.Payout.PayoutMonthlyCalculationsPage;

import java.io.File;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.YearMonth;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static pages.Support.Payout.PayoutAdjustmentTransferPage.*;

// ═══════════════════════════════════════════════════════════════
// PAYOUT ADJUSTMENT TRANSFER (Support → Payout, heading "Transfer Payout Report")
// Test cases: TC_Support_Payout.xlsx, sheet TC_PayoutAdjustmentTransfer. Expected results: payout document, Screen 8.
// Runs as Aijaz Ahmed. READ-ONLY. Not automated: PA_SC004_TC_001 (access, done for all Payout screens together).
// Override: -DpaMonth (month with Regular and Corporate transfers, default 2026-11).
// ═══════════════════════════════════════════════════════════════
public class PayoutAdjustmentTransferTest extends PayoutBaseTest {

    private static final String YM = System.getProperty("paMonth", "2026-11");
    private static final DateTimeFormatter D = DateTimeFormatter.ofPattern("dd MMM, yyyy", Locale.ENGLISH);
    private static final String MONTHLY = "Old Unused Monthly Refund", ANNUAL = "Old Unused Annual Refund", DUES = "Unclear Dues", USED = "Used Fee", DIFF = "Prorated Fee Diff",
            TO_NEW = "Payout (Old To New)", TO_OLD = "Payout (New To Old)";
    private static final List<String> SHOWN = Arrays.asList("Child Name", "Old Child", "New Child", "Request Type", MONTHLY, ANNUAL, DUES, USED, DIFF, TO_NEW, TO_OLD);
    PayoutAdjustmentTransferPage page;

    @Override protected String screenKey() { return "Payout Adjustment Transfer"; }
    @Override protected String right() { return "Payout_Transfer"; }

    @Override protected void open() throws Exception {
        navigations.goToPayoutAdjustmentTransfer();
        page = new PayoutAdjustmentTransferPage(driver);
        Assert.assertTrue(page.isPageLoaded(), "❌ Transfer Payout Report did not load");
    }

    private static void log(String s) { Reporter.log(s, true); }
    private static double n(String s) { String t = s.replaceAll("&nbsp;|[^\\d.\\-]", ""); return t.isEmpty() || t.equals("-") ? 0 : Double.parseDouble(t); }
    private static String id(Map<String, String> r) { return r.get("Old ID") + " → " + r.get("New ID"); }

    private List<Map<String, String>> load(String month, String type) {
        if (!page.getSelectedValue(TYPE).equals(type)) page.choose(TYPE, type);
        if (!page.getSelectedValue(MONTH).equals(month)) page.choose(MONTH, month);
        Assert.assertEquals(page.getSelectedValue(MONTH) + page.getSelectedValue(TYPE), month + type, "❌ Filters not kept");
        return page.getRows(0);
    }

    // ════════════════ View and filters ════════════════
    @Test(priority = 1, description = "PA_SC001_TC_001 — Default view")
    public void sc001_tc001_defaultView() {
        List<String> shown = new ArrayList<>(page.getHeaders());
        shown.removeAll(page.getNeverHeaders());
        log("▶ PA_SC001_TC_001 | menu " + page.getMenuPaths() + " | " + page.getHeading() + " | " + page.getSelectedText(MONTH) + " | " + page.getSelectedText(TYPE) + " | rows " + page.getTotalCount() + " | " + page.getExportButtons() + " | download only " + page.getNeverHeaders());
        Assert.assertEquals(page.getHeading(), "Transfer Payout Report", "❌ Heading");
        Assert.assertEquals(page.getSelectedValue(MONTH), YearMonth.now().minusMonths(1).toString(), "❌ Default month = last month");
        Assert.assertEquals(page.getOptions(TYPE), Arrays.asList("Regular", "Corporate"), "❌ Admission types");
        Assert.assertEquals(page.getSelectedValue(TYPE), "Regular", "❌ Default admission type");
        Assert.assertEquals(shown, SHOWN, "❌ Columns");
        Assert.assertEquals(page.getPageLength(), 10, "❌ Rows per page");
    }

    @Test(priority = 2, description = "PA_SC001_TC_002 — Month filter")
    public void sc001_tc002_month() {
        String before = YearMonth.parse(YM).minusMonths(1).toString();
        Set<String> a = load(YM, "Regular").stream().map(PayoutAdjustmentTransferTest::id).collect(Collectors.toSet());
        List<Map<String, String>> rows = load(before, "Regular");
        Set<String> both = rows.stream().map(PayoutAdjustmentTransferTest::id).filter(a::contains).collect(Collectors.toSet());
        // The new child joins on the transfer date, or the next day when the old child leaves on the last day of the month
        List<String> bad = rows.stream().filter(r -> !YearMonth.from(LocalDate.parse(r.get("New Joining Date"), D).minusDays(1)).toString().equals(before)).map(r -> id(r) + " " + r.get("New Joining Date")).collect(Collectors.toList());
        log("▶ PA_SC001_TC_002 | " + YM + " " + a.size() + " rows | " + before + " " + rows.size() + " rows | in both " + both + " | other month " + bad);
        Assert.assertFalse(rows.isEmpty(), "❌ No rows in " + before);
        Assert.assertTrue(both.isEmpty(), "❌ Same transfer in two months: " + both);
        Assert.assertTrue(bad.isEmpty(), "❌ Joining date in another month: " + bad);
    }

    @Test(priority = 3, description = "PA_SC001_TC_003 — Admission Type filter")
    public void sc001_tc003_admissionType() {
        List<Map<String, String>> regular = load(YM, "Regular"), corporate = load(YM, "Corporate");
        Map<String, Map<String, Object>> st = page.getStatements(java.util.stream.Stream.concat(regular.stream(), corporate.stream()).map(r -> r.get("Old ID")).collect(Collectors.toList()));
        List<String> bad = new ArrayList<>();
        regular.forEach(r -> { if (("" + st.get(r.get("Old ID")).get("legend")).contains("Tie-Up")) bad.add("Regular " + id(r)); });
        corporate.forEach(r -> { if (!("" + st.get(r.get("Old ID")).get("legend")).contains("Tie-Up")) bad.add("Corporate " + id(r)); });
        log("▶ PA_SC001_TC_003 | Regular " + regular.size() + " | Corporate " + corporate.size() + " | request types " + corporate.stream().map(r -> r.get("Request Type")).collect(Collectors.toSet()) + " | wrong type " + bad);
        Assert.assertFalse(corporate.isEmpty(), "❌ No corporate rows");
        Assert.assertTrue(bad.isEmpty(), "❌ Wrong admission type: " + bad);
    }

    // ════════════════ Data ════════════════
    @Test(priority = 4, description = "PA_SC002_TC_001 — Old and new child details")
    public void sc002_tc001_details() {
        List<Map<String, String>> rows = new ArrayList<>(load(YM, "Regular"));
        rows.addAll(load(YM, "Corporate"));
        List<String> ids = new ArrayList<>();
        rows.forEach(r -> ids.addAll(Arrays.asList(r.get("Old ID"), r.get("New ID"))));
        Map<String, Map<String, Object>> st = page.getStatements(ids);
        List<String> links = new ArrayList<>(), dates = new ArrayList<>();
        for (Map<String, String> r : rows) {
            String o = "" + st.get(r.get("Old ID")).get("legend"), w = "" + st.get(r.get("New ID")).get("legend");
            if (!o.contains("#" + r.get("Old ID") + " ") || !w.contains("#" + r.get("New ID") + " ") || !w.contains("Transfer Case From #" + r.get("Old ID"))) links.add(id(r) + " " + w);
            for (String side : Arrays.asList("Old", "New")) for (String c : Arrays.asList("ID", "Center", "Joining Date"))
                if (!r.get(side + " Child").replaceAll("\\s+", " ").contains(r.get(side + " " + c).replaceAll("\\s+", " "))) links.add(side + " " + c + " " + id(r));
            String shown = r.get("New Child").replaceAll(".*\\((\\d{2} \\w{3}, \\d{4})\\).*", "$1");
            if (!shown.equals(r.get("New Billing Date"))) dates.add(id(r) + " " + shown + " / " + r.get("New Billing Date") + " (old child " + r.get("Old Billing Date") + ")");
        }
        log("▶ PA_SC002_TC_001 | rows " + rows.size() + " | other differences " + links + " | " + rows.get(0).get("New ID") + " subscription " + st.get(rows.get(0).get("New ID")).get("subscription"));
        log("   new child, billing date on screen / in the download: " + dates.size() + " different " + dates);
        Assert.assertTrue(links.isEmpty(), "❌ Child details: " + links);
        Assert.assertTrue(dates.isEmpty(), "❌ " + dates.size() + " new children with another billing date on screen than in the download: " + dates);
    }

    @Test(priority = 5, description = "PA_SC002_TC_002 — Refund, dues and prorated amounts")
    public void sc002_tc002_amounts() {
        List<Map<String, String>> regular = load(YM, "Regular");
        List<Map<String, String>> corporate = load(YM, "Corporate");
        List<String> ids = new ArrayList<>();
        regular.forEach(r -> ids.addAll(Arrays.asList(r.get("Old ID"), r.get("New ID"))));
        corporate.forEach(r -> ids.addAll(Arrays.asList(r.get("Old ID"), r.get("New ID"))));
        Map<String, Map<String, Object>> st = page.getStatements(ids);
        List<String> diff = new ArrayList<>(), refunds = new ArrayList<>(), dues = new ArrayList<>(), corporateDiff = new ArrayList<>();
        for (Map<String, String> r : regular) {
            double invoices = prorated(st, r);
            if (Math.abs(invoices - n(r.get(DIFF))) > 1) diff.add(id(r) + " " + r.get(DIFF) + " / " + invoices);
            for (String[] c : new String[][]{{MONTHLY, "Refund - Monthly Fee Transferred"}, {ANNUAL, "Refund - Annual Fee Transferred"}}) {
                double moved = ledger(st, r.get("Old ID")).stream().filter(x -> x.contains(c[1])).mapToDouble(x -> last(x)).sum();
                if (Math.abs(moved - n(r.get(c[0]))) > 1) refunds.add(id(r) + " " + c[0] + " " + r.get(c[0]) + " / moved " + moved);
            }
        }
        for (Map<String, String> r : corporate) {
            corporateDiff.add(id(r) + " " + r.get(DIFF) + " / " + prorated(st, r));
            // Invoices of the old child of an earlier month that are still open (no payment in the month of transfer is possible for them)
            Matcher m = Pattern.compile("Corporate Dues ([\\d,.]+)").matcher("" + st.get(r.get("Old ID")).get("dues"));
            if (m.find() && n(m.group(1)) > 0 && n(r.get(DUES)) == 0) dues.add(r.get("Old ID") + " " + m.group(1));
        }
        log("▶ PA_SC002_TC_002 | Regular " + regular.size() + " | Prorated Fee Diff different from the new invoices " + diff);
        // Open questions: recorded, not failed (QueryLogs)
        log("   unused refund different from the refund in the Account Statement " + refunds);
        log("   Corporate, Prorated Fee Diff / new prorated invoices " + corporateDiff);
        log("   old children with dues but Unclear Dues 0.00: " + dues.size() + " " + dues);
        Assert.assertTrue(diff.isEmpty(), "❌ Prorated Fee Diff is not the sum of the new prorated invoices: " + diff);
        Assert.assertTrue(dues.isEmpty(), "❌ " + dues.size() + " old children have open dues, but Unclear Dues is 0.00: " + dues);
    }

    @SuppressWarnings("unchecked")
    private static List<String> ledger(Map<String, Map<String, Object>> st, String child) { return (List<String>) st.get(child).get("ledger"); }

    /** Last amount of a ledger row = debit (invoice, refund) */
    private static double last(String row) {
        Matcher m = Pattern.compile("([\\d,]+\\.\\d{2})\\s*$").matcher(row.replaceAll("[|\\s]+$", ""));
        return m.find() ? n(m.group(1)) : 0;
    }

    /** Sum of the new child's invoices that were created by the transfer */
    private static double prorated(Map<String, Map<String, Object>> st, Map<String, String> r) {
        return ledger(st, r.get("New ID")).stream().filter(x -> x.contains("Invoice charged") && x.matches("(?i).*Prorated.*") && !x.contains("Voided")).mapToDouble(x -> last(x)).sum();
    }

    // Payout document: only Upgrade Plan rows get a value; for Center Shift saving is switched off (QueryLogs Q35)
    @Test(priority = 6, description = "PA_SC002_TC_003 — Payout amounts")
    public void sc002_tc003_payout() {
        List<String> values = new ArrayList<>(), upgrade = new ArrayList<>();
        int rows = 0;
        for (String type : Arrays.asList("Regular", "Corporate")) for (Map<String, String> r : load(YM, type)) {
            rows++;
            double a = n(r.get(TO_NEW)), b = n(r.get(TO_OLD));
            if (a != 0 || b != 0) values.add(id(r) + " " + a + " / " + b);
            else if (r.get("Request Type").contains("Upgrade")) upgrade.add(id(r));
        }
        log("▶ PA_SC002_TC_003 | rows " + rows + " | with a payout amount " + values + " | Upgrade rows without an amount " + upgrade);
        Assert.assertTrue(upgrade.isEmpty(), "❌ Upgrade Plan rows without a payout amount: " + upgrade);
    }

    // ════════════════ Links, download, table ════════════════
    @Test(priority = 7, description = "PA_SC003_TC_001 — Links of the old and new child")
    public void sc003_tc001_links() throws InterruptedException {
        Map<String, String> r = load(YM, "Regular").get(0);
        List<String> urls = new ArrayList<>();
        for (String side : Arrays.asList("Old ID", "New ID")) {
            String child = r.get(side), link = page.getStatementLink(child);
            Assert.assertTrue(link.endsWith(" _blank"), "❌ The Account Statement of " + child + " does not open in a new tab: " + link);
            urls.add(link.split(" ")[0]);
            String popup = page.openPopup("#datatable_payout_calculation a[href*='pop_child_info'][href*='child_id=" + child + "']") + page.getPopupText();
            log("▶ PA_SC003_TC_001 | " + side + " " + child + " | " + link + " | popup " + popup.substring(0, Math.min(90, popup.length())).replaceAll("\\s+", " "));
            Assert.assertTrue(popup.contains(child), "❌ The popup is not for child " + child);
            page.closePopup();
        }
        Assert.assertTrue(page.openAndGetLegend(urls.get(0)).contains("#" + r.get("Old ID")), "❌ Account Statement of the old child");
        Assert.assertTrue(page.openAndGetLegend(urls.get(1)).contains("#" + r.get("New ID")), "❌ Account Statement of the new child");
    }

    @Test(priority = 8, description = "PA_SC003_TC_002 — Download Report")
    public void sc003_tc002_download() throws Exception {
        List<Map<String, String>> rows = load(YM, "Regular");
        String month = YearMonth.parse(YM).format(DateTimeFormatter.ofPattern("MMM_yyyy", Locale.ENGLISH));
        File f = page.downloadExport("payout_transfer_report_");
        Assert.assertNotNull(f, "❌ No file downloaded");
        List<List<String>> csv = PayoutMonthlyCalculationsPage.parseCsv(Files.readString(f.toPath()).replace("\uFEFF", "")).stream().filter(x -> x.size() > 1).collect(Collectors.toList());
        List<String> head = csv.get(0), missing = new ArrayList<>(Arrays.asList(MONTHLY, ANNUAL, DUES, USED, DIFF, TO_NEW, TO_OLD));
        missing.removeAll(head);
        log("▶ PA_SC003_TC_002 | " + f.getName() + " | rows " + (csv.size() - 1) + " | " + head + " | missing " + missing);
        Assert.assertTrue(f.getName().startsWith("payout_transfer_report_" + month.substring(0, 3)) && f.getName().contains(month.substring(4)), "❌ File name " + f.getName());
        Assert.assertEquals(csv.size() - 1, rows.size(), "❌ Rows in the file");
        Assert.assertTrue(missing.isEmpty(), "❌ Amount columns missing in the file (QueryLogs Q37): " + missing);
    }

    @Test(priority = 9, description = "PA_SC003_TC_003 — Search, sorting and pagination")
    public void sc003_tc003_searchSortPage() throws InterruptedException {
        List<Map<String, String>> rows = load(YM, "Regular");
        for (String key : Arrays.asList(rows.get(0).get("Child Name"), rows.get(0).get("New ID"))) {
            page.search(key);
            log("▶ PA_SC003_TC_003 | search " + key + " | rows " + page.getRowCount());
            Assert.assertEquals(page.getRowCount(), 1, "❌ Search " + key);
        }
        page.search("zzzqqq");
        Assert.assertEquals(page.getEmptyMessage(), "No matching records found", "❌ No-match message");
        page.search("");
        List<String> problems = new ArrayList<>();
        for (String col : Arrays.asList("Child Name", MONTHLY, ANNUAL, USED, DIFF)) for (int i = 0; i < 2; i++) {
            boolean asc = page.sortBy(col).contains("asc");
            List<String> v = page.getRows(0).stream().map(r -> r.get(col)).collect(Collectors.toList());
            for (int k = 1; k < v.size(); k++) {
                int c = col.equals("Child Name") ? v.get(k - 1).compareToIgnoreCase(v.get(k)) : Double.compare(n(v.get(k - 1)), n(v.get(k)));
                if ((asc ? c : -c) > 0) { problems.add(col + (asc ? " asc " : " desc ") + v.get(k - 1) + " / " + v.get(k)); break; }
            }
        }
        log("   order problems " + problems);
        page.nextPage();
        Assert.assertEquals(page.getCurrentPage(), 2, "❌ Next page");
        page.previousPage();
        Assert.assertEquals(page.getCurrentPage(), 1, "❌ Previous page");
        Assert.assertTrue(problems.isEmpty(), "❌ Order: " + problems);
    }
}
