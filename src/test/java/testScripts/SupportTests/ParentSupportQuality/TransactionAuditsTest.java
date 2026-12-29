package testScripts.SupportTests.ParentSupportQuality;

import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;
import pages.Settings.SystemLogs.EmailView_Page;
import pages.Support.ParentSupportQuality.TransactionAuditsPage;

import java.io.File;
import java.nio.file.Files;
import java.time.LocalDate;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.function.Function;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

import static pages.Support.ParentSupportQuality.TransactionAuditsPage.*;

// ═══════════════════════════════════════════════════════════════
// PARENT SUPPORT TRANSACTION AUDITS (Support → Parent Support Quality)
// Test cases: TC_Parent_Support_Quality.xlsx, sheet TC_TransactionAudits. Runs as Jaydeep Kar; Auditor check as Rakesh; access as Aijaz Ahmed.
// Saves (approved by the user, 2026-12-28): each full run submits ONE audit for a QA ticket number (99 + ddHHmm + 0) on the inactive agent
// "QA Compare Dormant Agent" and shares its feedback; other audits it starts are discarded. After saving, the app shows that agent (user 16497)
// as "Jancy Rani.S", so the feedback email goes to that user. -DtaAudit=<ticket> checks an audit submitted earlier the same day (SC_004_TC_011 / 012).
// SC_004_TC_005 needs a ticket that Fetch Ticket Details finds: -DtaTicket=<id>. Other overrides: -DtaFrom, -DtaAuditee.
// ═══════════════════════════════════════════════════════════════
public class TransactionAuditsTest extends ParentSupportQualityBaseTest {

    private static final String FROM = System.getProperty("taFrom", "2024-01-01"), MAY1 = "2025-05-01", MAY31 = "2025-05-31";
    private static final String AGENT = System.getProperty("taAuditee", "Ayesha_Khan"), QA_AGENT = "QA Compare Dormant Agent";
    private static final String HOST = "https://test-franchise.footprintseducation.in/";
    private static final String START = "Audit Start Date", DONE = "Audit Completed Date", DUR = "Audit Duration";
    // 9 digits: with a longer number Next saves the audit, but the form never shows the parameters (confirmed live with 11 digits)
    private static final String QA = "99" + LocalDateTime.now().format(DateTimeFormatter.ofPattern("ddHHmm")), QA_TICKET = System.getProperty("taAudit", QA + "0");
    private static final String REMARKS = "QA Auto <script>window.qaXss=1</script> & \"quotes\" हिन्दी";
    private static boolean submitted = System.getProperty("taAudit") != null;
    private TransactionAuditsPage page;

    @Override protected String userFor(String m) { return m.startsWith("sc003_tc007") ? RAKESH : m.startsWith("sc006") ? NO_ACCESS : MAIN; }

    @Override protected void open() throws Exception {
        navigations.goToTransactionAudits();
        page = new TransactionAuditsPage(driver);
        Assert.assertTrue(page.isPageLoaded(), "❌ Support Transaction Audits Listing did not load");
    }

    // ════════════════ Helpers ════════════════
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
        Assert.assertFalse(r.isEmpty(), "❌ No transaction audits from " + FROM);
        return r;
    }
    private static int sec(String s) {
        int t = 0;
        Matcher m = Pattern.compile("(\\d+)\\s*([hms])").matcher(s);
        while (m.find()) t += Integer.parseInt(m.group(1)) * (m.group(2).equals("h") ? 3600 : m.group(2).equals("m") ? 60 : 1);
        return t;
    }
    private static int hms(String s) { String[] p = s.split(":"); return p.length < 3 ? -1 : Integer.parseInt(p[0]) * 3600 + Integer.parseInt(p[1]) * 60 + Integer.parseInt(p[2]); }
    private static int score(Map<String, String> r) { return Integer.parseInt(r.get("Score").replace("%", "")); }
    private static Set<String> values(List<Map<String, String>> rows, String col) { return rows.stream().map(r -> r.get(col)).collect(Collectors.toCollection(TreeSet::new)); }
    private static String footer(String all, String label) { Matcher m = Pattern.compile(Pattern.quote(label) + "\\s*([^ ]*)").matcher(all); return m.find() ? m.group(1) : ""; }
    private static void assertDates(List<Map<String, String>> rows, String from, String to) {
        for (Map<String, String> r : rows) { String d = r.get(DONE).substring(0, 10); Assert.assertTrue(d.compareTo(from) >= 0 && d.compareTo(to) <= 0, "❌ " + DONE + " " + d + " is outside " + from + " to " + to); }
    }

    // ════════════════ SC_001 View ════════════════
    @Test(priority = 1, description = "TA_SC_001_TC_001 — Verify the default view of the Parent Support Transaction Audits screen.")
    public void sc001_tc001_defaultView() {
        log("Menu " + page.getMenuPaths() + " | heading " + page.getHeading() + " | columns " + page.getHeaders());
        SoftAssert a = new SoftAssert();
        a.assertEquals(page.getHeading(), "Support Transaction Audits Listing", "❌ Heading");
        a.assertEquals(page.getHeaders(), Arrays.asList("Auditee", "Auditor", TICKET, "Audit Type", "Ticket Stage", START, DONE, DUR, "Score", "Action"), "❌ Columns");
        a.assertEquals(page.getPageLength(), 10, "❌ Rows per page");
        a.assertEquals(page.getOptions(AUDIT_DURATION).subList(1, 4), Arrays.asList("0-10 minutes", "10-20 minutes", "More than 20 minutes"), "❌ Audit Duration options");
        String t = page.getContentText();
        for (String s : new String[]{"Share Feedback With Auditees", "Initialize Transaction Audit", "Download Report", "Search", "Total Audit Duration", "Total Audits", "Average Quality Score"}) a.assertTrue(t.contains(s), "❌ Missing: " + s);
        a.assertAll();
    }

    @Test(priority = 2, description = "TA_SC_001_TC_002 — Verify the default filter values.")
    public void sc001_tc002_defaultFilters() throws Exception {
        LocalDate to = LocalDate.parse(page.getSelectedValue(AUDIT_TO)), from = LocalDate.parse(page.getSelectedValue(AUDIT_FROM));
        log("Default: " + page.getSelectedText(AUDITOR) + ", " + from + " to " + to);
        Assert.assertEquals(page.getSelectedText(AUDITOR), getUserForScreen(MAIN), "❌ Default Auditor");
        Assert.assertEquals(from, to.minusDays(1), "❌ Audit Date is not yesterday to today");
        for (String f : new String[]{AUDITEE, STAGE, AUDIT_DURATION}) Assert.assertEquals(page.getSelectedValue(f), "", "❌ " + f + " is selected by default");
    }

    // ════════════════ SC_002 Filters ════════════════
    @Test(priority = 3, description = "TA_SC_002_TC_001 — Verify the Audit Date filter functionality.")
    public void sc002_tc001_auditDate() {
        long expected = all().stream().filter(r -> r.get(DONE).startsWith("2025-05")).count();
        List<Map<String, String>> may = load(MAY1, MAY31, null);
        log("May 2025: " + may.size() + " of " + expected + " (Audit Completed Date)");
        assertDates(may, MAY1, MAY31);
        Assert.assertEquals(may.size(), expected, "❌ Count differs from the full list");
    }

    @Test(priority = 4, description = "TA_SC_002_TC_002 — Verify the Auditee filter functionality.")
    public void sc002_tc002_auditee() {
        long expected = all().stream().filter(r -> r.get("Auditee").equals(AGENT)).count();
        List<Map<String, String>> rows = load(FROM, "", () -> page.selectText(AUDITEE, AGENT));
        log(AGENT + ": " + rows.size() + " of " + expected);
        Assert.assertEquals(values(rows, "Auditee"), Collections.singleton(AGENT), "❌ Other agents are listed");
        Assert.assertEquals(rows.size(), expected, "❌ Count differs from the full list");
    }

    @Test(priority = 5, description = "TA_SC_002_TC_003 — Verify the Auditor filter functionality.")
    public void sc002_tc003_auditor() {
        Map<String, Long> n = all().stream().collect(Collectors.groupingBy(r -> r.get("Auditor"), TreeMap::new, Collectors.counting()));
        for (String who : new String[]{"Jaydeep Kar", "Kapil Gupta"}) {
            List<Map<String, String>> rows = load(FROM, "", () -> page.selectText(AUDITOR, who));
            log(who + ": " + rows.size() + " of " + n.get(who));
            Assert.assertEquals(values(rows, "Auditor"), Collections.singleton(who), "❌ Other auditors are listed");
            Assert.assertEquals(rows.size(), n.get(who).intValue(), "❌ Count of " + who);
        }
        log("⚠ Audits with a blank Auditor (QueryLogs Q6): " + n.getOrDefault("", 0L));
    }

    @Test(priority = 6, description = "TA_SC_002_TC_004 — Verify the Ticket Stage filter functionality.")
    public void sc002_tc004_ticketStage() {
        Map<String, Long> grid = all().stream().collect(Collectors.groupingBy(r -> r.get("Ticket Stage"), TreeMap::new, Collectors.counting()));
        List<String> values = page.getOptionValues(STAGE);
        log("Stages in the grid: " + grid + " | in the filter: " + values);
        for (String v : values) if (!v.isEmpty()) Assert.assertEquals(load(FROM, "", () -> page.selectValue(STAGE, v)).size(), grid.getOrDefault(v, 0L).intValue(), "❌ Ticket Stage " + v);
        Set<String> missing = new TreeSet<>(grid.keySet());
        missing.removeAll(values);
        Assert.assertTrue(missing.isEmpty(), "❌ Stages of the grid that cannot be selected: " + missing);
    }

    @Test(priority = 7, description = "TA_SC_002_TC_005 — Verify the Audit Duration filter functionality.")
    public void sc002_tc005_auditDuration() {
        int total = all().size(), sum = 0;
        int[][] range = {{0, 600}, {600, 1200}, {1200, Integer.MAX_VALUE}};
        for (int i = 0; i < 3; i++) {
            int n = i;
            List<Map<String, String>> rows = load(FROM, "", () -> page.selectValue(AUDIT_DURATION, page.getOptionValues(AUDIT_DURATION).get(n + 1)));
            log(page.getSelectedText(AUDIT_DURATION) + ": " + rows.size());
            Assert.assertTrue(rows.stream().allMatch(r -> sec(r.get(DUR)) >= range[n][0] && sec(r.get(DUR)) <= range[n][1]), "❌ Duration outside " + page.getSelectedText(AUDIT_DURATION));
            sum += rows.size();
        }
        Assert.assertEquals(sum, total, "❌ The three ranges together are not all audits");
    }

    @Test(priority = 8, description = "TA_SC_002_TC_006 — Verify the search functionality with multiple filters.")
    public void sc002_tc006_together() {
        List<Map<String, String>> rows = load(MAY1, MAY31, () -> { page.selectText(AUDITEE, AGENT); page.selectValue(AUDIT_DURATION, "less_than_10"); });
        log(rows.size() + " rows for " + AGENT + ", May 2025, 0-10 minutes");
        Assert.assertFalse(rows.isEmpty(), "❌ No rows");
        assertDates(rows, MAY1, MAY31);
        Assert.assertTrue(rows.stream().allMatch(r -> r.get("Auditee").equals(AGENT) && sec(r.get(DUR)) <= 600), "❌ A row does not match the filters");
        Assert.assertEquals(page.getSelectedText(AUDITEE) + page.getSelectedValue(AUDIT_DURATION) + page.getSelectedValue(AUDIT_FROM) + page.getSelectedValue(AUDIT_TO), AGENT + "less_than_10" + MAY1 + MAY31, "❌ Filters not kept");
    }

    @Test(priority = 9, description = "TA_SC_002_TC_007 — Verify the Audit Date range validation.")
    public void sc002_tc007_dateRange() {
        String today = LocalDate.now().toString();
        for (String d : new String[]{AUDIT_FROM, AUDIT_TO}) Assert.assertTrue(page.getDateLimits(d).split(" \\| ")[1].compareTo(today) <= 0, "❌ Future dates can be selected: " + d);
        page.setDate(AUDIT_FROM, MAY1);
        Assert.assertEquals(page.getDateLimits(AUDIT_TO).split(" \\| ")[0], MAY1, "❌ To can be before From");
        page.setDate(AUDIT_TO, MAY31);
        Assert.assertEquals(page.getDateLimits(AUDIT_FROM).split(" \\| ")[1], MAY31, "❌ From can be after To");
        List<Map<String, String>> rows = load("2025-05-30", "2025-05-30", null);
        log("30-May-2025: " + rows.size() + " audits");
        Assert.assertFalse(rows.isEmpty(), "❌ No audits for a single day");
        assertDates(rows, "2025-05-30", "2025-05-30");
    }

    // ════════════════ SC_003 Grid ════════════════
    @Test(priority = 10, description = "TA_SC_003_TC_001 — Verify the audit details in the grid.")
    public void sc003_tc001_gridData() {
        List<Map<String, String>> rows = all();
        SoftAssert a = new SoftAssert();
        for (String c : new String[]{"Auditee", TICKET, "Audit Type", "Ticket Stage", START, DONE, DUR, "Score"}) a.assertEquals(rows.stream().filter(r -> r.get(c).isEmpty()).count(), 0, "❌ Blank " + c + ": ");
        a.assertTrue(rows.stream().allMatch(r -> r.get("Score").matches("(100|\\d{1,2})%")), "❌ A score is not 0% to 100%");
        a.assertTrue(rows.stream().allMatch(r -> r.get(TICKET).matches("\\d+")), "❌ A ticket reference is not a number");
        a.assertTrue(rows.stream().allMatch(r -> r.get(DONE).compareTo(r.get(START)) >= 0), "❌ An audit is completed before its start");
        log(rows.size() + " rows | tickets without Auditee: " + rows.stream().filter(r -> r.get("Auditee").isEmpty()).map(r -> r.get(TICKET)).limit(5).collect(Collectors.toList()));
        a.assertAll();
    }

    @Test(priority = 11, description = "TA_SC_003_TC_002 — Verify the totals below the grid.")
    public void sc003_tc002_footer() {
        List<Map<String, String>> rows = all();
        String f = page.getFooter();
        double avg = rows.stream().mapToInt(TransactionAuditsTest::score).average().orElse(-1);
        log(f + " | average of the rows " + avg);
        Assert.assertEquals(footer(f, "Total Audits:"), String.valueOf(rows.size()), "❌ Total Audits");
        Assert.assertEquals(sec(footer(f, "Total Audit Duration:")), rows.stream().mapToInt(r -> sec(r.get(DUR))).sum(), "❌ Total Audit Duration");
        Assert.assertEquals(Double.parseDouble(footer(f, "Average Quality Score:").replace("%", "")), avg, 0.006, "❌ Average Quality Score");
    }

    @Test(priority = 12, description = "TA_SC_003_TC_003 — Verify the search bar functionality.")
    public void sc003_tc003_search() throws Exception {
        List<Map<String, String>> rows = all();
        page.search(AGENT);
        Assert.assertEquals(values(page.getRows(0), "Auditee"), Collections.singleton(AGENT), "❌ Search " + AGENT);
        Assert.assertEquals(page.getRowCount(), rows.stream().filter(r -> r.get("Auditee").equals(AGENT)).count(), "❌ Number of matches");
        page.search("zzzqqq");
        Assert.assertEquals(page.getEmptyMessage(), "No matching records found", "❌ Search without a match");
    }

    @Test(priority = 13, description = "TA_SC_003_TC_004 — Verify the sorting functionality.")
    public void sc003_tc004_sorting() throws Exception {
        all();
        SoftAssert a = new SoftAssert();
        Map<String, Function<String, Comparable>> key = new LinkedHashMap<>();
        key.put("Auditee", s -> s.toLowerCase()); key.put(TICKET, s -> Long.parseLong(s)); key.put(START, s -> s); key.put(DONE, s -> s);
        key.put("Score", s -> Integer.parseInt(s.replace("%", ""))); // duration: sorted as text, sorting by time is not implemented
        for (Map.Entry<String, Function<String, Comparable>> k : key.entrySet()) for (int i = 0; i < 2; i++) {
            String order = page.sortBy(k.getKey()), wrong = "";
            List<String> shown = page.getRows(0).stream().map(r -> r.get(k.getKey())).collect(Collectors.toList());
            for (int n = 1; n < shown.size() && wrong.isEmpty(); n++) {
                int c = k.getValue().apply(shown.get(n - 1)).compareTo(k.getValue().apply(shown.get(n)));
                if (order.contains("asc") ? c > 0 : c < 0) wrong = shown.get(n - 1) + " before " + shown.get(n);
            }
            log(k.getKey() + " " + order + (wrong.isEmpty() ? " ✓" : " ✗ " + wrong));
            a.assertEquals(wrong, "", "❌ " + k.getKey() + " " + order + " is not sorted: ");
        }
        a.assertAll();
    }

    @Test(priority = 14, description = "TA_SC_003_TC_005 — Verify the pagination functionality.")
    public void sc003_tc005_pagination() throws Exception {
        String total = String.format(Locale.ENGLISH, "%,d", all().size());
        Assert.assertEquals(page.getRowsOnPage(), 10, "❌ Rows on page 1");
        page.nextPage();
        Assert.assertTrue(page.getInfoText().contains("11 to 20 of " + total), "❌ Page 2: " + page.getInfoText());
        page.previousPage();
        Assert.assertTrue(page.getInfoText().contains("1 to 10 of " + total), "❌ Page 1: " + page.getInfoText());
    }

    @Test(priority = 15, description = "TA_SC_003_TC_006 — Verify the download report functionality and format.")
    public void sc003_tc006_download() throws Exception {
        List<Map<String, String>> rows = load(MAY1, MAY31, null);
        File f = page.downloadExport("Support_Transaction_Audit_Listing_");
        Assert.assertNotNull(f, "❌ No file downloaded");
        List<List<String>> csv = csv(f);
        while (csv.get(0).stream().allMatch(String::isEmpty)) csv.remove(0);
        List<String> h = csv.get(0);
        log(f.getName() + ": " + (csv.size() - 1) + " rows, columns " + h);
        Assert.assertEquals(csv.size() - 1, rows.size(), "❌ Rows in the file");
        SoftAssert a = new SoftAssert();
        String[][] same = {{"Agent Name", "Auditee"}, {"Ticket Id", TICKET}, {"Ticket Stage", "Ticket Stage"}, {"Transaction Date and Time", START}, {"Assessment Date", DONE}, {"Quality Score", "Score"}, {"Audit Type", "Audit Type"}, {"Quality Evaluator", "Auditor"}};
        for (String[] c : same) {
            List<String> file = csv.stream().skip(1).map(r -> r.get(h.indexOf(c[0]))).sorted().collect(Collectors.toList()), grid = rows.stream().map(r -> r.get(c[1])).sorted().collect(Collectors.toList());
            a.assertTrue(file.equals(grid), "❌ File column " + c[0] + " differs from " + c[1] + ": " + file.stream().distinct().limit(3).collect(Collectors.toList()) + " / " + grid.stream().distinct().limit(3).collect(Collectors.toList()));
        }
        a.assertEquals(csv.stream().skip(1).mapToInt(r -> hms(r.get(h.indexOf(DUR)))).sum(), rows.stream().mapToInt(r -> sec(r.get(DUR))).sum(), "❌ Sum of Audit Duration");
        log("⚠ Columns that are blank in every row: " + h.stream().filter(c -> csv.stream().skip(1).allMatch(r -> r.get(h.indexOf(c)).isEmpty())).collect(Collectors.toList()));
        a.assertAll();
    }

    @Test(priority = 16, description = "TA_SC_003_TC_008 — Verify the screen when no records are available.")
    public void sc003_tc008_noRecords() throws Exception {
        load("2026-01-01", "2026-01-31", null);
        if (page.getTotalCount() > 0) throw new SkipException("There are audits in January 2026");
        String footer = page.getFooter(), result = page.downloadOrMessage();
        log(page.getEmptyMessage() + " | " + footer + " | Download → " + result);
        Assert.assertEquals(page.getEmptyMessage(), "No data available in table", "❌ Message");
        Assert.assertTrue(footer.contains("Average Quality Score: 0%"), "❌ Average of an empty list: " + footer);
        Assert.assertFalse(result.isEmpty() || result.contains("Failed") || result.contains("rror"), "❌ Download without audits: " + result);
    }

    @Test(priority = 17, description = "TA_SC_003_TC_009 — Verify the audit count and quality score against the Support Quality Dashboard - Transactions.")
    public void sc003_tc009_dashboard() {
        Map<String, List<Integer>> list = load(MAY1, MAY31, null).stream().collect(Collectors.groupingBy(r -> r.get("Auditee"), TreeMap::new, Collectors.mapping(TransactionAuditsTest::score, Collectors.toList())));
        Map<String, double[]> dash = page.getDashboardScores(MAY1);
        dash.remove("Total");
        Assert.assertEquals(dash.keySet(), list.keySet(), "❌ Agents");
        SoftAssert a = new SoftAssert();
        list.forEach((agent, scores) -> {
            double avg = scores.stream().mapToInt(x -> x).average().orElse(0);
            log(String.format(Locale.ENGLISH, "%s: listing %d audits, %.2f%% | dashboard %.0f audits, %.2f%%", agent, scores.size(), avg, dash.get(agent)[1], dash.get(agent)[0]));
            a.assertEquals((int) dash.get(agent)[1], scores.size(), "❌ Audits of " + agent);
            a.assertEquals(dash.get(agent)[0], avg, 0.006, "❌ Quality Score of " + agent + " (dashboard, listing)");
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

    // ════════════════ SC_004 Audit ════════════════
    @Test(priority = 20, description = "TA_SC_004_TC_001 — Verify the Ticket Details popup functionality.")
    public void sc004_tc001_ticketDetails() throws Exception {
        String ticket = load(MAY1, MAY31, null).get(0).get(TICKET), t = page.openRowPopup(ticket, "pop_ticket_details");
        log("Ticket " + ticket + ": " + t);
        page.closePopup();
        Assert.assertTrue(t.contains("Ticket Details") && t.contains("Subject") && t.contains("Priority"), "❌ Popup: " + t);
        if (t.contains("ERROR")) throw new SkipException("Popup opens, but Freshdesk returns Status ERROR on UAT (QueryLogs Q10)");
    }

    @Test(priority = 21, description = "TA_SC_004_TC_002 — Verify the Audit Feedback popup functionality.")
    public void sc004_tc002_feedbackPopup() throws Exception {
        String ticket = "310963";
        all();
        List<String> saved = page.getFeedbackOfRow(ticket);
        String t = page.openRowPopup(ticket, "pop_call_audit_feedback");
        log(t + " | saved " + saved);
        for (String h : new String[]{"Audit Feedback", "Remarks", "Highlights", "Lowlights", "Area of improvement"}) Assert.assertTrue(t.toLowerCase().contains(h.toLowerCase()), "❌ Missing: " + h);
        for (String s : saved) Assert.assertTrue(t.contains(s), "❌ Not shown: " + s);
    }

    @Test(priority = 22, description = "TA_SC_004_TC_003 — Verify the View Audit Form functionality.")
    public void sc004_tc003_viewForm() {
        List<Map<String, String>> may = load("2026-11-01", "", null); // old audits have incomplete data on UAT (they open on live)
        List<String[]> pick = new ArrayList<>();
        for (int i : new int[]{0, may.size() / 2, may.size() - 1}) pick.add(new String[]{may.get(i).get(TICKET), may.get(i).get("Score"), page.getRowLink(may.get(i).get(TICKET), "support_transaction_audit_details")});
        SoftAssert a = new SoftAssert();
        for (String[] p : pick) {
            driver.get(p[2]);
            String t = page.getContentText();
            log("Ticket " + p[0] + ": questions " + page.getQuestionCount() + ", answered " + page.getAnsweredCount() + ", agent [" + page.getFormValue("Agent Name") + "], " + t.substring(0, Math.min(60, t.length())));
            a.assertFalse(t.contains("Invalid Survey Key"), "❌ Ticket " + p[0] + " shows Invalid Survey Key");
            a.assertEquals(page.getAnsweredCount(), 18, "❌ Saved answers of ticket " + p[0]);
        }
        a.assertAll();
    }

    @Test(priority = 23, description = "TA_SC_004_TC_004 — Verify the Ticket ID validation of Initialize Transaction Audit.")
    public void sc004_tc004_ticketValidation() throws Exception {
        String t = page.openInitialize();
        Assert.assertTrue(t.contains("Initialize Support Transaction Audit") && t.contains("Ticket ID"), "❌ Popup: " + t);
        Assert.assertEquals(page.fetchTicket(""), "Ticket Id is required", "❌ Blank Ticket ID");
        page.closePopup();
        open();
        page.openInitialize();
        Assert.assertEquals(page.fetchTicket("999999999"), "No ticket details found.", "❌ Unknown Ticket ID");
        Assert.assertFalse(page.isInitializeButtonShown(), "❌ Initialize Audit is available for an unknown ticket");
    }

    @Test(priority = 24, description = "TA_SC_004_TC_005 — Verify the Initialize Transaction Audit functionality.")
    public void sc004_tc005_initialize() throws Exception {
        String ticket = System.getProperty("taTicket", "310963");
        page.openInitialize();
        String m = page.fetchTicket(ticket);
        if (!page.isInitializeButtonShown()) throw new SkipException("Fetch Ticket Details finds no ticket on UAT (QueryLogs Q10): " + ticket + " → " + m);
    }

    /** Opens the audit form for a QA ticket and clicks Next: a new audit with 18 blank parameters */
    private void startAudit(String ticket) throws Exception {
        page.openInitialize();
        page.openAuditForm(ticket, QA_AGENT, "Closed");
        String m = page.clickNext();
        Assert.assertEquals(page.waitForQuestions(), 18, "❌ Audit parameters after Next (" + m + ")");
    }

    @Test(priority = 25, description = "TA_SC_004_TC_006 — Verify the mandatory field validation of the transaction audit form.")
    public void sc004_tc006_mandatory() throws Exception {
        startAudit(QA + "1");
        try {
            Assert.assertEquals(page.submitAudit(), "Please fill all the options !", "❌ Blank form");
            page.answer(-1, "Yes");
            page.answer(17, "-- Select --");
            Assert.assertEquals(page.submitAudit(), "Please fill all the options !", "❌ One blank parameter");
            page.answer(17, "Yes");
            Assert.assertEquals(page.submitAudit(), "Please fill the remarks !", "❌ Blank remarks");
        } finally { page.discardAudit("QA Auto", true); }
    }

    @Test(priority = 26, description = "TA_SC_004_TC_008 — Verify the quality score calculation of the transaction audit form.")
    public void sc004_tc008_scoreCalculation() throws Exception {
        startAudit(QA + "2");
        try {
            page.answer(-1, "Yes");
            Assert.assertEquals(page.getFormScore(), "50/50 = 100%", "❌ All Yes");
            page.answer(5, "No");
            Assert.assertEquals(page.getFormScore(), "49/50 = 98%", "❌ One non-critical No");
            page.answer(5, "NA");
            Assert.assertEquals(page.getFormScore(), "49/49 = 100%", "❌ One non-critical NA");
            for (int critical : new int[]{0, 1, 2, 3, 4, 15, 16, 17}) {
                page.answer(critical, "No");
                Assert.assertEquals(page.getFormScore(), "0/49 = 0%", "❌ Critical parameter " + critical + " = No");
                page.answer(critical, "Yes");
            }
            Assert.assertEquals(page.getFormScore(), "49/49 = 100%", "❌ Score after the correction");
        } finally { page.discardAudit("QA Auto", true); }
    }

    @Test(priority = 27, description = "TA_SC_004_TC_009 — Verify the Discard Audit functionality.")
    public void sc004_tc009_discard() throws Exception {
        String ticket = QA + "3";
        startAudit(ticket);
        Assert.assertEquals(page.discardAudit("", true), "Please provide discard reason", "❌ Blank reason");
        Assert.assertTrue(page.discardAudit("QA Auto discard", false).endsWith("Are you sure want to Delete this Audit"), "❌ Confirm text");
        Assert.assertEquals(page.getQuestionCount(), 18, "❌ Cancel closed the audit");
        String m = page.discardAudit("QA Auto discard", true);
        log("Discard → " + m);
        Assert.assertTrue(m.startsWith("Call Audit Removed Successfully"), "❌ Message: " + m);
        open();
        load(LocalDate.now().toString(), "", null);
        page.search(ticket);
        Assert.assertEquals(page.getRowCount(), 0, "❌ The discarded audit is listed");
    }

    // Only opens the form; nothing is saved before Next
    @Test(priority = 28, description = "TA_SC_004_TC_010 — Verify that the audit form cannot be opened for an invalid ticket.")
    public void sc004_tc010_invalidTicketUrl() throws Exception {
        page.openInitialize();
        page.openAuditForm(QA + "4", QA_AGENT, "Closed");
        String t = page.getContentText();
        log("Ticket [" + page.getFormValue("Ticket Id") + "] agent " + page.getSelectedText("agent_id"));
        Assert.assertFalse(t.contains("Next"), "❌ The audit form opens for a ticket that does not exist");
    }

    @Test(priority = 30, description = "TA_SC_004_TC_007 — Verify the submission of a completed transaction audit.")
    public void sc004_tc007_submit() throws Exception {
        startAudit(QA_TICKET);
        page.answer(-1, "Yes");
        page.answer(5, "No");
        page.setRemarks(REMARKS);
        Assert.assertEquals(page.submitAudit(), "SUBMITTED", "❌ Submit");
        submitted = true;
        Assert.assertEquals(page.getEditableCount(), 0, "❌ A submitted audit can still be changed");
        Assert.assertEquals(page.getFormScore(), "49/50 = 98%", "❌ Score after submit");
        open();
        load(LocalDate.now().toString(), "", null);
        page.search(QA_TICKET);
        List<Map<String, String>> r = page.getRows(0);
        log("Listed: " + r);
        Assert.assertEquals(r.size(), 1, "❌ The audit is not listed once");
        Assert.assertEquals(r.get(0).get("Auditee") + "|" + r.get(0).get("Auditor") + "|" + r.get(0).get("Ticket Stage") + "|" + r.get(0).get("Score"), QA_AGENT + "|" + getUserForScreen(MAIN) + "|Closed|98%", "❌ Listed values");
    }

    private void needSubmitted() { if (!submitted) throw new SkipException("SC_004_TC_007 did not submit an audit in this run"); }

    @Test(priority = 31, description = "TA_SC_004_TC_011 — Verify the audit remarks with special characters and script text.")
    public void sc004_tc011_specialRemarks() throws Exception {
        needSubmitted();
        load(LocalDate.now().toString(), "", null);
        String link = page.getRowLink(QA_TICKET, "support_transaction_audit_details"), popup = page.openRowPopup(QA_TICKET, "pop_call_audit_feedback");
        SoftAssert a = new SoftAssert();
        a.assertTrue(popup.contains(REMARKS), "❌ Audit Feedback popup shows: " + popup);
        driver.get(link);
        Thread.sleep(1500);
        a.assertTrue(page.getContentText().contains(REMARKS), "❌ Remarks on the audit form are not as entered");
        a.assertFalse(page.isScriptExecuted(), "❌ The script in the remarks was executed on the audit form");
        openSummaryOfQaTicket();
        a.assertTrue(page.getContentText().contains(REMARKS), "❌ Remarks on Audit Feedback Summary are not as entered");
        a.assertFalse(page.isScriptExecuted(), "❌ The script in the remarks was executed on Audit Feedback Summary");
        a.assertAll();
    }

    /** Opens Audit Feedback Summary with this run's audit (Pending, or Shared after SC_005_TC_004); returns its auditee */
    private String openSummaryOfQaTicket() {
        for (String status : new String[]{"Pending", "Shared"}) {
            page.openFeedbackSummary();
            page.searchFeedback(LocalDate.now().toString(), status);
            String who = page.getFeedbackAuditeeOfTicket(QA_TICKET);
            if (!who.isEmpty()) return who;
        }
        return "";
    }

    @Test(priority = 31, description = "TA_SC_004_TC_012 — Verify the agent name of an audit across the pages.")
    public void sc004_tc012_agentName() throws Exception {
        needSubmitted();
        load(LocalDate.now().toString(), "", null);
        page.search(QA_TICKET);
        String listing = page.getRows(0).get(0).get("Auditee");
        driver.get(page.getRowLink(QA_TICKET, "support_transaction_audit_details"));
        String form = page.getSubmittedAgent(), summary = openSummaryOfQaTicket();
        log("Agent of ticket " + QA_TICKET + ": listing " + listing + " | form " + form + " | feedback summary " + summary);
        Assert.assertEquals(form + " | " + summary, listing + " | " + listing, "❌ Agent name (form | feedback summary) differs from the listing");
    }

    // ════════════════ SC_005 Feedback summary ════════════════
    @Test(priority = 32, description = "TA_SC_005_TC_001 — Verify the default view of the Audit Feedback Summary page.")
    public void sc005_tc001_summaryView() {
        page.openFeedbackSummary();
        String t = page.getContentText();
        for (String x : new String[]{"Audit Feedback Summary", "Audit Date", "Auditor", "Feedback Status"}) Assert.assertTrue(t.contains(x), "❌ Missing: " + x);
        Assert.assertEquals(page.getOptions("feedback_status"), Arrays.asList("Pending", "Shared"), "❌ Feedback Status options");
    }

    @Test(priority = 33, description = "TA_SC_005_TC_002 — Verify the Feedback Status filter functionality.")
    public void sc005_tc002_feedbackStatus() {
        page.openFeedbackSummary();
        page.selectText("feedback_status", "Pending");
        page.setDate(AUDIT_FROM, FROM);
        Assert.assertEquals(page.getSelectedText("feedback_status"), "Pending", "❌ Changing the From date changed Feedback Status by itself");
        page.searchFeedback(FROM, "Pending");
        log("Pending: " + page.getFeedbackAuditees());
        Assert.assertEquals(page.getShareableAuditees(), page.getFeedbackAuditees(), "❌ Share button missing for a pending auditee");
        page.searchFeedback(FROM, "Shared");
        log("Shared: " + page.getFeedbackAuditees());
        Assert.assertFalse(page.getFeedbackAuditees().isEmpty(), "❌ No shared feedback");
        Assert.assertTrue(page.getShareableAuditees().isEmpty(), "❌ Share button on shared feedback");
    }

    /** Today's pending feedback; returns the auditee of this run's audit */
    private String pendingAuditee() {
        needSubmitted();
        page.openFeedbackSummary();
        page.searchFeedback(LocalDate.now().toString(), "Pending");
        return page.getFeedbackAuditeeOfTicket(QA_TICKET);
    }

    @Test(priority = 34, description = "TA_SC_005_TC_003 — Verify the Cancel functionality of Share Feedback Email.")
    public void sc005_tc003_shareCancel() throws Exception {
        String who = pendingAuditee();
        Assert.assertFalse(who.isEmpty(), "❌ The new audit is not in the pending feedback");
        Assert.assertEquals(page.clickShareEmail(who, false), "Do you wish to send feedback email to " + who + " ?", "❌ Confirm text");
        Thread.sleep(1500);
        Assert.assertEquals(pendingAuditee(), who, "❌ Not pending any more after Cancel");
    }

    @Test(priority = 35, description = "TA_SC_005_TC_004 — Verify the Share Feedback Email functionality.")
    public void sc005_tc004_shareEmail() throws Exception {
        String who = pendingAuditee();
        page.clickShareEmail(who, true);
        String msg = page.waitForShareMessage();
        log("Shared " + who + " → " + msg);
        Assert.assertEquals(pendingAuditee(), "", "❌ Still pending");
        page.searchFeedback(LocalDate.now().toString(), "Shared");
        Assert.assertEquals(page.getFeedbackAuditeeOfTicket(QA_TICKET), who, "❌ Not in Shared");
        Assert.assertFalse(msg.isEmpty(), "❌ No message after sharing");
        loginAs(RAKESH); // only Rakesh can open Email View
        String mail = new EmailView_Page(driver).openEmailByBodyAndRecipient("", QA_TICKET, LocalDate.now().format(DateTimeFormatter.ofPattern("dd MMM, yyyy", Locale.ENGLISH)));
        log(mail.isEmpty() ? "⚠ Email View lists no email for ticket " + QA_TICKET + " — not asserted" : "Email: " + mail);
    }

    // ════════════════ As Rakesh ════════════════
    @Test(priority = 40, description = "TA_SC_003_TC_007 — Verify the Auditor column for another user.")
    public void sc003_tc007_auditorForOtherUser() {
        List<Map<String, String>> rows = load(MAY1, MAY31, null);
        log("As Rakesh: Auditor values " + values(rows, "Auditor") + ", Auditor list " + page.getOptions(AUDITOR));
        Assert.assertFalse(rows.isEmpty(), "❌ No audits");
        Assert.assertEquals(rows.stream().filter(r -> r.get("Auditor").isEmpty()).count(), 0, "❌ Auditor is blank for Rakesh, but filled for Jaydeep Kar: ");
    }

    // ════════════════ SC_006 As a user without rights ════════════════
    private boolean refused(String path) throws Exception {
        driver.get(HOST + path);
        Thread.sleep(800);
        boolean r = bodyText().contains("Sorry! You are not authorise to access this screen.");
        log(path.split("\\?")[0] + " → " + (r ? "refused" : "OPENS"));
        return r;
    }

    @Test(priority = 50, description = "TA_SC_006_TC_001 — Verify the access right of the Parent Support Transaction Audits screen.")
    public void sc006_tc001_noRight() throws Exception {
        Assert.assertFalse(driver.getPageSource().contains("support_transaction_audit_listing"), "❌ The menu item is shown");
        Assert.assertTrue(refused("support_transaction_audit_listing"), "❌ Listing opens");
        Assert.assertTrue(refused("support_transaction_audit_feedback_summary?type=support_transaction_audit"), "❌ Feedback summary opens");
    }

    @Test(priority = 51, description = "TA_SC_006_TC_002 — Verify the access right of the audit form.")
    public void sc006_tc002_auditFormNoRight() throws Exception {
        Assert.assertFalse(refused("support_transaction_audit_details?t_id=MzEwOTYz&viewFlag=1"), "❌ The audit form is refused; it opens without the right by design");
        Assert.assertTrue(bodyText().contains("Support Transaction Audit Details"), "❌ The audit form is not displayed");
    }
}
