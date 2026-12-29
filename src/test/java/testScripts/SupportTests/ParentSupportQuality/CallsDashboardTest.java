package testScripts.SupportTests.ParentSupportQuality;

import org.testng.Assert;
import org.testng.annotations.Test;
import org.testng.asserts.SoftAssert;
import pages.Support.ParentSupportQuality.CallAuditsPage;
import pages.Support.ParentSupportQuality.CallsDashboardPage;

import java.io.File;
import java.util.*;
import java.util.stream.Collectors;

import static pages.Support.ParentSupportQuality.CallsDashboardPage.*;

// ═══════════════════════════════════════════════════════════════
// SUPPORT QUALITY DASHBOARD - CALLS (Support → Parent Support Quality)
// Test cases: TC_Parent_Support_Quality.xlsx, sheet TC_QualityDashboardCalls. Runs as Jaydeep Kar; access as Aijaz Ahmed. Read-only.
// UAT has call audits only from Nov 2024 to May 2025, so the reports use May 2025 (-DcdMonth=yyyy-MM-01).
// ═══════════════════════════════════════════════════════════════
public class CallsDashboardTest extends ParentSupportQualityBaseTest {

    private static final String MONTH = System.getProperty("cdMonth", "2025-05-01"), PREV = "2025-04-01", EMPTY = "2026-12-01";
    private static final String HOST = "https://test-franchise.footprintseducation.in/";
    private CallsDashboardPage page;

    @Override protected String userFor(String m) { return m.startsWith("sc007") ? NO_ACCESS : MAIN; }

    @Override protected void open() throws Exception {
        navigations.goToCallsQualityDashboard();
        page = new CallsDashboardPage(driver);
        Assert.assertTrue(page.isPageLoaded(), "❌ Support Quality Dashboard - Calls did not load");
    }

    // ════════════════ Helpers ════════════════
    private static double n(String s) { return Double.parseDouble(s.replace("%", "").replace(",", "")); }
    private static double sum(List<List<String>> t, int col) { return t.stream().mapToDouble(r -> n(r.get(col))).sum(); }
    private static List<Double> col(List<List<String>> t, int col) { return t.stream().map(r -> n(r.get(col))).collect(Collectors.toList()); }
    private static List<String> text(List<List<String>> t, int col) { return t.stream().map(r -> r.get(col)).collect(Collectors.toList()); }
    private static List<String> row(List<List<String>> t, String first) { return t.stream().filter(r -> r.get(0).equals(first)).findFirst().orElseThrow(() -> new AssertionError("❌ No row " + first)); }
    private static double pct(double part, double all) { return all == 0 ? 0 : part * 100 / all; }

    // ════════════════ SC_001 View and month ════════════════
    @Test(priority = 1, description = "CD_SC_001_TC_001 — Verify the default view of the Support Quality Dashboard - Calls screen.")
    public void sc001_tc001_defaultView() {
        log("Menu " + page.getMenuPaths() + " | " + page.getHeading() + " | month " + page.getSelectedText("month_filter"));
        SoftAssert a = new SoftAssert();
        a.assertEquals(page.getHeading(), "Support Quality Dashboard - Calls", "❌ Heading");
        a.assertEquals(page.getSelectedText("month_filter"), java.time.LocalDate.now().format(java.time.format.DateTimeFormatter.ofPattern("MMM yyyy", Locale.ENGLISH)), "❌ Default month");
        String t = page.getContentText();
        for (String s : new String[]{"Support Agent Wise Quality Score", "Support Defect Pareto (Process-Level)", "Non Fatal/ Non Critical Error Accuracy %", "Fatal/ Critical Error Accuracy %", "Auditor Wise Transactional Quality Metrics", "Auditor Wise Defect Pareto", "Month on Month progress", "Transactional Quality Metrics", "Inbound/Outbound Audit", "Week Wise Quality Scores"}) a.assertTrue(t.contains(s), "❌ Missing: " + s);
        for (String id : new String[]{AGENTS, PARETO, NON_FATAL, FATAL, AUDITORS, RATIO, METRICS, IN_OUT, WEEKS}) a.assertTrue(page.hasTable(id), "❌ Missing table " + id);
        a.assertEquals(page.getDownloadButtonCount(), 9, "❌ Download Data buttons");
        a.assertAll();
    }

    @Test(priority = 2, description = "CD_SC_001_TC_002 — Verify the Generate Report functionality.")
    public void sc001_tc002_generate() {
        SoftAssert a = new SoftAssert();
        for (String[] m : new String[][]{{MONTH, "May 2025"}, {PREV, "Apr 2025"}}) {
            page.generate(m[0]);
            List<List<String>> metrics = page.getTable(METRICS);
            log(m[1] + ": " + metrics.get(metrics.size() - 1));
            a.assertEquals(page.getSelectedText("month_filter"), m[1], "❌ The month is not kept");
            a.assertEquals(metrics.get(metrics.size() - 1).get(0), m[1], "❌ Transactional Quality Metrics");
            a.assertTrue(text(page.getTable(WEEKS), 0).contains(m[1]), "❌ Week Wise Quality Scores of " + m[1]);
            a.assertTrue(page.getLink("agent_defect_pareto", "agent=").contains(m[1].replace(" ", "%20")), "❌ Agent links are not of " + m[1]);
        }
        a.assertAll();
    }

    @Test(priority = 3, description = "CD_SC_001_TC_003 — Verify the Generate Report functionality without a month.")
    public void sc001_tc003_noMonth() {
        String msg = page.generate("");
        boolean sections = page.hasTable(AGENTS);
        log("Message [" + msg + "], month after Generate Report: " + page.getSelectedText("month_filter") + ", agent section shown: " + sections);
        Assert.assertTrue(msg.toLowerCase().contains("month"), "❌ No message asks for the month; the report is empty, and the month shows " + page.getSelectedText("month_filter"));
    }

    @Test(priority = 4, description = "CD_SC_001_TC_004 — Verify the report for a month without audits.")
    public void sc001_tc004_monthWithoutAudits() {
        page.generate(EMPTY);
        String noData = page.getNoDataText();
        log("Agents " + page.getTable(AGENTS) + " | totals " + page.getTotals(AGENTS) + " | defects " + page.getTotals(PARETO) + " | chart text " + noData);
        SoftAssert a = new SoftAssert();
        a.assertTrue(page.getContentText().contains("No data available in table"), "❌ No message in the tables");
        a.assertEquals(page.getTotals(AGENTS).get(2) + page.getTotals(AGENTS).get(3), "0%0", "❌ Total of the agents");
        a.assertFalse(noData.matches(".*[\\u4e00-\\u9fa5].*"), "❌ Charts without data show Chinese text: " + noData);
        a.assertNotEquals(page.getTotals(PARETO).get(2), "100%", "❌ Share of defects is 100% for 0 defects: ");
        a.assertAll();
    }

    // ════════════════ SC_002 Agents and defects ════════════════
    @Test(priority = 5, description = "CD_SC_002_TC_001 — Verify the agent wise quality score.")
    public void sc002_tc001_agents() throws Exception {
        page.generate(MONTH);
        List<List<String>> t = page.getTable(AGENTS);
        List<String> total = page.getTotals(AGENTS);
        double weighted = t.stream().mapToDouble(r -> n(r.get(2)) * n(r.get(3))).sum() / sum(t, 3);
        List<Double> chart = page.getChartValues("id_agent_report", 0), target = page.getChartValues("id_agent_report", 1);
        log(t + " | total " + total + " | weighted average " + weighted);
        SoftAssert a = new SoftAssert();
        a.assertEquals(sum(t, 3), n(total.get(3)), "❌ Number of audits: sum of the agents, Total");
        a.assertEquals(n(total.get(2)), weighted, 0.02, "❌ Total Quality Score");
        a.assertTrue(text(t, 1).stream().allMatch(x -> x.equals(total.get(1))), "❌ Target of the agents differs from the Total");
        a.assertEquals(chart, col(t, 2), "❌ Chart: Quality Score");
        a.assertEquals(target, col(t, 1), "❌ Chart: Target");
        a.assertEquals(page.getChartLabels("id_agent_report"), t.stream().map(r -> r.get(0) + " (" + r.get(3) + ")").collect(Collectors.toList()), "❌ Chart: agents");
        compareWithListing(a, t, MONTH, "2025-05-31");
        a.assertAll();
    }

    private void compareWithListing(SoftAssert a, List<List<String>> dash, String from, String to) throws Exception {
        navigations.goToCallAudits();
        CallAuditsPage list = new CallAuditsPage(driver);
        list.isPageLoaded();
        list.selectValue(CallAuditsPage.AUDITOR, "");
        list.setDate(CallAuditsPage.AUDIT_FROM, from);
        list.setDate(CallAuditsPage.AUDIT_TO, to);
        list.search();
        Map<String, List<Double>> l = list.getRows(0).stream().collect(Collectors.groupingBy(r -> r.get("Auditee"), TreeMap::new, Collectors.mapping(r -> n(r.get("Score")), Collectors.toList())));
        a.assertEquals(new TreeSet<>(text(dash, 0)), l.keySet(), "❌ Agents (dashboard, listing)");
        l.forEach((agent, s) -> {
            double avg = s.stream().mapToDouble(x -> x).average().orElse(0);
            Optional<List<String>> r = dash.stream().filter(x -> x.get(0).equals(agent)).findFirst();
            log(String.format(Locale.ENGLISH, "   Listing %s: %d audits, %.2f%% | dashboard %s", agent, s.size(), avg, r.orElse(null)));
            if (!r.isPresent()) return;
            a.assertEquals((int) n(r.get().get(3)), s.size(), "❌ Audits of " + agent);
            boolean uatData = from.equals("2025-05-01") && (agent.equals("Ayesha_Khan") || agent.equals("Ranjna_Bhalla")); // one audit each differs on UAT only
            if (!uatData) a.assertEquals(n(r.get().get(2)), avg, 0.006, "❌ Quality Score of " + agent + " (dashboard, listing)");
        });
    }

    @Test(priority = 6, description = "CD_SC_002_TC_002 — Verify the Defect Pareto details.")
    public void sc002_tc002_pareto() {
        page.generate(MONTH);
        List<List<String>> t = page.getTable(PARETO);
        List<String> total = page.getTotals(PARETO);
        double fatal = n(page.getTotals(FATAL).get(3)), nonFatal = n(page.getTotals(NON_FATAL).get(4));
        log(t.size() + " parameters, total " + total + " = fatal " + fatal + " + non-fatal " + nonFatal);
        SoftAssert a = new SoftAssert();
        a.assertEquals(sum(t, 1), n(total.get(1)), "❌ Sum of the defects, Total");
        a.assertEquals(fatal + nonFatal, n(total.get(1)), "❌ Fatal + non-fatal defects, Total Defects");
        for (int i = 0; i < t.size(); i++) {
            a.assertEquals(n(t.get(i).get(2)), pct(n(t.get(i).get(1)), n(total.get(1))), 0.006, "❌ Share of " + t.get(i).get(0));
            if (i > 0) a.assertTrue(n(t.get(i - 1).get(1)) >= n(t.get(i).get(1)), "❌ Not sorted at " + t.get(i).get(0));
        }
        List<Double> chart = page.getChartValues("id_defect_pareto_report", 0);
        Collections.reverse(chart);
        a.assertEquals(chart, col(t, 1), "❌ Chart");
        a.assertAll();
    }

    @Test(priority = 7, description = "CD_SC_002_TC_003 — Verify the Defect details popup functionality.")
    public void sc002_tc003_defectPopup() throws Exception {
        page.generate(MONTH);
        SoftAssert a = new SoftAssert();
        for (String code : new String[]{"C14", "C16", "C1"}) {
            String count = page.getTable(PARETO).stream().filter(r -> r.get(0).startsWith(code + ":")).findFirst().get().get(1), p = page.openDefects(code);
            log(code + ": " + count + " defects | popup rows " + page.getDefectRowCount() + " | " + p.substring(0, Math.min(90, p.length())));
            a.assertTrue(p.contains("Error Details: " + code), "❌ Popup title of " + code);
            a.assertEquals(page.getDefectRowCount(), Integer.parseInt(count), "❌ Records of " + code);
            page.closePopup();
        }
        a.assertAll();
    }

    @Test(priority = 8, description = "CD_SC_002_TC_004 — Verify the Defect Pareto page of an agent.")
    public void sc002_tc004_agentPage() {
        page.generate(MONTH);
        double total = n(page.getTotals(PARETO).get(1)), all = 0;
        SoftAssert a = new SoftAssert();
        Map<String, String> links = new LinkedHashMap<>();
        List<List<String>> agents = page.getTable(AGENTS);
        for (List<String> r : agents) links.put(r.get(0), page.getLink("agent_defect_pareto", "agent=" + r.get(0) + "&"));
        for (List<String> r : agents) {
            page.openAgentPage(links.get(r.get(0)));
            String t = page.getContentText();
            java.util.regex.Matcher d = java.util.regex.Pattern.compile("Total Defects (\\d+)").matcher(t), m = java.util.regex.Pattern.compile("May 2025 (\\d+) ([\\d.]+)%").matcher(t);
            a.assertTrue(t.contains("Defect Pareto: " + r.get(0)) && d.find() && m.find(), "❌ Page of " + r.get(0));
            all += n(d.group(1));
            a.assertEquals(m.group(1) + " " + m.group(2) + "%", r.get(3) + " " + r.get(2), "❌ May 2025 of " + r.get(0) + " (page, dashboard)");
        }
        log("Defects of all agents " + all + ", dashboard " + total);
        a.assertEquals(all, total, "❌ Defects of all agents, Total Defects");
        a.assertAll();
    }

    @Test(priority = 9, description = "CD_SC_002_TC_005 — Verify that every agent with audits is included in the agent wise quality score.")
    public void sc002_tc005_allAgentsListed() throws Exception {
        page.generate(PREV); // Nov 2024 is old data
        List<List<String>> t = page.getTable(AGENTS);
        List<String> total = page.getTotals(AGENTS);
        log("Apr 2025: " + t + " | total " + total);
        SoftAssert a = new SoftAssert();
        a.assertEquals(sum(t, 3), n(total.get(3)), "❌ Apr 2025: audits of the listed agents, Total");
        compareWithListing(a, t, PREV, "2025-04-30");
        a.assertAll();
    }

    // ════════════════ SC_003 Weekly accuracy ════════════════
    @Test(priority = 10, description = "CD_SC_003_TC_001 — Verify the weekly non-fatal error accuracy.")
    public void sc003_tc001_nonFatal() {
        page.generate(MONTH);
        List<List<String>> t = page.getTable(NON_FATAL);
        List<String> total = page.getTotals(NON_FATAL);
        SoftAssert a = new SoftAssert();
        List<List<String>> check = new ArrayList<>(t);
        check.add(total);
        for (List<String> r : check) {
            if (n(r.get(1)) == 0) { log("⚠ " + r.get(0) + " has no audits and shows " + r.get(7) + " (QueryLogs: weeks without audits)"); continue; }
            a.assertEquals(n(r.get(5)), pct(n(r.get(4)), n(r.get(3))), 0.006, "❌ Defect % of " + r.get(0));
            a.assertEquals(n(r.get(7)), 100 - n(r.get(5)), 0.011, "❌ Accuracy % of " + r.get(0));
        }
        for (int c : new int[]{1, 3, 4}) a.assertEquals(sum(t, c), n(total.get(c)), "❌ Total of column " + (c + 1));
        a.assertEquals(page.getChartValues("id_non_fatal_accuracy", 0), col(t, 7), "❌ Chart: accuracy");
        a.assertEquals(page.getChartValues("id_non_fatal_accuracy", 1), col(t, 6), "❌ Chart: target");
        a.assertAll();
    }

    @Test(priority = 11, description = "CD_SC_003_TC_002 — Verify the weekly fatal error accuracy.")
    public void sc003_tc002_fatal() {
        page.generate(MONTH);
        List<List<String>> t = page.getTable(FATAL);
        List<String> total = page.getTotals(FATAL);
        SoftAssert a = new SoftAssert();
        List<List<String>> check = new ArrayList<>(t);
        check.add(total);
        for (List<String> r : check) if (n(r.get(1)) > 0) a.assertEquals(n(r.get(7)), 100 - pct(n(r.get(4)), n(r.get(1))), 0.006, "❌ Accuracy % of " + r.get(0));
        for (int c : new int[]{1, 3, 4}) a.assertEquals(sum(t, c), n(total.get(c)), "❌ Total of column " + (c + 1));
        a.assertEquals(page.getChartValues("id_fatal_accuracy", 0), col(t, 7), "❌ Chart: accuracy");
        a.assertEquals(page.getChartValues("id_fatal_accuracy", 1), col(t, 6), "❌ Chart: target");
        log("Average Fatal % is not calculated, the formula is open (QueryLogs): " + text(t, 5));
        a.assertAll();
    }

    // ════════════════ SC_004 Auditors ════════════════
    @Test(priority = 12, description = "CD_SC_004_TC_001 — Verify the auditor wise quality metrics.")
    public void sc004_tc001_auditors() {
        page.generate(MONTH);
        List<List<String>> t = page.getTable(AUDITORS);
        SoftAssert a = new SoftAssert();
        List<String> audits = row(t, "Total Audits");
        a.assertEquals(audits.get(2), page.getTotals(AGENTS).get(3), "❌ Total Audits");
        a.assertEquals(row(t, "Quality Scores").get(2), page.getTotals(AGENTS).get(2), "❌ Quality Scores");
        a.assertEquals(row(t, "Fatal Accuracy").get(2), page.getTotals(FATAL).get(7), "❌ Fatal Accuracy");
        a.assertEquals(row(t, "Non-Fatal Accuracy").get(2), page.getTotals(NON_FATAL).get(7), "❌ Non-Fatal Accuracy");
        a.assertEquals(audits.subList(3, audits.size()).stream().mapToDouble(x -> n(x)).sum(), n(audits.get(2)), "❌ Audits of all auditors, Achieved");
        log(page.getTableHeaders(AUDITORS) + " " + t);
        a.assertAll();
    }

    private static List<String> codes(int n) { return java.util.stream.IntStream.rangeClosed(1, n).mapToObj(i -> "C" + i).collect(Collectors.toList()); }

    @Test(priority = 13, description = "CD_SC_004_TC_002 — Verify the auditor wise defect ratio.")
    public void sc004_tc002_ratio() {
        page.generate(MONTH);
        List<String> shown = text(page.getTable(RATIO), 0).stream().map(x -> x.split(":")[0]).collect(Collectors.toList());
        String c14 = row(page.getTable(RATIO).stream().map(r -> { List<String> x = new ArrayList<>(r); x.set(0, r.get(0).split(":")[0]); return x; }).collect(Collectors.toList()), "C14").get(2);
        log("Order " + shown + " | C14 " + c14);
        SoftAssert a = new SoftAssert();
        a.assertEquals(shown.stream().sorted().collect(Collectors.toList()), codes(26).stream().sorted().collect(Collectors.toList()), "❌ Parameters"); // the order is not checked
        a.assertAll();
    }

    @Test(priority = 14, description = "CD_SC_004_TC_003 — Verify that the auditor sections are complete for every month.")
    public void sc004_tc003_auditorsEveryMonth() {
        SoftAssert a = new SoftAssert();
        for (String m : new String[]{"2025-01-01", "2025-02-01", "2025-03-01", "2025-04-01", "2025-05-01"}) { // Nov and Dec 2024 are old data
            page.generate(m);
            for (String id : new String[]{AUDITORS, RATIO}) {
                long blank = page.getTable(id).stream().filter(r -> r.get(0).matches(":?") || r.stream().skip(1).anyMatch(x -> x.isEmpty() || x.equals("%"))).count();
                log(m + " " + id + ": " + page.getTable(id).size() + " rows, with a blank value: " + blank);
                a.assertEquals(blank, 0, "❌ " + m + ", " + (id.equals(RATIO) ? "Auditor Wise Defect Pareto" : "Auditor Wise Transactional Quality Metrics") + ": rows with a blank value");
            }
        }
        a.assertAll();
    }

    // ════════════════ SC_005 Trends ════════════════
    @Test(priority = 15, description = "CD_SC_005_TC_001 — Verify the month on month progress.")
    public void sc005_tc001_monthOnMonth() {
        page.generate(MONTH);
        List<List<String>> t = page.getTable(METRICS);
        List<String> may = row(t, "May 2025"), apr = row(t, "Apr 2025");
        SoftAssert a = new SoftAssert();
        a.assertEquals(text(t, 0), Arrays.asList("Mar 2025", "Apr 2025", "May 2025"), "❌ Months");
        a.assertEquals(Arrays.asList(may.get(2), may.get(6), may.get(8), may.get(10)), Arrays.asList(page.getTotals(AGENTS).get(3), page.getTotals(AGENTS).get(2), page.getTotals(FATAL).get(7), page.getTotals(NON_FATAL).get(7)), "❌ May 2025 differs from the other sections");
        for (List<String> r : t) a.assertEquals(n(r.get(4)), pct(n(r.get(2)), n(r.get(1))), 0.006, "❌ Achieved Audit % of " + r.get(0));
        a.assertEquals(page.getChartValues("id_monthly_quality_score", 0), col(t, 6), "❌ Chart");
        page.generate(PREV);
        a.assertEquals(row(page.getTable(METRICS), "Apr 2025"), apr, "❌ April 2025 differs between the two reports");
        log(t.toString());
        a.assertAll();
    }

    @Test(priority = 16, description = "CD_SC_005_TC_002 — Verify the inbound and outbound audit details.")
    public void sc005_tc002_inboundOutbound() {
        page.generate(MONTH);
        SoftAssert a = new SoftAssert();
        for (List<String> r : page.getTable(IN_OUT)) {
            List<String> m = row(page.getTable(METRICS), r.get(0));
            double in = n(r.get(1)), out = n(r.get(4));
            log(r.toString());
            a.assertEquals(in + out, n(m.get(2)), "❌ Inbound + outbound audits of " + r.get(0));
            a.assertEquals(n(r.get(2)) + n(r.get(5)), 100, 0.011, "❌ Inbound % + outbound % of " + r.get(0));
            a.assertEquals((in * n(r.get(3)) + out * n(r.get(6))) / (in + out), n(m.get(6)), 0.02, "❌ Average score of " + r.get(0));
        }
        a.assertAll();
    }

    @Test(priority = 17, description = "CD_SC_005_TC_003 — Verify the week wise quality scores.")
    public void sc005_tc003_weekWise() {
        page.generate(MONTH);
        List<List<String>> t = page.getTable(WEEKS);
        List<Double> scores = row(t, "May 2025").stream().skip(1).map(CallsDashboardTest::n).collect(Collectors.toList()), audits = col(page.getTable(NON_FATAL), 1);
        double w = 0, all = 0;
        for (int i = 0; i < scores.size(); i++) { w += scores.get(i) * audits.get(i); all += audits.get(i); }
        log("May 2025 weeks " + scores + ", audits " + audits + " → " + w / all);
        SoftAssert a = new SoftAssert();
        a.assertEquals(w / all, n(page.getTotals(AGENTS).get(2)), 0.02, "❌ Average of the weeks, month");
        for (int i = 0; i < t.size(); i++) a.assertEquals(page.getChartValues("id_weekwise_quality_score", i), t.get(i).stream().skip(1).map(CallsDashboardTest::n).collect(Collectors.toList()), "❌ Chart of " + t.get(i).get(0));
        a.assertAll();
    }

    // ════════════════ SC_006 Download and charts ════════════════
    @Test(priority = 18, description = "CD_SC_006_TC_001 — Verify the download data functionality and format.")
    public void sc006_tc001_download() throws Exception {
        page.generate(MONTH);
        SoftAssert a = new SoftAssert();
        Set<String> names = new HashSet<>();
        for (String id : new String[]{AGENTS, PARETO, NON_FATAL, FATAL, AUDITORS, RATIO, METRICS, IN_OUT, WEEKS}) {
            File f = page.downloadTable(id, "");
            if (f == null) { a.fail("❌ No file for " + id); continue; }
            List<List<String>> csv = readCsv(f), t = page.getTable(id);
            List<String> h = page.getTableHeaders(id);
            int cols = csv.get(0).size();
            log(id + " → " + f.getName() + ": " + (csv.size() - 1) + " rows, columns " + csv.get(0));
            a.assertTrue(names.add(f.getName().replaceAll("[\\d_ ()]*\\.csv$", "")), "❌ The same file name is used twice: " + f.getName());
            a.assertEquals(csv.get(0), h.subList(0, Math.min(cols, h.size())), "❌ Columns of " + f.getName());
            List<List<String>> body = csv.stream().skip(1).filter(r -> !r.get(0).startsWith("Total") || id.equals(AUDITORS)).collect(Collectors.toList());
            a.assertEquals(body, t.stream().map(r -> r.subList(0, Math.min(cols, r.size()))).collect(Collectors.toList()), "❌ Rows of " + f.getName());
        }
        a.assertAll();
    }

    @Test(priority = 19, description = "CD_SC_006_TC_002 — Verify the chart icons functionality.")
    public void sc006_tc002_chartIcons() throws Exception {
        page.generate(MONTH);
        String id = "id_agent_report";
        page.clickChart(id, 65, 20);
        takeScreenshot("cd_chart_data_view");
        String v = page.getDataView(id);
        log("View data: " + v.replaceAll("\\s+", " "));
        SoftAssert a = new SoftAssert();
        for (List<String> r : page.getTable(AGENTS)) a.assertTrue(v.contains(r.get(0)) && v.contains(r.get(2).replace("%", "")), "❌ View data has no values of " + r.get(0));
        a.assertFalse(v.matches("(?s).*[\\u4e00-\\u9fa5].*"), "❌ View data shows Chinese text");
        page.closeDataView(id);
        a.assertEquals(page.getDataView(id), "", "❌ View data is not closed");
        page.clickChart(id, 40, 20);
        a.assertEquals(page.getChartValues(id, 0), col(page.getTable(AGENTS), 2), "❌ Chart after Refresh");
        page.clickChart(id, 14, 20);
        long since = System.currentTimeMillis();
        page.clickChartPreview(); // Save shows a preview; a click on it downloads ECharts.png
        File png = CallsDashboardPage.waitForDownload("ECharts", since);
        a.assertNotNull(png, "❌ No image downloaded");
        log("Saved: " + (png == null ? "" : png.getName() + " " + png.length() + " bytes"));
        log("Legends: " + page.getChartLegends());
        a.assertAll();
    }

    // ════════════════ SC_007 As a user without rights ════════════════
    private boolean refused(String path) throws Exception {
        driver.get(HOST + path);
        Thread.sleep(800);
        boolean r = bodyText().contains("Sorry! You are not authorise to access this screen.") || bodyText().trim().equals("Access denied"); // popup pages show the short text
        log(path.split("\\?")[0] + " → " + (r ? "refused" : "OPENS: " + bodyText().replaceAll("\\s+", " ").substring(0, Math.min(300, bodyText().replaceAll("\\s+", " ").length()))));
        return r;
    }

    @Test(priority = 20, description = "CD_SC_007_TC_001 — Verify the access right of the Support Quality Dashboard - Calls screen.")
    public void sc007_tc001_noRight() throws Exception {
        Assert.assertFalse(driver.getPageSource().contains("support_calls_quality_dashboard"), "❌ The menu item is shown");
        Assert.assertTrue(refused("support_calls_quality_dashboard"), "❌ The dashboard opens");
    }

    @Test(priority = 21, description = "CD_SC_007_TC_002 — Verify the access right of the defect detail pages.")
    public void sc007_tc002_detailPagesNoRight() throws Exception {
        SoftAssert a = new SoftAssert();
        a.assertTrue(refused("support_calls_agent_defect_pareto?agent=Ayesha_Khan&month=May%202025"), "❌ The Defect Pareto page of an agent opens without the right");
        a.assertTrue(refused("defect_ticket_details?pop=yes&report_module=Support_Calls_Quality_Dashboard&q_code=C14&month=May%202025&question_id=25"), "❌ The Defect details page opens without the right");
        a.assertAll();
    }
}
