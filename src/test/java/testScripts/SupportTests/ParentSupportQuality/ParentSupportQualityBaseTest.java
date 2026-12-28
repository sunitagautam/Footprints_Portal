package testScripts.SupportTests.ParentSupportQuality;

import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriverException;
import org.testng.Assert;
import org.testng.Reporter;
import org.testng.annotations.BeforeMethod;
import pages.Navigations;
import pages.Settings.SystemLogs.UserRightsPage;
import utils.BaseTest;

import java.lang.reflect.Method;

// ═══════════════════════════════════════════════════════════════
// Shared setup of the Support → Parent Support Quality tests. Runs as Jaydeep Kar (input_UserRights.xlsx). A test that needs
// another user names it in userFor(): Rakesh (the only one of the two with Initiate Re-Audit) or the user without rights.
// Changing the user = a new browser, because only Rakesh can open User Rights to switch.
// ═══════════════════════════════════════════════════════════════
public abstract class ParentSupportQualityBaseTest extends BaseTest {

    protected static final String MAIN = "Parent Support Quality", NO_ACCESS = "Parent Support Quality No Access", RAKESH = "Rakesh";
    protected Navigations navigations;
    private String current = RAKESH;

    protected abstract void open() throws Exception;

    /** MAIN, NO_ACCESS or RAKESH */
    protected String userFor(String testMethod) { return MAIN; }

    protected static void log(String s) { Reporter.log(s, true); }

    protected String bodyText() { return String.valueOf(((JavascriptExecutor) driver).executeScript("return document.body.innerText;")); }

    protected void loginAs(String key) throws Exception {
        if (key.equals(current) && navigations != null) return;
        if (!RAKESH.equals(current)) relaunch();
        navigations = new Navigations(driver);
        acknowledgePolicyNotificationIfPresent();
        closeNotificationDropdownIfOpen();
        if (!RAKESH.equals(key)) {
            String user = getUserForScreen(key);
            Assert.assertFalse(user.isEmpty(), "❌ No user for " + key + " in input_UserRights.xlsx");
            navigations.goToUserRights();
            new UserRightsPage(driver).switchUser(user);
            Assert.assertTrue(bodyText().contains(user), "❌ UAT did not switch to " + user);
        }
        current = key;
    }

    /** CSV rows; quoted values can hold commas and line breaks */
    protected static java.util.List<java.util.List<String>> readCsv(java.io.File f) throws Exception {
        String s = new String(java.nio.file.Files.readAllBytes(f.toPath()), java.nio.charset.StandardCharsets.UTF_8).replace("\uFEFF", "").replace("\r\n", "\n");
        java.util.List<java.util.List<String>> out = new java.util.ArrayList<>(); java.util.List<String> row = new java.util.ArrayList<>(); StringBuilder c = new StringBuilder(); boolean q = false;
        for (char x : (s.endsWith("\n") ? s : s + "\n").toCharArray()) {
            if (x == '"') q = !q;
            else if (!q && (x == ',' || x == '\n')) { row.add(c.toString().replaceAll("\\s+", " ").trim()); c.setLength(0); if (x == '\n') { out.add(row); row = new java.util.ArrayList<>(); } }
            else c.append(x);
        }
        return out;
    }

    private void relaunch() throws Exception {
        try { driver.quit(); } catch (Exception ignored) { }
        openBrowser("chrome");
        current = RAKESH;
        navigations = null;
    }

    @BeforeMethod(alwaysRun = true)
    public void openScreen(Method m) throws Exception {
        String key = userFor(m.getName());
        for (int attempt = 1; ; attempt++) {
            try {
                dismissAlertIfPresent();
                driver.getTitle();
                loginAs(key);
                if (!NO_ACCESS.equals(key)) open();
                return;
            } catch (WebDriverException e) {
                if (attempt > 2) throw e;
                System.out.println("⚠ " + e.getClass().getSimpleName() + " — relaunching the browser");
                relaunch();
            }
        }
    }
}
