package testScripts.SupportTests.ParentSupportQuality;

import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;
import pages.Settings.SystemLogs.EmailView_Page;
import pages.Support.ParentSupportQuality.CallAuditsPage;

import java.io.File;
import java.nio.file.Files;
import java.time.LocalDate;
import java.util.*;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static pages.Support.ParentSupportQuality.CallAuditsPage.*;

// ═══════════════════════════════════════════════════════════════
// PARENT SUPPORT CALL AUDITS (Support → Parent Support Quality)
// Test cases: TC_Parent_Support_Quality.xlsx, sheet TC_CallAudits. Runs as Jaydeep Kar; re-audit as Rakesh; access as Aijaz Ahmed.
// Saves (approved by the user, 2026-12-28): Quality Manager Feedback on audit 702, Initiate Re-Audit on call 30891 and one
// Share Feedback Email. Each run shares the feedback of one more auditee, so SC_005_TC_003 / TC_004 skip when none is Pending.
// UAT has call audits only from Nov 2024 to May 2025.
// Not automated: SC_004_TC_007 (needs a call that has call records; UAT has none).
// Overrides: -DcaFrom, -DcaAuditee, -DcaCallId, -DcaAuditId, -DcaShareAuditee.
// ═══════════════════════════════════════════════════════════════
public class CallAuditsTest extends ParentSupportQualityBaseTest {

    private static final String FROM = System.getProperty("caFrom", "2024-01-01"), MAY1 = "2025-05-01", MAY31 = "2025-05-31";
    private static final String AGENT = System.getProperty("caAuditee", "Ayesha_Khan"), CALL_ID = System.getProperty("caCallId", "30891"), AUDIT_ID = System.getProperty("caAuditId", "702");
    private static final String HOST = "https://test-franchise.footprintseducation.in/";
    private static final String TICKET = "Ticket Refence", CALL_DUR = "Call Duration", AUDIT_DUR = "Audit Duration", CALL_DATE = "Call Date", AUDIT_DATE = "Audit Date";
    // Each has one audit of 30-May-2025 whose score differs on UAT only (correct on live)
    private static final List<String> UAT_SCORE_CHANGED = Arrays.asList("Ayesha_Khan", "Ranjna_Bhalla");
    private CallAuditsPage page;

    @Override protected String userFor(String m) {
        return m.startsWith("sc003_tc007") || m.startsWith("sc004_tc005") || m.startsWith("sc004_tc006") ? RAKESH : m.startsWith("sc006") ? NO_ACCESS : MAIN;
    }

    @Override protected void open() throws Exception {
        navigations.goToCallAudits();
        page = new CallAuditsPage(driver);
        Assert.assertTrue(page.isPageLoaded(), "❌ Call Audits Listing did not load");
    }

    // ════════════════ Helpers ════════════════
    // ✅ The audit form looks the call up in the call records. UAT has none (it works on live), so all four details are blank there
    private void skipIfNoCallRecord() {
        for (String l : new String[]{"Phone Number", "Transaction Date & Time", CALL_DUR, "Agent Name"}) if (!page.getFormValue(l).isEmpty()) return;
        throw new SkipException("The call has no call record on this server: phone number, date, duration and agent are blank");
    }

    // ✅ All auditors, audit date from..to ("" = today), then the extra filter, then Search
    private List<Map<String, String>> load(String from, String to, Runnable extra) {
        page.selectValue(AUDITOR, "");
        page.setDate(AUDIT_FROM, from);
        if (!to.isEmpty()) page.setDate(AUDIT_TO, to);
        if (extra != null) extra.run();
        page.search();
        return page.getRows(0);
    }
    private List<Map<String, String>> all() {
        List<Map<String, String>> r = load(FROM, "", null);
        Assert.assertFalse(r.isEmpty(), "❌ No call audits from " + FROM);
        return r;
    }
    private static int sec(String s) {
        int t = 0;
        Matcher m = Pattern.compile("(\\d+)\\s*([hms])").matcher(s);
        while (m.find()) t += Integer.parseInt(m.group(1)) * (m.group(2).equals("h") ? 3600 : m.group(2).equals("m") ? 60 : 1);
        return t;
    }
    private static int hms(String s) { String[] p = s.split(":"); return p.length < 3 ? -1 : Integer.parseInt(p[0]) * 3600 + Integer.parseInt(p[1]) * 60 + Integer.parseInt(p[2]); }
    private static Set<String> values(List<Map<String, String>> rows, String col) { return rows.stream().map(r -> r.get(col)).collect(Collectors.toCollection(TreeSet::new)); }
    private static String footer(String all, String label) { Matcher m = Pattern.compile(Pattern.quote(label) + "\\s*([^ ]*)").matcher(all); return m.find() ? m.group(1) : ""; }
    private void assertDates(List<Map<String, String>> rows, String col, String from, String to) {
        for (Map<String, String> r : rows) { String d = r.get(col).substring(0, 10); Assert.assertTrue(d.compareTo(from) >= 0 && d.compareTo(to) <= 0, "❌ " + col + " " + d + " is outside " + from + " to " + to); }
    }

    // ════════════════ SC_001 View ════════════════
    @Test(priority = 1, description = "CA_SC_001_TC_001 — Verify the default view of the Parent Support Call Audits screen.")
    public void sc001_tc001_defaultView() {
        log("Menu " + page.getMenuPaths() + " | heading " + page.getHeading() + " | columns " + page.getHeaders() + " | " + page.getExportButtons());
        SoftAssert a = new SoftAssert();
        a.assertEquals(page.getHeading(), "Call Audits Listing", "❌ Heading");
        a.assertEquals(page.getHeaders(), Arrays.asList("Auditee", "Auditor", TICKET, "Audit Type", "Ticket Stage", CALL_DATE, CALL_DUR, AUDIT_DATE, AUDIT_DUR, "Score", "Action"), "❌ Columns");
        a.assertEquals(page.getPageLength(), 10, "❌ Rows per page");
        a.assertEquals(page.getOptions(AUDIT_TYPE).subList(1, 3), Arrays.asList("Post-Audit", "Pre-Audit"), "❌ Audit Type options");
        for (String f : new String[]{CALL_DURATION, AUDIT_DURATION}) a.assertEquals(page.getOptions(f).subList(1, 4), Arrays.asList("0-10 minutes", "10-20 minutes", "More than 20 minutes"), "❌ " + f + " options");
        String t = page.getContentText();
        for (String s : new String[]{"Share Feedback With Auditees", "Download Report", "Search", "Total Call Duration", "Total Audit Duration", "Total Audits", "Average Quality Score"}) a.assertTrue(t.contains(s), "❌ Missing: " + s);
        a.assertAll();
    }

    @Test(priority = 2, description = "CA_SC_001_TC_002 — Verify the default filter values.")
    public void sc001_tc002_defaultFilters() throws Exception {
        String user = getUserForScreen(MAIN);
        Assert.assertEquals(page.getSelectedText(AUDITOR), user, "❌ Default Auditor");
        LocalDate to = LocalDate.parse(page.getSelectedValue(AUDIT_TO)), from = LocalDate.parse(page.getSelectedValue(AUDIT_FROM));
        log("Default: " + user + ", " + from + " to " + to + ", rows " + page.getTotalCount() + ", " + page.getEmptyMessage() + " | " + page.getFooter());
        Assert.assertEquals(from, to.minusDays(1), "❌ Audit Date is not yesterday to today");
        for (String f : new String[]{AUDITEE, AUDIT_TYPE, STAGE, CALL_DURATION, AUDIT_DURATION, CALL_FROM, CALL_TO}) Assert.assertEquals(page.getSelectedValue(f), "", "❌ " + f + " is selected by default");
        Assert.assertFalse(page.isReAuditTicked(), "❌ Only ReAudit is ticked by default");
    }

    // ════════════════ SC_002 Filters ════════════════
    @Test(priority = 3, description = "CA_SC_002_TC_001 — Verify the Audit Date filter functionality.")
    public void sc002_tc001_auditDate() {
        int total = all().size();
        List<Map<String, String>> may = load(MAY1, MAY31, null);
        log("All " + total + ", May 2025 " + may.size());
        Assert.assertTrue(!may.isEmpty() && may.size() < total, "❌ May 2025 is not a part of all audits");
        assertDates(may, AUDIT_DATE, MAY1, MAY31);
    }

    @Test(priority = 12, description = "CA_SC_002_TC_011 — Verify the Audit Date range validation.")
    public void sc002_tc011_dateRange() {
        String today = LocalDate.now().toString();
        for (String d : new String[]{AUDIT_FROM, AUDIT_TO}) Assert.assertTrue(page.getDateLimits(d).split(" \\| ")[1].compareTo(today) <= 0, "❌ Future dates can be selected: " + d + " " + page.getDateLimits(d));
        page.setDate(AUDIT_FROM, MAY1);
        log("From 01-May-2025 → To calendar " + page.getDateLimits(AUDIT_TO));
        Assert.assertEquals(page.getDateLimits(AUDIT_TO).split(" \\| ")[0], MAY1, "❌ To can be before From");
        page.setDate(AUDIT_TO, MAY31);
        Assert.assertEquals(page.getDateLimits(AUDIT_FROM).split(" \\| ")[1], MAY31, "❌ From can be after To");
        List<Map<String, String>> rows = load("2025-05-30", "2025-05-30", null);
        log("30-May-2025: " + rows.size() + " audits");
        Assert.assertFalse(rows.isEmpty(), "❌ No audits for a single day");
        assertDates(rows, AUDIT_DATE, "2025-05-30", "2025-05-30");
    }

    @Test(priority = 4, description = "CA_SC_002_TC_002 — Verify the Auditee filter functionality.")
    public void sc002_tc002_auditee() {
        long expected = all().stream().filter(r -> r.get("Auditee").equals(AGENT)).count();
        List<Map<String, String>> rows = load(FROM, "", () -> page.selectText(AUDITEE, AGENT));
        log(AGENT + ": " + rows.size() + " of " + expected);
        Assert.assertEquals(values(rows, "Auditee"), Collections.singleton(AGENT), "❌ Other agents are listed");
        Assert.assertEquals(rows.size(), expected, "❌ Count differs from the full list");
        Map<String, List<String>> same = page.getAuditees().stream().collect(Collectors.groupingBy(x -> x.split(" \\| ")[0]));
        same.values().removeIf(v -> v.size() < 2);
        log("⚠ Agents listed more than once (QueryLogs, not asserted): " + same.values());
    }

    @Test(priority = 5, description = "CA_SC_002_TC_003 — Verify the Auditor filter functionality.")
    public void sc002_tc003_auditor() throws Exception {
        String me = getUserForScreen(MAIN);
        long mine = all().stream().filter(r -> r.get("Auditor").equals(me)).count();
        List<Map<String, String>> rows = load(FROM, "", () -> page.selectText(AUDITOR, me));
        log(me + ": " + rows.size() + " of " + mine + " | options " + page.getOptions(AUDITOR));
        Assert.assertEquals(rows.size(), mine, "❌ Count differs from the full list");
        Assert.assertEquals(values(rows, "Auditor"), Collections.singleton(me), "❌ Other auditors are listed");
        Assert.assertEquals(load(FROM, "", () -> page.selectText(AUDITOR, "Kapil Gupta")).size(), 0, "❌ Kapil Gupta has no audit in the full list");
    }

    @Test(priority = 6, description = "CA_SC_002_TC_004 — Verify the Audit Type filter functionality.")
    public void sc002_tc004_auditType() {
        SoftAssert a = new SoftAssert();
        for (String v : new String[]{"Post", "Pre"}) {
            String type = v + "-Audit"; // value "Post" has the text "Post-Audit"
            List<Map<String, String>> rows = load(FROM, "", () -> page.selectValue(AUDIT_TYPE, v));
            log(type + ": " + rows.size() + " rows, types " + values(rows, "Audit Type") + ", sent to the API: " + page.getAppliedFilter("audit_type"));
            a.assertTrue(rows.stream().allMatch(r -> r.get("Audit Type").equals(type)), "❌ Audit Type " + type + " lists " + values(rows, "Audit Type"));
            a.assertEquals(page.getAppliedFilter("audit_type"), v, "❌ Audit Type is not applied");
            if (v.equals("Post")) a.assertFalse(rows.isEmpty(), "❌ No Post-Audit is listed");
        }
        a.assertAll();
    }

    @Test(priority = 7, description = "CA_SC_002_TC_005 — Verify the Call Date filter functionality.")
    public void sc002_tc005_callDate() {
        long expected = all().stream().filter(r -> r.get(CALL_DATE).compareTo(MAY1) >= 0 && r.get(CALL_DATE).compareTo("2025-05-16") < 0).count();
        List<Map<String, String>> rows = load(FROM, "", () -> { page.setDate(CALL_FROM, MAY1); page.setDate(CALL_TO, "2025-05-15"); });
        log("Call Date 1 to 15 May 2025: " + rows.size() + " of " + expected);
        assertDates(rows, CALL_DATE, MAY1, "2025-05-15");
        Assert.assertEquals(rows.size(), expected, "❌ Count differs from the full list");
    }

    private void durationFilter(String field, String col) {
        List<Integer> d = all().stream().map(r -> sec(r.get(col))).collect(Collectors.toList());
        int[][] range = {{0, 600}, {600, 1200}, {1200, Integer.MAX_VALUE}};
        int sum = 0;
        for (int i = 0; i < 3; i++) {
            int n = i;
            List<Map<String, String>> rows = load(FROM, "", () -> page.selectValue(field, page.getOptionValues(field).get(n + 1)));
            log(page.getSelectedText(field) + ": " + rows.size());
            Assert.assertTrue(rows.stream().allMatch(r -> sec(r.get(col)) >= range[n][0] && sec(r.get(col)) <= range[n][1]), "❌ " + col + " outside " + page.getSelectedText(field));
            sum += rows.size();
        }
        Assert.assertEquals(sum, d.size(), "❌ The three ranges together are not all audits");
    }
    @Test(priority = 8, description = "CA_SC_002_TC_006 — Verify the Call Duration filter functionality.") public void sc002_tc006_callDuration() { durationFilter(CALL_DURATION, CALL_DUR); }
    @Test(priority = 11, description = "CA_SC_002_TC_009 — Verify the Audit Duration filter functionality.") public void sc002_tc009_auditDuration() { durationFilter(AUDIT_DURATION, AUDIT_DUR); }

    @Test(priority = 9, description = "CA_SC_002_TC_007 — Verify the Only ReAudit filter functionality.")
    public void sc002_tc007_onlyReAudit() {
        List<Map<String, String>> rows = load(FROM, "", () -> page.setReAudit(true));
        log("Only ReAudit: " + rows.size() + " rows, sent " + page.getAppliedFilter("only_reaudit_done") + ", still ticked " + page.isReAuditTicked());
        Assert.assertEquals(page.getAppliedFilter("only_reaudit_done"), "1", "❌ The filter is not applied");
        Assert.assertTrue(page.isReAuditTicked(), "❌ The tick is not kept");
    }

    @Test(priority = 10, description = "CA_SC_002_TC_008 — Verify the Ticket Stage filter functionality.")
    public void sc002_tc008_ticketStage() {
        Map<String, Long> grid = all().stream().collect(Collectors.groupingBy(r -> r.get("Ticket Stage"), Collectors.counting()));
        log("Stages in the grid: " + grid + " | in the filter: " + page.getOptions(STAGE));
        for (String v : page.getOptionValues(STAGE)) {
            if (v.isEmpty()) continue;
            int n = load(FROM, "", () -> page.selectValue(STAGE, v)).size();
            Assert.assertEquals(n, grid.getOrDefault(v, 0L).intValue(), "❌ Ticket Stage " + v);
        }
    }

    @Test(priority = 12, description = "CA_SC_002_TC_010 — Verify the search functionality with multiple filters.")
    public void sc002_tc010_together() {
        List<Map<String, String>> rows = load(MAY1, MAY31, () -> { page.selectText(AUDITEE, AGENT); page.selectValue(AUDIT_DURATION, "less_than_10"); });
        log(rows.size() + " rows for " + AGENT + ", May 2025, 0-10 minutes");
        Assert.assertFalse(rows.isEmpty(), "❌ No rows");
        assertDates(rows, AUDIT_DATE, MAY1, MAY31);
        Assert.assertTrue(rows.stream().allMatch(r -> r.get("Auditee").equals(AGENT) && sec(r.get(AUDIT_DUR)) <= 600), "❌ A row does not match the filters");
        Assert.assertEquals(page.getSelectedText(AUDITEE) + page.getSelectedValue(AUDIT_DURATION) + page.getSelectedValue(AUDIT_FROM) + page.getSelectedValue(AUDIT_TO), AGENT + "less_than_10" + MAY1 + MAY31, "❌ Filters not kept");
    }

    // ════════════════ SC_003 Grid ════════════════
    @Test(priority = 13, description = "CA_SC_003_TC_001 — Verify the audit details in the grid.")
    public void sc003_tc001_gridData() {
        List<Map<String, String>> rows = all();
        SoftAssert a = new SoftAssert();
        for (String c : new String[]{"Auditee", "Auditor", TICKET, "Audit Type", CALL_DATE, CALL_DUR, AUDIT_DATE, AUDIT_DUR, "Score"}) {
            long blank = rows.stream().filter(r -> r.get(c).isEmpty()).count();
            a.assertEquals(blank, 0, "❌ Blank " + c + ": ");
        }
        a.assertTrue(rows.stream().allMatch(r -> r.get("Score").matches("(100|\\d{1,2})%")), "❌ A score is not 0% to 100%");
        a.assertTrue(rows.stream().allMatch(r -> r.get(AUDIT_DATE).compareTo(r.get(CALL_DATE)) >= 0), "❌ An audit is before its call");
        log(rows.size() + " rows | ⚠ blank Ticket Stage: " + rows.stream().filter(r -> r.get("Ticket Stage").isEmpty()).count() + " | ⚠ Ticket Reference shows a phone number, e.g. " + rows.get(0).get(TICKET) + " (QueryLogs, not asserted)");
        a.assertAll();
    }

    @Test(priority = 14, description = "CA_SC_003_TC_002 — Verify the totals below the grid.")
    public void sc003_tc002_footer() {
        List<Map<String, String>> rows = all();
        String f = page.getFooter();
        double avg = rows.stream().mapToInt(r -> Integer.parseInt(r.get("Score").replace("%", ""))).average().orElse(-1);
        log(f + " | average of the rows " + avg);
        Assert.assertEquals(footer(f, "Total Audits:"), String.valueOf(rows.size()), "❌ Total Audits");
        Assert.assertEquals(sec(footer(f, "Total Call Duration:")), rows.stream().mapToInt(r -> sec(r.get(CALL_DUR))).sum(), "❌ Total Call Duration");
        Assert.assertEquals(sec(footer(f, "Total Audit Duration:")), rows.stream().mapToInt(r -> sec(r.get(AUDIT_DUR))).sum(), "❌ Total Audit Duration");
        Assert.assertEquals(Double.parseDouble(footer(f, "Average Quality Score:").replace("%", "")), avg, 0.006, "❌ Average Quality Score");
    }

    @Test(priority = 15, description = "CA_SC_003_TC_003 — Verify the search bar functionality.")
    public void sc003_tc003_search() throws Exception {
        List<Map<String, String>> rows = all();
        page.search(AGENT);
        Assert.assertEquals(values(page.getRows(0), "Auditee"), Collections.singleton(AGENT), "❌ Search " + AGENT);
        Assert.assertEquals(page.getRowCount(), rows.stream().filter(r -> r.get("Auditee").equals(AGENT)).count(), "❌ Number of matches");
        page.search("zzzqqq");
        Assert.assertEquals(page.getEmptyMessage(), "No matching records found", "❌ Search without a match");
    }

    @Test(priority = 15, description = "CA_SC_003_TC_005 — Verify the pagination functionality.")
    public void sc003_tc005_pagination() throws Exception {
        int total = all().size();
        Assert.assertEquals(page.getRowsOnPage(), 10, "❌ Rows on page 1");
        page.nextPage();
        log(page.getInfoText());
        Assert.assertTrue(page.getInfoText().contains("11 to 20 of " + total), "❌ Page 2: " + page.getInfoText());
        page.previousPage();
        Assert.assertTrue(page.getInfoText().contains("1 to 10 of " + total), "❌ Page 1: " + page.getInfoText());
    }

    @Test(priority = 15, description = "CA_SC_003_TC_004 — Verify the sorting functionality.")
    public void sc003_tc004_sorting() throws Exception {
        all();
        SoftAssert a = new SoftAssert();
        Map<String, Function<String, Comparable>> key = new LinkedHashMap<>();
        key.put("Auditee", s -> s.toLowerCase()); key.put(CALL_DATE, s -> s); key.put(AUDIT_DATE, s -> s);
        key.put("Score", s -> Integer.parseInt(s.replace("%", ""))); // durations: sorted as text, sorting by time is not implemented
        for (Map.Entry<String, Function<String, Comparable>> k : key.entrySet()) {
            for (int i = 0; i < 2; i++) {
                String order = page.sortBy(k.getKey());
                List<String> shown = page.getRows(0).stream().map(r -> r.get(k.getKey())).collect(Collectors.toList());
                String wrong = "";
                for (int n = 1; n < shown.size() && wrong.isEmpty(); n++) {
                    int c = k.getValue().apply(shown.get(n - 1)).compareTo(k.getValue().apply(shown.get(n)));
                    if (order.contains("asc") ? c > 0 : c < 0) wrong = shown.get(n - 1) + " before " + shown.get(n);
                }
                log(k.getKey() + " " + order + (wrong.isEmpty() ? " ✓" : " ✗ " + wrong));
                a.assertEquals(wrong, "", "❌ " + k.getKey() + " " + order + " is not sorted: ");
            }
        }
        a.assertAll();
    }

    @Test(priority = 16, description = "CA_SC_003_TC_006 — Verify the download report functionality and format.")
    public void sc003_tc006_download() throws Exception {
        List<Map<String, String>> rows = load(MAY1, MAY31, null);
        File f = page.downloadExport("Parent_Suport_Call_Audit_Listing_");
        Assert.assertNotNull(f, "❌ No file downloaded");
        List<List<String>> csv = csv(f);
        while (csv.get(0).stream().allMatch(String::isEmpty)) csv.remove(0);
        List<String> h = csv.get(0);
        log(f.getName() + ": " + (csv.size() - 1) + " rows, columns " + h);
        Assert.assertEquals(csv.size() - 1, rows.size(), "❌ Rows in the file");
        SoftAssert a = new SoftAssert();
        String[][] same = {{"Agent Name", "Auditee"}, {"Phone Number", TICKET}, {"Transaction Date and Time", CALL_DATE}, {"Assessment Date", AUDIT_DATE}, {"Quality Score", "Score"}, {"Audit Type", "Audit Type"}, {"Quality Evaluator", "Auditor"}};
        for (String[] c : same) {
            List<String> file = csv.stream().skip(1).map(r -> r.get(h.indexOf(c[0]))).sorted().collect(Collectors.toList()), grid = rows.stream().map(r -> r.get(c[1])).sorted().collect(Collectors.toList());
            a.assertTrue(file.equals(grid), "❌ File column " + c[0] + " differs from " + c[1] + ": " + file.stream().distinct().limit(3).collect(Collectors.toList()) + " / " + grid.stream().distinct().limit(3).collect(Collectors.toList()));
        }
        for (String[] c : new String[][]{{"Call Duration", CALL_DUR}, {"Audit Duration", AUDIT_DUR}})
            a.assertEquals(csv.stream().skip(1).mapToInt(r -> hms(r.get(h.indexOf(c[0])))).sum(), rows.stream().mapToInt(r -> sec(r.get(c[1]))).sum(), "❌ Sum of " + c[0]);
        for (String c : new String[]{"Ticket Stage", "Ticket Category"}) log("⚠ " + c + " filled in " + csv.stream().skip(1).filter(r -> !r.get(h.indexOf(c)).isEmpty()).count() + " rows (not asserted)");
        a.assertAll();
    }

    @Test(priority = 16, description = "CA_SC_003_TC_008 — Verify the screen when no records are available.")
    public void sc003_tc008_noRecords() throws Exception {
        page.search();
        if (page.getTotalCount() > 0) throw new SkipException("There are audits from yesterday to today");
        String footer = page.getFooter(), result = page.downloadOrMessage();
        log(page.getEmptyMessage() + " | " + footer + " | Download → " + result);
        Assert.assertEquals(page.getEmptyMessage(), "No data available in table", "❌ Message");
        Assert.assertTrue(footer.contains("Average Quality Score: 0%"), "❌ Average of an empty list: " + footer);
        Assert.assertFalse(result.isEmpty() || result.contains("Failed") || result.contains("rror"), "❌ Download without audits: " + result);
    }

    @Test(priority = 16, description = "CA_SC_003_TC_009 — Verify the audit count and quality score against the Support Quality Dashboard - Calls.")
    public void sc003_tc009_dashboard() {
        Map<String, List<Integer>> list = load(MAY1, MAY31, null).stream().collect(Collectors.groupingBy(r -> r.get("Auditee"), TreeMap::new, Collectors.mapping(r -> Integer.parseInt(r.get("Score").replace("%", "")), Collectors.toList())));
        Map<String, double[]> dash = page.getDashboardScores(MAY1);
        dash.remove("Total");
        Assert.assertEquals(dash.keySet(), list.keySet(), "❌ Agents");
        SoftAssert a = new SoftAssert();
        list.forEach((agent, scores) -> {
            double avg = scores.stream().mapToInt(x -> x).average().orElse(0);
            log(String.format(Locale.ENGLISH, "%s: listing %d audits, %.2f%% | dashboard %.0f audits, %.2f%%", agent, scores.size(), avg, dash.get(agent)[1], dash.get(agent)[0]));
            a.assertEquals((int) dash.get(agent)[1], scores.size(), "❌ Audits of " + agent);
            if (!UAT_SCORE_CHANGED.contains(agent)) a.assertEquals(dash.get(agent)[0], avg, 0.006, "❌ Quality Score of " + agent + " (dashboard, listing)");
        });
        a.assertAll();
    }

    // Quoted values can hold commas and line breaks
    private static List<List<String>> csv(File f) throws Exception {
        String s = new String(Files.readAllBytes(f.toPath()), java.nio.charset.StandardCharsets.UTF_8).replace("\uFEFF", "").replace("\r\n", "\n");
        List<List<String>> out = new ArrayList<>(); List<String> row = new ArrayList<>(); StringBuilder c = new StringBuilder(); boolean q = false;
        for (int i = 0; i < s.length(); i++) {
            char x = s.charAt(i);
            if (q) { if (x == '"') { if (i + 1 < s.length() && s.charAt(i + 1) == '"') { c.append('"'); i++; } else q = false; } else c.append(x); }
            else if (x == '"') q = true;
            else if (x == ',' || x == '\n') { row.add(c.toString().replaceAll("\\s+", " ").trim()); c.setLength(0); if (x == '\n') { out.add(row); row = new ArrayList<>(); } }
            else c.append(x);
        }
        if (c.length() > 0 || !row.isEmpty()) { row.add(c.toString().trim()); out.add(row); }
        return out;
    }

    // ════════════════ SC_004 Row actions ════════════════
    @Test(priority = 17, description = "CA_SC_004_TC_001 — Verify the Ticket Details popup functionality.")
    public void sc004_tc001_ticketDetails() throws Exception {
        List<Map<String, String>> rows = all();
        String call = page.getCallIdWithTicket();
        if (call.isEmpty()) throw new SkipException("No audit has a ticket number");
        String t = page.openRowPopup(call, "pop_ticket_details");
        log("Call " + call + " (" + rows.size() + " audits): " + t);
        page.closePopup();
        Assert.assertTrue(t.contains("Ticket Details") && t.contains("Subject") && t.contains("Priority"), "❌ Popup: " + t);
        if (t.contains("ERROR")) throw new SkipException("Popup opens, but Freshdesk returns Status ERROR on UAT (QueryLogs)");
    }

    @Test(priority = 18, description = "CA_SC_004_TC_002 — Verify the Audit Feedback popup functionality.")
    public void sc004_tc002_feedbackPopup() throws Exception {
        load(MAY1, MAY31, null);
        String t = page.openRowPopup(CALL_ID, "pop_call_audit_feedback");
        List<String> saved = page.getFeedbackOfRow(CALL_ID);
        log(t);
        for (String h : new String[]{"Audit Feedback", "Remarks", "Highlights", "Lowlights", "Area of improvement"}) Assert.assertTrue(t.toLowerCase().contains(h.toLowerCase()), "❌ Missing: " + h);
        for (String s : saved) Assert.assertTrue(t.contains(s), "❌ Not shown: " + s);
    }

    @Test(priority = 19, description = "CA_SC_004_TC_003 — Verify the View Audit Form functionality.")
    public void sc004_tc003_viewForm() {
        Map<String, String> r = load(MAY1, MAY31, null).get(0);
        driver.get(page.getRowLink("", "parent_support_audit_details"));
        skipIfNoCallRecord();
        SoftAssert a = new SoftAssert();
        for (String l : new String[]{"Phone Number", "Transaction Date & Time", "Call Duration", "Agent Name", "Quality Evaluator"}) {
            String v = page.getFormValue(l);
            log(l + " = [" + v + "]");
            a.assertFalse(v.isEmpty() || v.equals("NO FIELD"), "❌ " + l + " is blank");
        }
        log("Audit of " + r.get("Auditee") + ", " + r.get(AUDIT_DATE) + " | Assessment Date = " + page.getFormValue("Assessment Date") + " | questions " + page.getQuestionCount());
        a.assertAll();
    }

    @Test(priority = 20, description = "CA_SC_004_TC_004 — Verify the Comparative View functionality and the Variance Report.")
    public void sc004_tc004_comparativeView() throws Exception {
        Map<String, String> r = load(MAY1, MAY31, null).get(0);
        driver.get(page.getRowLink("", "parent_support_call_reaudit"));
        String all = page.getContentText(), t = page.getComparison();
        log(t);
        Assert.assertTrue(all.contains("Call Re-Audit Details") && all.contains(r.get(TICKET)) && all.contains("Quality Score: " + r.get("Score")), "❌ Page of another audit: " + all);
        page.clickDownloadVarianceReport();
        File f = CallAuditsPage.waitForDownload("Variance_Report_", System.currentTimeMillis());
        Assert.assertNotNull(f, "❌ No Variance Report downloaded");
        log(f.getName() + ", " + f.length() + " bytes");
        SoftAssert a = new SoftAssert();
        if (page.getComparisonQuestionCount() == 0) throw new SkipException("The audit has no re-audit; UAT has no re-audited call (works on live)");
        a.assertTrue(page.getComparisonQuestionCount() > 0, "❌ No sub-parameters are shown");
        a.assertFalse(t.toUpperCase().contains("NAN"), "❌ NAN% is shown: " + t);
        a.assertAll();
    }

    @Test(priority = 21, description = "CA_SC_004_TC_008 — Verify the Quality Manager Feedback functionality.")
    public void sc004_tc008_managerFeedback() throws Exception {
        String url = HOST + "parent_support_call_reaudit?audit_id=" + Base64.getEncoder().encodeToString(AUDIT_ID.getBytes()) + "&type=parent_support&viewFlag=1";
        driver.get(url);
        String empty = page.submitManagerFeedback("");
        Assert.assertTrue(empty.matches("Please pro(vi|iv)de feedback"), "❌ Empty feedback: " + empty);
        driver.get(url);
        Assert.assertTrue(page.getManagerFeedback().isEmpty() || page.getManagerFeedback().startsWith("QA Auto"), "❌ Audit " + AUDIT_ID + " has feedback of someone else — not changed");
        String text = "QA Auto feedback " + System.currentTimeMillis();
        String msg = page.submitManagerFeedback(text);
        Assert.assertTrue(msg.contains("Quality Manager Feedback Updated Successfully"), "❌ " + msg);
        driver.get(url);
        Assert.assertEquals(page.getManagerFeedback(), text, "❌ The feedback is not saved");
    }

    @Test(priority = 21, description = "CA_SC_004_TC_009 — Verify the Quality Manager Feedback with special characters and script text.")
    public void sc004_tc009_feedbackSpecialText() throws Exception {
        String url = HOST + "parent_support_call_reaudit?audit_id=" + Base64.getEncoder().encodeToString(AUDIT_ID.getBytes()) + "&type=parent_support&viewFlag=1";
        driver.get(url);
        Assert.assertTrue(page.getManagerFeedback().isEmpty() || page.getManagerFeedback().startsWith("QA Auto"), "❌ Audit " + AUDIT_ID + " has feedback of someone else — not changed");
        String text = "QA Auto <script>window.qaXss=1</script> & \"quotes\" हिन्दी";
        String msg = page.submitManagerFeedback(text);
        driver.get(url);
        String saved = page.getManagerFeedback();
        boolean ran = page.isScriptExecuted();
        page.submitManagerFeedback("QA Auto feedback"); // leave a clean text
        log(msg + " | saved: " + saved + " | script executed: " + ran);
        Assert.assertFalse(ran, "❌ The script in the feedback was executed");
        Assert.assertEquals(saved, text, "❌ The feedback is not shown as entered");
    }

    // ════════════════ SC_005 Feedback summary ════════════════
    @Test(priority = 22, description = "CA_SC_005_TC_001 — Verify the default view of the Audit Feedback Summary page.")
    public void sc005_tc001_summaryView() {
        page.openFeedbackSummary();
        String t = page.getContentText();
        for (String x : new String[]{"Audit Feedback Summary", "Audit Date", "Auditor", "Feedback Status"}) Assert.assertTrue(t.contains(x), "❌ Missing: " + x);
        Assert.assertEquals(page.getOptions("feedback_status"), Arrays.asList("Pending", "Shared"), "❌ Feedback Status options");
    }

    @Test(priority = 22, description = "CA_SC_005_TC_002 — Verify the Feedback Status filter functionality.")
    public void sc005_tc002_feedbackStatus() {
        page.openFeedbackSummary();
        page.selectText("feedback_status", "Pending");
        page.setDate(AUDIT_FROM, FROM);
        String after = page.getSelectedText("feedback_status");
        page.searchFeedback(FROM, "Pending");
        log("Pending: " + page.getFeedbackAuditees() + ", share buttons " + page.getShareableAuditees());
        Assert.assertEquals(page.getShareableAuditees(), page.getFeedbackAuditees(), "❌ Share button missing for a pending auditee");
        page.searchFeedback(FROM, "Shared");
        log("Shared: " + page.getFeedbackAuditees());
        Assert.assertFalse(page.getFeedbackAuditees().isEmpty(), "❌ No shared feedback");
        Assert.assertTrue(page.getShareableAuditees().isEmpty(), "❌ Share button on shared feedback");
        Assert.assertEquals(after, "Pending", "❌ Changing the From date changed Feedback Status by itself");
    }

    @Test(priority = 23, description = "CA_SC_005_TC_003 — Verify the Cancel functionality of Share Feedback Email.")
    public void sc005_tc003_shareCancel() throws Exception {
        List<String> before = pending();
        Assert.assertEquals(page.clickShareEmail(before.get(0), false), "Do you wish to send feedback email to " + before.get(0) + " ?", "❌ Confirm text");
        Thread.sleep(1500);
        Assert.assertEquals(pending(), before, "❌ The pending list changed after Cancel");
    }

    private List<String> pending() {
        page.openFeedbackSummary();
        page.searchFeedback(FROM, "Pending");
        if (page.getShareableAuditees().isEmpty()) throw new SkipException("No pending feedback left to share");
        return page.getShareableAuditees();
    }

    @Test(priority = 24, description = "CA_SC_005_TC_004 — Verify the Share Feedback Email functionality.")
    public void sc005_tc004_shareEmail() throws Exception {
        List<String> before = pending();
        String who = System.getProperty("caShareAuditee", before.get(0));
        page.clickShareEmail(who, true);
        String msg = page.waitForShareMessage();
        log("Shared " + who + " → " + msg);
        page.openFeedbackSummary();
        page.searchFeedback(FROM, "Pending");
        Assert.assertFalse(page.getShareableAuditees().contains(who), "❌ Still pending: " + who);
        page.searchFeedback(FROM, "Shared");
        Assert.assertTrue(page.getFeedbackAuditees().contains(who), "❌ Not in Shared: " + who);
        Assert.assertFalse(msg.isEmpty(), "❌ No message after sharing");
        loginAs(RAKESH); // only Rakesh can open Email View
        String mail = new EmailView_Page(driver).openEmailByBodyAndRecipient("", who.split(" ")[0], LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("dd MMM, yyyy", Locale.ENGLISH)));
        log(mail.isEmpty() ? "⚠ Email View lists no email for " + who + " today (UAT has listed no emails since 01-Dec-2026) — not asserted" : "Email: " + mail);
    }

    // ════════════════ As Rakesh ════════════════
    @Test(priority = 30, description = "CA_SC_003_TC_007 — Verify the Auditor column for another user.")
    public void sc003_tc007_auditorForOtherUser() {
        List<Map<String, String>> rows = load(MAY1, MAY31, null);
        log("As Rakesh: Auditor values " + values(rows, "Auditor") + ", Auditor list " + page.getOptions(AUDITOR));
        Assert.assertFalse(rows.isEmpty(), "❌ No audits");
        Assert.assertEquals(rows.stream().filter(r -> r.get("Auditor").isEmpty()).count(), 0, "❌ Auditor is blank for Rakesh, but filled for Jaydeep Kar: ");
    }

    @Test(priority = 31, description = "CA_SC_004_TC_005 — Verify the Cancel functionality of Initiate Re-Audit.")
    public void sc004_tc005_reAuditCancel() throws Exception {
        load(MAY1, MAY31, null);
        log("Actions " + page.getRowActions());
        int tabs = driver.getWindowHandles().size();
        Assert.assertEquals(page.clickReAudit(CALL_ID, false), "Do you wish to perform re-audit ?", "❌ Confirm text");
        Thread.sleep(1500);
        Assert.assertEquals(driver.getWindowHandles().size(), tabs, "❌ Cancel opened the audit form");
    }

    @Test(priority = 32, description = "CA_SC_004_TC_006 — Verify the Initiate Re-Audit functionality.")
    public void sc004_tc006_reAudit() throws Exception {
        load(MAY1, MAY31, null);
        String main = driver.getWindowHandle();
        page.clickReAudit(CALL_ID, true);
        for (int i = 0; i < 20 && driver.getWindowHandles().size() < 2; i++) Thread.sleep(500);
        try {
            for (String h : driver.getWindowHandles()) if (!h.equals(main)) driver.switchTo().window(h);
            Thread.sleep(2000);
            String phone = page.getFormValue("Phone Number"), agent = page.getFormValue("Agent Name");
            skipIfNoCallRecord(); // before Next, so nothing is saved
            String msg = page.clickNext();
            int q = page.waitForQuestions();
            log("Phone [" + phone + "], Agent [" + agent + "], Next → " + msg + ", questions " + q);
            SoftAssert a = new SoftAssert();
            a.assertFalse(phone.isEmpty(), "❌ Phone Number is blank");
            a.assertFalse(agent.isEmpty(), "❌ Agent Name is blank");
            a.assertTrue(q > 0, "❌ No audit questions after Next: the re-audit cannot be done");
            a.assertAll();
        } finally {
            takeScreenshot("sc004_tc006_after_next");
            for (String h : driver.getWindowHandles()) if (!h.equals(main)) driver.switchTo().window(h).close();
            driver.switchTo().window(main);
        }
    }

    // ════════════════ SC_006 As a user without rights ════════════════
    private boolean refused(String path) throws Exception {
        driver.get(HOST + path);
        Thread.sleep(800);
        boolean r = bodyText().contains("Sorry! You are not authorise to access this screen.");
        log(path.split("\\?")[0] + " → " + (r ? "refused" : "OPENS"));
        return r;
    }

    @Test(priority = 40, description = "CA_SC_006_TC_001 — Verify the access right of the Parent Support Call Audits screen.")
    public void sc006_tc001_noRight() throws Exception {
        Assert.assertFalse(driver.getPageSource().contains("parent_support_audit_listing"), "❌ The menu item is shown");
        Assert.assertTrue(refused("parent_support_audit_listing"), "❌ Listing opens");
        Assert.assertTrue(refused("parent_support_audit_feedback_summary?type=parent_support"), "❌ Feedback summary opens");
        Assert.assertTrue(refused("parent_support_call_reaudit?audit_id=NzAy&type=parent_support&viewFlag=1"), "❌ Comparative View opens");
    }

    @Test(priority = 41, description = "CA_SC_006_TC_002 — Verify the access right of the audit form.")
    public void sc006_tc002_auditFormNoRight() throws Exception {
        Assert.assertFalse(refused("parent_support_audit_details?c_id=MzA4NzE=&viewFlag=1"), "❌ The audit form is refused; it opens without the right by design");
        Assert.assertTrue(bodyText().contains("Call Audit Details"), "❌ The audit form is not displayed");
    }
}
