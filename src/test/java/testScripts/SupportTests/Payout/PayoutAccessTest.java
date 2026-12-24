package testScripts.SupportTests.Payout;

import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.OutputType;
import org.openqa.selenium.TakesScreenshot;
import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.DataProvider;
import org.testng.annotations.Test;
import pages.Navigations;
import pages.Settings.SystemLogs.UserRightsPage;
import utils.BaseTest;

import java.io.File;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

// ═══════════════════════════════════════════════════════════════
// SUPPORT → PAYOUT — access right of every screen (the "Access right" test case of each sheet in TC_Support_Payout.xlsx).
// Runs as a user without the Payout rights (Rakshita Singh EP-14768, user_id 4768: only Billing_Module). Only opens pages.
// Consolidated Invoice Report and Line Items Report (GST): menu right Franchise_Franchise, page right Billing_Module, so for this
// user the menu item is hidden but the URL opens. Their step 4 needs a user without Billing_Module.
// The last test is the control: Aijaz Ahmed sees all 8 menu items, so a missing item really means "no right".
// ═══════════════════════════════════════════════════════════════
public class PayoutAccessTest extends BaseTest {

    private static final String BASE = "https://test-franchise.footprintseducation.in/";
    private static final String NO_ACCESS_USER_ID = System.getProperty("payoutNoAccessUserId", "4768");
    private static final String REFUSED = "not authorise to access this screen";
    private final Map<String, Boolean> has = new HashMap<>();
    private Navigations navigations;
    private String user = "";

    @DataProvider(name = "screens")
    public Object[][] screens() {  // name, url, menu right, page right, popup url or null
        return new Object[][]{
                {"BH", "payout_budget_heads", "Manage_Franchise_Payout", "Manage_Franchise_Payout", "pop_payout_budget_heads?pop=yes"},
                {"FC", "fp_shares_list", "Manage_Franchise_Payout", "Manage_Franchise_Payout", "update_fp_share?pop=yes&franchise_id=100"},
                {"ME", "payout_centers_monthly_expenses", "Publish_Monthly_Expense", "Publish_Monthly_Expense", null},
                {"MC", "franchise_settlement_calculation", "Franchise_Franchise", "Franchise_Franchise", null},
                {"LI", "line_items_report", "Franchise_Franchise", "Manage_Franchise_Payout", null},
                {"PA", "transfer_payout", "Payout_Transfer", "Payout_Transfer", null},
                {"CO", "consolidated_payment_report", "Franchise_Franchise", "Billing_Module", null},
                {"LG", "gst_line_items_report", "Franchise_Franchise", "Billing_Module", null},
        };
    }

    @BeforeClass(alwaysRun = true)
    public void switchToUserWithoutRights() throws Exception {
        navigations = new Navigations(driver);
        acknowledgePolicyNotificationIfPresent();
        closeNotificationDropdownIfOpen();
        UserRightsPage rights = new UserRightsPage(driver);
        for (Object[] s : screens())
            for (int i = 2; i <= 3; i++)
                if (!has.containsKey((String) s[i])) has.put((String) s[i], rights.hasRight(NO_ACCESS_USER_ID, (String) s[i]));
        Assert.assertTrue(has.get("Billing_Module"), "❌ The rights list was not read: Billing_Module is expected for this user");
        switchTo(getUserForScreen("Payout No Access"));
    }

    @Test(priority = 1, dataProvider = "screens")
    public void accessWithoutTheRight(String screen, String url, String menuRight, String pageRight, String popup) throws Exception {
        if (user.isEmpty()) throw new SkipException("The user switch failed in setup");
        List<String> errors = new ArrayList<>();
        if (has.get(menuRight)) throw new SkipException(user + " now has " + menuRight + ": another user is needed");

        driver.get(BASE + "account_statement");
        Thread.sleep(1500);
        boolean inMenu = menuUrls().contains(url);
        System.out.println("▶ " + screen + " menu item shown: " + inMenu);
        if (inMenu) errors.add("The menu item is shown without " + menuRight);

        boolean mayOpen = has.get(pageRight);
        check(screen, url, mayOpen, errors);
        if (popup != null) check(screen + "_popup", popup, false, errors);
        Assert.assertTrue(errors.isEmpty(), "❌ " + screen + ": " + errors);
    }

    @Test(priority = 2)
    public void menuShownWithTheRight() throws Exception {
        driver.quit();
        openBrowser("chrome");
        navigations = new Navigations(driver);
        switchTo(getUserForScreen("Payout Budget Heads"));
        driver.get(BASE + "account_statement");
        Thread.sleep(1500);
        List<String> urls = menuUrls(), missing = new ArrayList<>();
        for (Object[] s : screens()) if (!urls.contains((String) s[1])) missing.add((String) s[1]);
        Assert.assertTrue(missing.isEmpty(), "❌ Not in the menu of " + user + ": " + missing);
    }

    private void check(String name, String url, boolean mayOpen, List<String> errors) throws Exception {
        driver.get(BASE + url);
        Thread.sleep(1500);
        String body = bodyText();
        boolean refused = body.contains(REFUSED);
        long controls = (Long) ((JavascriptExecutor) driver).executeScript("return document.querySelectorAll("
                + "'.content-wrapper table, .content-wrapper form select, #payout_budget_head_frm, #footprints_share').length;");
        System.out.println("▶ " + name + " " + url + " refused: " + refused + " | tables/filters: " + controls + " | "
                + body.replaceAll("\\s+", " ").replaceAll(".*(Sorry!.{0,70}).*", "$1").substring(0, Math.min(300, body.replaceAll("\\s+", " ").replaceAll(".*(Sorry!.{0,70}).*", "$1").length())));
        File shot = ((TakesScreenshot) driver).getScreenshotAs(OutputType.FILE);
        Files.createDirectories(new File("screenshots").toPath());
        Files.copy(shot.toPath(), new File("screenshots/access_" + name + ".png").toPath(), java.nio.file.StandardCopyOption.REPLACE_EXISTING);
        if (mayOpen && (refused || controls == 0)) errors.add(url + " does not open although the user has the page right");
        if (!mayOpen && !refused) errors.add(url + " does not show the \"not authorise\" message");
        if (!mayOpen && controls > 0) errors.add(url + " shows " + controls + " tables / filters without the right");
    }

    private void switchTo(String name) throws Exception {
        Assert.assertFalse(name.isEmpty(), "❌ User missing in input_UserRights.xlsx");
        user = "";
        navigations.goToUserRights();
        new UserRightsPage(driver).switchUser(name);
        String body = bodyText();
        Assert.assertFalse(body.contains("Unauthorised Access"), "❌ UAT refused the switch to " + name + ": Unauthorised Access");
        driver.get(BASE + "account_statement");
        Thread.sleep(1500);
        Assert.assertTrue(bodyText().contains(name), "❌ The page is not opened as " + name);
        user = name;
    }

    // Every link of the top menu: the page builds it from window.menuData
    @SuppressWarnings("unchecked")
    private List<String> menuUrls() {
        List<String> urls = (List<String>) ((JavascriptExecutor) driver).executeScript(
                "var out=[]; var walk=function(o){ if(typeof o==='string'){ out.push(o.split('/').pop().split('?')[0]); }"
                        + " else if(o&&typeof o==='object'){ Object.keys(o).forEach(function(k){walk(o[k]);}); } }; walk(window.menuData);"
                        + " return out;");
        Assert.assertTrue(urls.contains("account_statement"), "❌ The menu was not read");
        return urls;
    }

    private String bodyText() {
        return String.valueOf(((JavascriptExecutor) driver).executeScript("return document.body.innerText;"));
    }
}
