package testScripts.SupportTests.Payout;

import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriverException;
import org.testng.Assert;
import org.testng.SkipException;
import org.testng.annotations.BeforeClass;
import org.testng.annotations.BeforeMethod;
import pages.Navigations;
import pages.Settings.SystemLogs.UserRightsPage;
import utils.BaseTest;

// ═══════════════════════════════════════════════════════════════
// Shared setup of the Support → Payout tests: login as Rakesh → check on User Rights that the Payout user has the screen's
// right → switch to that user (input_UserRights.xlsx, Aijaz Ahmed EP-14305) → check the page header really shows them.
// UAT answers "Unauthorised Access" when a switch is refused and silently stays on Rakesh, so the header check is needed.
// ═══════════════════════════════════════════════════════════════
public abstract class PayoutBaseTest extends BaseTest {

    protected static final String PAYOUT_USER_ID = System.getProperty("payoutUserId", "4305");
    protected Navigations navigations;
    private boolean switched;

    /** Key of the screen in input_UserRights.xlsx */
    protected abstract String screenKey();

    /** Right that controls the screen */
    protected abstract String right();

    /** Opens the screen and creates its page object */
    protected abstract void open() throws Exception;

    @BeforeClass(alwaysRun = true)
    public void setUpPayoutUser() throws Exception {
        switched = false;
        navigations = new Navigations(driver);
        acknowledgePolicyNotificationIfPresent();
        closeNotificationDropdownIfOpen();
        String user = getUserForScreen(screenKey());
        Assert.assertFalse(user.isEmpty(), "❌ No user for " + screenKey() + " in input_UserRights.xlsx");
        UserRightsPage rights = new UserRightsPage(driver);
        Assert.assertTrue(rights.hasRight(PAYOUT_USER_ID, right()), "❌ " + user + " does not have the right " + right());
        rights.switchUser(user);
        String result = bodyText();
        Assert.assertFalse(result.contains("Unauthorised Access"), "❌ UAT refused the switch to " + user + ": Unauthorised Access");
        switched = true;
    }

    @BeforeMethod(alwaysRun = true)
    public void openScreen() throws Exception {
        if (!switched) throw new SkipException("The user switch failed in setup — see the setup error");
        for (int attempt = 1; ; attempt++) {
            try {
                driver.getTitle();
                dismissAlertIfPresent();
                open();
                break;
            } catch (WebDriverException e) {
                if (attempt > 2) throw e;
                System.out.println("⚠ Browser session lost (" + e.getClass().getSimpleName() + ") — relaunching");
                try { driver.quit(); } catch (Exception ignored) { }
                openBrowser("chrome");
                setUpPayoutUser();
            }
        }
        String user = getUserForScreen(screenKey());
        Assert.assertTrue(bodyText().contains(user), "❌ The page is not opened as " + user);
    }

    private String bodyText() {
        return String.valueOf(((JavascriptExecutor) driver).executeScript("return document.body.innerText;"));
    }
}
