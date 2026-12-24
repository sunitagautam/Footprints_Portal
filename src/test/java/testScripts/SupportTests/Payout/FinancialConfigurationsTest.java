package testScripts.SupportTests.Payout;

import org.testng.Assert;
import org.testng.Reporter;
import org.testng.annotations.Test;
import pages.Support.Payout.FinancialConfigurationsPage;

import java.io.File;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.util.*;
import java.util.stream.Collectors;

import static pages.Support.Payout.FinancialConfigurationsPage.*;

// ═══════════════════════════════════════════════════════════════
// FINANCIAL CONFIGURATIONS (Support → Payout → Franchise Financial Configurations)
// Test cases: TC_Support_Payout.xlsx, sheet TC_FinancialConfigurations. Runs as Aijaz Ahmed.
// Saves ONLY on Demo Center (id 100), approved by the user 2026-12-24; every saving test puts the values back and checks it.
// Its GST Address had a long dash that the page refuses; it was replaced by "-" for good (user OK, 2026-12-24).
// Not automated: FC_SC003_TC_001 (user without the right).
// ═══════════════════════════════════════════════════════════════
public class FinancialConfigurationsTest extends PayoutBaseTest {

    private static final String ID = "100", CENTER = "Demo Center";
    private static final String SUCCESS = "Center details has been updated successfully.";
    private static final Map<String, String> ORIGINAL = new LinkedHashMap<>();
    static {
        ORIGINAL.put(CHILDCARE, "12.00");
        ORIGINAL.put(PRESCHOOL, "12.00");
        ORIGINAL.put(GST, "08ABCDE1234F1Z5");
        ORIGINAL.put(QB, "DEMO1");
        ORIGINAL.put(ADDRESS, "Unit No 1, 2nd Floor Tower- C, Bhutani Technopark Sector 127 - Noida");
    }
    FinancialConfigurationsPage page;

    @Override protected String screenKey() { return "Payout Financial Configurations"; }
    // Which of the three Payout rights opens this screen is not confirmed (QueryLogs Q2)
    @Override protected String right() { return "Manage_Franchise_Payout"; }

    @Override protected void open() throws Exception {
        navigations.goToPayoutFinancialConfigurations();
        page = new FinancialConfigurationsPage(driver);
        Assert.assertTrue(page.isPageLoaded(), "❌ Financial Configurations did not load");
    }

    private static void log(String s) { Reporter.log(s, true); }

    // A center without a saved share shows only "%" → 0
    private static BigDecimal pct(String s) {
        String n = s.replace("%", "").trim();
        return n.isEmpty() ? BigDecimal.ZERO : new BigDecimal(n);
    }

    // For the sort check a blank share comes before 0.00
    private static BigDecimal sortKey(String s) { return s.replace("%", "").trim().isEmpty() ? BigDecimal.ONE.negate() : pct(s); }

    // ════════════════ Save helpers (Demo Center only) ════════════════
    // ✅ Opens Demo Center, fills the original values plus the changes, submits; returns the message
    private String save(Map<String, String> changes, boolean acceptDuplicate) throws InterruptedException {
        page.openUpdate(ID, CENTER);
        Map<String, String> v = new LinkedHashMap<>(ORIGINAL);
        v.putAll(changes);
        v.forEach(page::fill);
        String m = page.submit();
        if (acceptDuplicate && !m.isEmpty() && !m.contains(SUCCESS) && page.isPopupOpen()) m = page.submit();
        return m;
    }

    private void restore() throws Exception {
        openScreen();
        save(Collections.emptyMap(), true);
        Thread.sleep(3500);
        openScreen();
        Map<String, String> r = page.getCenter(ID);
        Assert.assertEquals(pct(r.get("FP Childcare Share %")), new BigDecimal("12.00"), "❌ Demo Center was not restored: " + r);
        Assert.assertEquals(pct(r.get("FP Preschools and Daycare Share %")), new BigDecimal("12.00"), "❌ Demo Center was not restored: " + r);
        Assert.assertEquals(r.get("GST"), ORIGINAL.get(GST), "❌ Demo Center was not restored: " + r);
        page.openUpdate(ID, CENTER);
        Assert.assertEquals(page.getValue(QB), ORIGINAL.get(QB), "❌ Demo Center Quickbooks Code was not restored");
        Assert.assertEquals(page.getValue(ADDRESS), ORIGINAL.get(ADDRESS), "❌ Demo Center GST Address was not restored");
        page.cancel(false);
        log("   Demo Center restored: " + r + " | QB " + ORIGINAL.get(QB));
    }

    // ════════════════ List ════════════════
    @Test(priority = 1, description = "FC_SC001_TC_001 — Default view")
    public void sc001_tc001_defaultView() {
        log("▶ FC_SC001_TC_001 | menu " + page.getMenuPaths() + " | " + page.getInfoText());
        Assert.assertEquals(page.getHeading(), "Financial Configurations", "❌ Heading");
        Assert.assertEquals(page.getShownHeaders(), Arrays.asList("Center Name", "FP Childcare Share %", "FP Preschools and Daycare Share %", "Total Share %", "GST", "Actions"), "❌ Columns");
        Assert.assertEquals(page.getNeverHeaders(), Collections.singletonList("Center Id"), "❌ Hidden column");
        Assert.assertEquals(page.getPageLength(), 10, "❌ Rows per page");
        Assert.assertTrue(page.getExportButtons().get(0).startsWith("Download Centers Data"), "❌ Download button");
        Assert.assertTrue(page.getInfoText().startsWith("Showing 1 to 10 of"), "❌ Entries info");
        int rows = page.getRowCount();
        Assert.assertEquals(page.getRowHtml(rows).stream().filter(h -> h.contains("title=\"Update FP Share\"")).count(), rows, "❌ Every row has the Update icon");
    }

    @Test(priority = 2, description = "FC_SC001_TC_002 — Total Share %")
    public void sc001_tc002_totalShare() {
        List<String> bad = new ArrayList<>();
        int zero = 0;
        List<Map<String, String>> rows = page.getRows(0);
        for (Map<String, String> r : rows) {
            BigDecimal t = pct(r.get("Total Share %"));
            if (t.signum() == 0) zero++;
            if (t.compareTo(pct(r.get("FP Childcare Share %")).add(pct(r.get("FP Preschools and Daycare Share %")))) != 0 || t.compareTo(new BigDecimal(100)) > 0) bad.add(r.toString());
        }
        log("▶ FC_SC001_TC_002 | " + rows.size() + " centers | total 0%: " + zero + " (QueryLogs Q10), of these share shown only as %: " + rows.stream().filter(r -> r.get("FP Childcare Share %").equals("%")).count() + " | wrong " + bad);
        Assert.assertTrue(rows.size() > 100, "❌ Too few centers: " + rows.size());
        Assert.assertTrue(bad.isEmpty(), "❌ Wrong Total Share %: " + bad);
    }

    @Test(priority = 3, description = "FC_SC001_TC_003 — Search, sorting and pagination")
    public void sc001_tc003_searchSortPage() throws InterruptedException {
        for (String k : Arrays.asList("Sector 52 - Mayfield Garden", ORIGINAL.get(GST))) {
            page.search(k);
            log("▶ FC_SC001_TC_003 | search " + k + " → " + page.getRowCount());
            Assert.assertTrue(page.getRowCount() > 0, "❌ No result for " + k);
            for (Map<String, String> r : page.getRows(0)) Assert.assertTrue(r.toString().contains(k), "❌ Row without " + k + ": " + r);
        }
        page.search("zzzqqq");
        Assert.assertEquals(page.getEmptyMessage(), "No matching records found", "❌ No-match message");
        page.search("");
        List<String> problems = new ArrayList<>();
        for (String col : Arrays.asList("FP Childcare Share %", "FP Preschools and Daycare Share %", "Total Share %")) {
            for (int i = 0; i < 2; i++) {
                boolean asc = page.sortBy(col).contains("asc");
                List<BigDecimal> v = page.getRows(0).stream().map(r -> sortKey(r.get(col))).collect(Collectors.toList());
                List<BigDecimal> e = new ArrayList<>(v);
                e.sort(asc ? Comparator.naturalOrder() : Comparator.reverseOrder());
                for (int k = 0; k < v.size(); k++) if (v.get(k).compareTo(e.get(k)) != 0) {
                    problems.add(col + (asc ? " asc" : " desc") + ": row " + (k + 1) + " is " + v.get(k) + ", expected " + e.get(k));
                    break;
                }
            }
        }
        for (String col : Arrays.asList("Center Name", "GST")) {
            boolean asc = page.sortBy(col).contains("asc");
            List<String> v = page.getRows(0).stream().map(r -> r.get(col).toLowerCase()).collect(Collectors.toList());
            List<String> bad = new ArrayList<>();
            for (int k = 1; k < v.size(); k++) if ((asc ? 1 : -1) * v.get(k - 1).compareTo(v.get(k)) > 0) bad.add(v.get(k - 1) + " / " + v.get(k));
            log("   " + col + (asc ? " asc" : " desc") + " | out of order " + bad);
            if (!bad.isEmpty()) problems.add(col + ": " + bad);
        }
        String first = page.getInfoText();
        page.nextPage();
        Assert.assertEquals(page.getCurrentPage(), 2, "❌ Next page");
        Assert.assertNotEquals(page.getInfoText(), first, "❌ Entries info did not change");
        page.previousPage();
        Assert.assertEquals(page.getCurrentPage(), 1, "❌ Previous page");
        Assert.assertTrue(problems.isEmpty(), "❌ Sorting (percentages must sort as numbers): " + problems);
    }

    @Test(priority = 4, description = "FC_SC001_TC_004 — Download")
    public void sc001_tc004_download() throws Exception {
        List<Map<String, String>> rows = page.getRows(0);
        File f = page.downloadExport("Footprint_Share_List_");
        Assert.assertNotNull(f, "❌ No file downloaded");
        List<String> lines = Files.readAllLines(f.toPath());
        log("▶ FC_SC001_TC_004 | " + f.getName() + " | " + lines.get(0) + " | rows " + (lines.size() - 1));
        Assert.assertTrue(f.getName().matches("Footprint_Share_List_\\d{2}_\\d{2}_\\d{4}.*\\.csv"), "❌ File name " + f.getName());
        Assert.assertEquals(lines.get(0).replace("\uFEFF", ""), "\"Center Id\",\"Center Name\",\"FP Childcare Share %\",\"FP Preschools and Daycare Share %\",\"Total Share %\",\"GST\"", "❌ Columns");
        Assert.assertEquals(lines.size() - 1, rows.size(), "❌ Rows in the file");
        Set<String> file = new HashSet<>(lines);
        Map<String, String> demo = rows.stream().filter(r -> ID.equals(r.get("Center Id"))).findFirst().orElseThrow();
        String line = "\"" + String.join("\",\"", ID, CENTER, demo.get("FP Childcare Share %"), demo.get("FP Preschools and Daycare Share %"), demo.get("Total Share %"), demo.get("GST")) + "\"";
        Assert.assertTrue(file.contains(line), "❌ Demo Center row is not in the file: " + line);
    }

    // ════════════════ Update popup, nothing saved ════════════════
    @Test(priority = 5, description = "FC_SC002_TC_001 — Update popup default view")
    public void sc002_tc001_popup() throws InterruptedException {
        Map<String, String> r = page.getCenter(ID);
        page.openUpdate(ID, CENTER);
        log("▶ FC_SC002_TC_001 | " + page.getPopupTitle() + " | " + page.getLabels() + " | QB " + page.getValue(QB) + " | address " + page.getValue(ADDRESS));
        Assert.assertEquals(page.getPopupTitle(), "Financial Configurations Demo Center", "❌ Title");
        Assert.assertEquals(page.getLabels(), Arrays.asList("FP Childcare Share (%) *", "FP Preschool & Daycare Share (%) *", "GST Number", "Quickbooks Code *", "GST Address"), "❌ Fields");
        Assert.assertEquals(page.getButtons(), Arrays.asList("Cancel", "Submit"), "❌ Buttons");
        Assert.assertTrue(page.hasCloseIcon(), "❌ Close icon");
        Assert.assertEquals(pct(page.getValue(CHILDCARE)), pct(r.get("FP Childcare Share %")), "❌ Childcare share");
        Assert.assertEquals(pct(page.getValue(PRESCHOOL)), pct(r.get("FP Preschools and Daycare Share %")), "❌ Preschool share");
        Assert.assertEquals(page.getValue(GST), r.get("GST"), "❌ GST Number");
        Assert.assertFalse(page.getValue(QB).isEmpty(), "❌ Quickbooks Code is blank");
    }

    @Test(priority = 6, description = "FC_SC002_TC_002 — Mandatory fields")
    public void sc002_tc002_mandatory() throws InterruptedException {
        page.openUpdate(ID, CENTER);
        for (String f : Arrays.asList(CHILDCARE, PRESCHOOL, QB)) page.fill(f, "");
        Map<String, String> e = page.submitWithoutSaving();
        log("▶ FC_SC002_TC_002 | " + e);
        Assert.assertFalse(e.containsKey("SENT"), "❌ Blank mandatory fields were sent");
        Assert.assertTrue(e.keySet().containsAll(Arrays.asList(CHILDCARE, PRESCHOOL, QB)), "❌ Fields without a message: " + e);
        Assert.assertFalse(e.containsKey(GST), "❌ GST Number is optional but shows a message (QueryLogs Q8): " + e);
        Assert.assertFalse(e.get(CHILDCARE).contains("Daycare"), "❌ Share messages are swapped (QueryLogs Q8): " + e);
    }

    @Test(priority = 7, description = "FC_SC002_TC_003 — Invalid shares")
    public void sc002_tc003_invalidShares() throws InterruptedException {
        page.openUpdate(ID, CENTER);
        page.fill(CHILDCARE, "abc");
        page.fill(PRESCHOOL, "x");
        page.fill(ADDRESS, ORIGINAL.get(ADDRESS));
        Map<String, String> e = page.submitWithoutSaving(), want = new HashMap<>();
        log("▶ FC_SC002_TC_003 | " + e);
        want.put(CHILDCARE, "Please enter valid value");
        want.put(PRESCHOOL, "Please enter valid value");
        Assert.assertEquals(e, want, "❌ Only the two shares must show the message (QueryLogs Q8)");
    }

    @Test(priority = 8, description = "FC_SC002_TC_005 — GST Address rule")
    public void sc002_tc005_gstAddress() throws InterruptedException {
        page.openUpdate(ID, CENTER);
        String saved = page.getValue(ADDRESS);
        log("▶ FC_SC002_TC_005 | saved address \"" + saved + "\" unchanged → " + page.submitWithoutSaving());
        page.fill(ADDRESS, "");
        Map<String, String> blank = page.submitWithoutSaving();
        page.fill(ADDRESS, "Test @@ <>");
        Map<String, String> invalid = page.submitWithoutSaving();
        page.fill(ADDRESS, ORIGINAL.get(ADDRESS));
        Map<String, String> valid = page.submitWithoutSaving();
        log("   blank " + blank + " | invalid " + invalid + " | valid " + valid + " | copy/cut/paste blocked " + page.isPasteBlocked(ADDRESS) + " (QueryLogs Q12)");
        Assert.assertEquals(blank.get(ADDRESS), "GST Address is required when GST Number is entered", "❌ Blank address");
        Assert.assertEquals(invalid.get(ADDRESS), "Invalid format", "❌ Invalid address");
        Assert.assertFalse(blank.containsKey("SENT") || invalid.containsKey("SENT"), "❌ Invalid address was sent");
        Assert.assertEquals(valid.keySet(), Collections.singleton("SENT"), "❌ A valid address is refused");
    }

    @Test(priority = 9, description = "FC_SC002_TC_009 — Cancel and close icon")
    public void sc002_tc009_cancel() throws Exception {
        Map<String, String> before = page.getCenter(ID);
        for (boolean icon : new boolean[]{false, true}) {
            page.openUpdate(ID, CENTER);
            page.fill(CHILDCARE, "13.00");
            page.cancel(icon);
            Assert.assertFalse(page.isPopupOpen(), "❌ The popup is still open");
            open();
            Assert.assertEquals(page.getCenter(ID), before, "❌ Values changed after " + (icon ? "the close icon" : "Cancel"));
        }
    }

    // ════════════════ Saves on Demo Center ════════════════
    @Test(priority = 10, description = "FC_SC002_TC_007 — Valid update")
    public void sc002_tc007_update() throws Exception {
        try {
            String m = save(Map.of(CHILDCARE, "13.50", PRESCHOOL, "11.25"), false);
            log("▶ FC_SC002_TC_007 | " + m);
            Assert.assertTrue(m.contains(SUCCESS), "❌ Message " + m);
            Thread.sleep(3500);
            open();
            Map<String, String> r = page.getCenter(ID);
            log("   " + r);
            Assert.assertEquals(pct(r.get("FP Childcare Share %")), new BigDecimal("13.50"), "❌ Childcare share");
            Assert.assertEquals(pct(r.get("FP Preschools and Daycare Share %")), new BigDecimal("11.25"), "❌ Preschool share");
            Assert.assertEquals(pct(r.get("Total Share %")), new BigDecimal("24.75"), "❌ Total");
            page.openUpdate(ID, CENTER);
            Assert.assertEquals(pct(page.getValue(CHILDCARE)), new BigDecimal("13.50"), "❌ Popup value");
        } finally { restore(); }
    }

    // ✅ Submits each change, records what is saved and restores; returns the invalid values that were accepted
    private List<String> accepted(String tc, List<Map<String, String>> changes) throws Exception {
        List<String> out = new ArrayList<>();
        try {
            for (Map<String, String> c : changes) {
                openScreen();
                String m = save(c, false);
                if (m.contains(SUCCESS)) Thread.sleep(3500);
                open();
                Map<String, String> r = page.getCenter(ID);
                log("▶ " + tc + " | " + c + " → \"" + m + "\" | saved " + r);
                if (m.contains(SUCCESS)) out.add(c + " → " + r);
            }
        } finally { restore(); }
        return out;
    }

    @Test(priority = 11, description = "FC_SC002_TC_004 — Share limits")
    public void sc002_tc004_limits() throws Exception {
        List<String> a = accepted("FC_SC002_TC_004", Arrays.asList(Map.of(CHILDCARE, "-5"), Map.of(CHILDCARE, "101"), Map.of(CHILDCARE, "60", PRESCHOOL, "60")));
        Assert.assertTrue(a.isEmpty(), "❌ Invalid shares accepted (QueryLogs Q9): " + a);
    }

    @Test(priority = 12, description = "FC_SC002_TC_006 — GST Number format")
    public void sc002_tc006_gstFormat() throws Exception {
        List<String> a = accepted("FC_SC002_TC_006", Collections.singletonList(Map.of(GST, "12345")));
        Assert.assertTrue(a.isEmpty(), "❌ Invalid GST Number accepted (QueryLogs Q11): " + a);
    }

    // The page sends duplicate=check on the first Submit, so it should only inform. Centers of one company may share a GST
    // Number, so that value is only recorded (QueryLogs Q13); a Quickbooks Code must be unique.
    @Test(priority = 13, description = "FC_SC002_TC_008 — Duplicate check")
    public void sc002_tc008_duplicate() throws Exception {
        page.openUpdate("4", "Sector 52 - Mayfield Garden");
        String otherQb = page.getValue(QB);
        page.cancel(false);
        String otherGst = page.getCenter("145").get("GST"); // Mayfield Garden, Sector 51, Gurgaon
        List<String> a = accepted("FC_SC002_TC_008", Arrays.asList(Map.of(GST, otherGst), Map.of(QB, otherQb)));
        Assert.assertTrue(a.stream().noneMatch(x -> x.contains(QB)), "❌ Quickbooks Code of another center saved without a message: " + a);
    }
}
