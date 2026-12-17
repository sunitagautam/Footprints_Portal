package pages.Support.FinancialReports;

import org.openqa.selenium.By;
import org.openqa.selenium.JavascriptExecutor;
import org.openqa.selenium.WebDriver;
import org.openqa.selenium.WebElement;
import org.openqa.selenium.support.FindBy;
import org.openqa.selenium.support.PageFactory;
import org.openqa.selenium.support.ui.ExpectedConditions;
import org.openqa.selenium.support.ui.Select;
import org.openqa.selenium.support.ui.WebDriverWait;
import utils.IAutoConstant;

import java.time.Duration;
import java.util.List;

public class AccountStatementPage {

    WebDriver driver;
    WebDriverWait wait;

    // ═══════════════════════════════════════════════
    // GENERATE REPORT FORM
    // ═══════════════════════════════════════════════
    @FindBy(id = "frm_child_id")
    private WebElement admissionIdInput;

    @FindBy(xpath = "//select[@name='month_from']")
    private WebElement fromMonthSelect;

    @FindBy(xpath = "//select[@name='month_to']")
    private WebElement toMonthSelect;

    @FindBy(name = "statement_bnt")
    private WebElement generateBtn;

    // ═══════════════════════════════════════════════
    // DEFAULT MESSAGE — before generate
    // ═══════════════════════════════════════════════
    @FindBy(xpath = "//*[contains(text(),'Account statement not retrieved')]")
    private WebElement noDataMessage;

    // ═══════════════════════════════════════════════
    // PDF DOWNLOAD — id="download_statement"
    // ═══════════════════════════════════════════════
    @FindBy(id = "download_statement")
    private WebElement pdfDownloadIcon;

    // ═══════════════════════════════════════════════
    // ACCOUNT SUMMARY
    // ═══════════════════════════════════════════════
    @FindBy(id = "account_balance")
    private WebElement accountBalanceSpan;

    @FindBy(id = "credit_balance")
    private WebElement creditBalanceSpan;

    // ═══════════════════════════════════════════════
    // CHILD NAME LINK (appears after generate)
    // ═══════════════════════════════════════════════
    // Redesign (2026-11-19): the name link is the legend's pop_child_info?& anchor
    @FindBy(xpath = "//legend//a[@title='Child Information' and starts-with(@href,'pop_child_info?&')]")
    private WebElement childNameLink;

    // ═══════════════════════════════════════════════
    // ACTION LINKS — span text is mixed-case inside anchor
    // ═══════════════════════════════════════════════
    // Redesign (2026-11-19): action icons have no <span>; locate by href
    @FindBy(xpath = "//legend//a[starts-with(@href,'add_onetime_charge')]")
    private WebElement addChargesLink;

    @FindBy(xpath = "//legend//a[starts-with(@href,'pop_plan_view')]")
    private WebElement childPlanLink;

    @FindBy(xpath = "//legend//a[starts-with(@href,'pop_center_plan_view')]")
    private WebElement centerPlanLink;

    @FindBy(xpath = "//legend//a[starts-with(@href,'pop_add_notes')]")
    private WebElement diaryNotesLink;

    @FindBy(xpath = "//legend//a[starts-with(@href,'pop_history_view')]")
    private WebElement childHistoryLink;

    @FindBy(xpath = "//legend//a[starts-with(@href,'pop_child_info?pop=yes')]")
    private WebElement childInfoLink;

    @FindBy(xpath = "//legend//a[starts-with(@href,'pop_child_services')]")
    private WebElement serviceRequestLink;

    @FindBy(xpath = "//legend//a[contains(@href,'customer-portal.php')]")
    private WebElement customerPortalLink;

    @FindBy(xpath = "//legend//a[starts-with(@href,'recent_update_details')]")
    private WebElement customerRequestLink;

    // ═══════════════════════════════════════════════
    // MIGRATION BUTTONS (all-caps anchor text)
    // ═══════════════════════════════════════════════
    // Labels are CSS-uppercased and inconsistently cased in the DOM ("Regular To" / "Corporate to"), so compare upper-cased
    @FindBy(xpath = "//a[contains(@href,'migrateAdmissionRegularCorporate') and contains(translate(normalize-space(.),'abcdefghijklmnopqrstuvwxyz','ABCDEFGHIJKLMNOPQRSTUVWXYZ'),'FROM REGULAR TO CORPORATE')]")
    private WebElement migrateRegularToCorporateBtn;

    @FindBy(xpath = "//a[contains(@href,'migrateAdmissionRegularCorporate') and contains(translate(normalize-space(.),'abcdefghijklmnopqrstuvwxyz','ABCDEFGHIJKLMNOPQRSTUVWXYZ'),'FROM CORPORATE TO REGULAR')]")
    private WebElement migrateCorporateToRegularBtn;

    @FindBy(xpath = "//legend//a[starts-with(@href,'copay_billing_update')]")
    private WebElement coPayChildPlanUpdateBtn;

    @FindBy(xpath = "//a[contains(.,'RECTIFY BRANCH')" +
            " or contains(.,'Rectify Branch')]")
    private WebElement rectifyBranchBtn;

    // ═══════════════════════════════════════════════
    // ADD CHARGES MODAL  (reuses OneTimeChargesPage elements)
    // ═══════════════════════════════════════════════
    @FindBy(id = "charge_type")
    private WebElement chargeTypeDropdown;

    @FindBy(id = "apply_charge")
    private WebElement submitFormBtn;

    @FindBy(id = "submit_apply_charge")
    private WebElement confirmSubmitBtn;

    // ═══════════════════════════════════════════════
    // CHILD PLAN MODAL   — id="popdown-dialog"
    // ═══════════════════════════════════════════════
    @FindBy(id = "selected_effective_date")
    private WebElement yearDropdown;

    @FindBy(xpath = "//*[@id='frm_apply_fee_card']//div[3]//div//input")
    private WebElement feeCardCheckBtn;

    @FindBy(xpath = "//*[@id='frm_apply_fee_card']//div[4]//div//input")
    private WebElement updateFeeCardBtn;

    // ═══════════════════════════════════════════════
    // SHARED MODAL CLOSE — id="popdown-dialog"
    // ═══════════════════════════════════════════════
    // Redesign (2026-11-19): popups have only the header close icon (button.close)
    @FindBy(css = "#popdown-dialog .close-popdown, #popdown-dialog button.close")
    private WebElement popdownCloseBtn;

    // ═══════════════════════════════════════════════
    // DIARY NOTES MODAL
    // ═══════════════════════════════════════════════
    @FindBy(id = "note_text")
    private WebElement diaryCommentInput;

    @FindBy(id = "add_notes_button")
    private WebElement diarySubmitBtn;

    @FindBy(xpath = "//*[contains(text(),'No Comments Yet')]")
    private WebElement noCommentsYetMsg;

    // ═══════════════════════════════════════════════
    // CHILD HISTORY MODAL
    // ═══════════════════════════════════════════════
    @FindBy(xpath = "//div[@class='modal-body text-left']" +
            "//div[@class='pre-scrollable']//p")
    private List<WebElement> historyParagraphs;

    // ═══════════════════════════════════════════════
    // CHILD INFO MODAL — TABS
    // ═══════════════════════════════════════════════
    @FindBy(xpath = "//a[contains(.,'Basic Information')]" +
            " | //li[contains(.,'Basic Information')]//a")
    private WebElement basicInfoTab;

    @FindBy(xpath = "//a[contains(.,'Home Address')]" +
            " | //li[contains(.,'Home Address')]//a")
    private WebElement homeAddressTab;

    @FindBy(xpath = "//a[contains(.,'Billing Information')]" +
            " | //li[contains(.,'Billing Information')]//a")
    private WebElement billingInfoTab;

    @FindBy(xpath = "//a[contains(.,'Admission Payment')]" +
            " | //li[contains(.,'Admission Payment')]//a")
    private WebElement admissionPaymentTab;

    // ═══════════════════════════════════════════════
    // SERVICE REQUEST MODAL
    // ═══════════════════════════════════════════════
    @FindBy(xpath = "//select[@id='send_request' or @id='service_type'" +
            " or @name='service_type'" +
            " or @id='request_type']")
    private WebElement serviceTypeDropdown;

    // ═══════════════════════════════════════════════
    // TOAST / SUCCESS MESSAGE
    // ═══════════════════════════════════════════════
    @FindBy(xpath = "//*[contains(@class,'alert-success')" +
            " or contains(@class,'toast')" +
            " or contains(@id,'toast')]")
    private WebElement toastMessage;
    // ═══════════════════════════════════════════════
    // CANCEL REGISTRATION
    // Confirmed live via screenshots (2026-09-09):
    // Button: <a class="popdown_xl_large btn btn-xs text-muted has-text
    //   reg-padding" href="cancel_registration?pop=yes&child_id=<id>">
    //   <span class="btn btn-xs btn-danger">Cancel Registration</span></a>
    // Opens an AJAX modal titled "Cancel Registration" with a pre-filled
    // Child ID field + Reason textarea (placeholder "Enter your comments
    // here") + a "Cancel Registration" submit button. Submitting fires a
    // NATIVE confirm() — "Are you sure you want to cancel registration?"
    // — then shows an inline green success banner "Cancelling
    // Registration Processed" in the same modal. After the page reflects
    // the change: child status label becomes "(ATTRITION)", the button
    // is replaced by "REFUND WELCOME KIT", a "Billing Cancel Date : <date>"
    // line appears under both subscription panels, and at least one
    // ledger row gains "(Voided on <date>)".
    // Field/modal locators below are first-pass, built from screenshots
    // only (not yet confirmed against live DOM) — refine on first live
    // run, same as every other feature in this project.
    // ═══════════════════════════════════════════════
    @FindBy(xpath = "//a[contains(@href,'cancel_registration')]")
    private WebElement cancelRegistrationLink;
    @FindBy(id = "cancel_reason")
    private WebElement cancelRegistrationReasonInput;
    @FindBy(id = "cancel_registration")
    private WebElement cancelRegistrationSubmitBtn;
    @FindBy(xpath = "//*[contains(normalize-space(.),'Cancelling Registration Processed')]")
    private WebElement cancelRegistrationSuccessBanner;
    @FindBy(xpath = "//a[starts-with(@href,'pop_move_2_pool')]" +
            " | //a[translate(normalize-space(.),'abcdefghijklmnopqrstuvwxyz','ABCDEFGHIJKLMNOPQRSTUVWXYZ')='REFUND WELCOME KIT']")
    private WebElement refundWelcomeKitBtn;
    // ═══════════════════════════════════════════════
    // RECTIFY BRANCH SELECTION (SC_010_TC_001 to SC_010_TC_019)
    // Confirmed live (2026-09-23) via user-supplied screenshots + DOM:
    // Button: <a class="popdown_medium btn text-muted has-text bg-violet-400
    //   btn-rectify-branch" href="pop_rectify_branch?pop=yes&child_id=<id>"
    //   title="">Rectify Branch Selection</a> — a popdown_medium modal
    // (distinct size class from Cancel Registration's popdown_xl_large).
    // Hover tooltip (not automated — cosmetic) shows Admission Date /
    // Joining Date / note: "You can rectify branch upto 3 days from
    // joining date, after that this option will be disabled."
    //
    // Modal: form#frm-rectify-center, close button button.close-popdown,
    // "Shift To*" center dropdown (select#new_center, grouped by city
    // optgroups, values are center ids), "Joining Date*" pickadate.js
    // field (input#new_joining, popup root #new_joining_root) whose
    // year/month <select>s AND both nav arrows are all disabled —
    // confirms only one month is ever shown (the ~7-day valid window
    // from the current joining date), so no month navigation is needed,
    // just a direct day-cell click — same pattern as Extended Daycare's
    // Early Resume widget fix (raw JS value-injection has repeatedly
    // corrupted this widget family's internal state elsewhere in this
    // project — e.g. Withdraw Child's attrition_date — so the real
    // widget is always driven directly, never injected).
    // Submit: button#submit_request — fires a NATIVE confirm():
    // "Do you want to change center?" (Cancel/OK).
    // On OK, an inline success banner appears in the modal:
    // <div class="alert alert-success msg-branch-rectify">Requests for
    // branch corrections were successfully processed! New child ID
    // #<new_id> was created by the system.</div> (confirmed live exact
    // markup — starts display:none, shown after success).
    // After closing, Account Statement legend gains "TRANSFER CASE TO
    // #<new_id>" (red) — note this is the "TO" wording, distinct from
    // Admission Migration's own "TRANSFER CASE FROM #<id>" pattern
    // (getTransferCaseBannerText(), which lives in a different page
    // object, AdmissionMigrationRequest.java, for the NEW child side) —
    // old child status flips to "(ATTRITION)" (reuse
    // isChildStatusAttrition()), "Billing Cancel Date" appears under
    // Monthly Subscription (reuse getBillingCancelDateText()), and any
    // due invoices get voided (reuse getVoidedInvoiceReferences()).
    // ═══════════════════════════════════════════════
    @FindBy(xpath = "//a[contains(@class,'btn-rectify-branch')]")
    private WebElement rectifyBranchLink;
    @FindBy(id = "new_center")
    private WebElement rectifyShiftToSelect;
    @FindBy(id = "new_joining")
    private WebElement rectifyJoiningDateInput;
    @FindBy(id = "submit_request")
    private WebElement rectifySubmitBtn;
    @FindBy(className = "msg-branch-rectify")
    private WebElement rectifyBranchSuccessBanner;

    // ═══════════════════════════════════════════════
    // CONSTRUCTOR
    // ═══════════════════════════════════════════════
    public AccountStatementPage(WebDriver driver) {
        this.driver = driver;
        this.wait = new WebDriverWait(driver,
                Duration.ofSeconds(IAutoConstant.EXPLICIT_WAIT));
        PageFactory.initElements(driver, this);
    }

    // ═══════════════════════════════════════════════
    // IS PAGE LOADED
    // ═══════════════════════════════════════════════
    public boolean isPageLoaded() {
        try {
            wait.until(ExpectedConditions.visibilityOf(admissionIdInput));
            System.out.println("✅ Account Statement page loaded");
            return true;
        } catch (Exception e) {
            System.out.println("❌ Page not loaded: " + e.getMessage());
            return false;
        }
    }

    // ═══════════════════════════════════════════════
    // DEFAULT MESSAGE VISIBLE
    // ═══════════════════════════════════════════════
    public boolean isDefaultMessageVisible() {
        try {
            return noDataMessage.isDisplayed();
        } catch (Exception e) {
            return false;
        }
    }

    // ═══════════════════════════════════════════════
    // ENTER ADMISSION ID
    // ✅ id="frm_child_id"  type="number"
    // ═══════════════════════════════════════════════
    public void enterAdmissionId(String admissionId)
            throws InterruptedException {
        wait.until(ExpectedConditions.visibilityOf(admissionIdInput));
        admissionIdInput.clear();
        admissionIdInput.sendKeys(admissionId);
        System.out.println("✅ Admission ID entered: " + admissionId);
        Thread.sleep(300);
    }

    // ═══════════════════════════════════════════════
    // SELECT FROM MONTH  — SELECT name="month_from"
    // ═══════════════════════════════════════════════
    public void selectFromMonth(String monthYear)
            throws InterruptedException {
        wait.until(ExpectedConditions.visibilityOf(fromMonthSelect));
        new Select(fromMonthSelect).selectByVisibleText(monthYear);
        System.out.println("✅ From Month: " + monthYear);
        Thread.sleep(300);
    }

    // ═══════════════════════════════════════════════
    // SELECT TO MONTH  — SELECT name="month_to"
    // ═══════════════════════════════════════════════
    public void selectToMonth(String monthYear)
            throws InterruptedException {
        wait.until(ExpectedConditions.visibilityOf(toMonthSelect));
        new Select(toMonthSelect).selectByVisibleText(monthYear);
        System.out.println("✅ To Month: " + monthYear);
        Thread.sleep(300);
    }

    // ═══════════════════════════════════════════════
    // SELECT FIRST AVAILABLE OPTION FROM DROPDOWN
    // Picks the first non-empty option (index 0 or 1)
    // ═══════════════════════════════════════════════
    private void selectFirstOption(WebElement selectEl, String label)
            throws InterruptedException {
        wait.until(ExpectedConditions.visibilityOf(selectEl));
        Select sel = new Select(selectEl);
        List<WebElement> options = sel.getOptions();
        for (WebElement opt : options) {
            String text = opt.getText().trim();
            // Skip blank placeholders like "--Select--", "-- Select --"
            if (!text.isEmpty() && !text.startsWith("-")) {
                sel.selectByVisibleText(text);
                System.out.println("✅ " + label + ": " + text);
                break;
            }
        }
        Thread.sleep(300);
    }

    // ═══════════════════════════════════════════════
    // CLICK GENERATE  — input name="statement_bnt"
    // ═══════════════════════════════════════════════
    public void clickGenerate() throws InterruptedException {
        wait.until(ExpectedConditions.elementToBeClickable(generateBtn));
        ((JavascriptExecutor) driver)
                .executeScript("arguments[0].click();", generateBtn);
        System.out.println("▶ Generate clicked");
        Thread.sleep(2500);
    }

    // ═══════════════════════════════════════════════
    // GENERATE — selects top month from both dropdowns
    // ═══════════════════════════════════════════════
    public void generateAccountStatement(String admissionId)
            throws InterruptedException {
        enterAdmissionId(admissionId);
        selectFirstOption(fromMonthSelect, "From Month");
        selectFirstOption(toMonthSelect, "To Month");
        clickGenerate();
    }

    // ═══════════════════════════════════════════════
    // GENERATE — with explicit month range
    // ═══════════════════════════════════════════════
    public void generateAccountStatement(String admissionId,
                                         String fromMonth, String toMonth)
            throws InterruptedException {
        enterAdmissionId(admissionId);
        selectFromMonth(fromMonth);
        selectToMonth(toMonth);
        clickGenerate();
    }

    // ═══════════════════════════════════════════════
    // GENERATE — all months. From = the oldest option, To left at
    // --Select-- (= till date); the server starts the range at the
    // child's joining month. Needed when invoices are dated in a
    // later month than the first option (e.g. upfront Jan invoices).
    // ═══════════════════════════════════════════════
    public void generateAccountStatementAllMonths(String admissionId)
            throws InterruptedException {
        enterAdmissionId(admissionId);
        wait.until(ExpectedConditions.visibilityOf(fromMonthSelect));
        Select from = new Select(fromMonthSelect);
        from.selectByIndex(from.getOptions().size() - 1);
        new Select(toMonthSelect).selectByIndex(0);
        System.out.println("✅ Month range: all months (From "
                + from.getFirstSelectedOption().getText() + " to till date)");
        clickGenerate();
    }

    // ═══════════════════════════════════════════════
    // IS ACCOUNT SUMMARY VISIBLE (after generate)
    // ═══════════════════════════════════════════════
    public boolean isAccountSummaryVisible() {
        try {
            new WebDriverWait(driver, Duration.ofSeconds(10))
                    .until(ExpectedConditions.visibilityOf(accountBalanceSpan));
            return true;
        } catch (Exception e) {
            try {
                return driver.findElement(By.id("lead_data")).isDisplayed();
            } catch (Exception e2) {
                return false;
            }
        }
    }

    // ═══════════════════════════════════════════════
    // MIGRATION BUTTON VISIBILITY CHECKS
    // ═══════════════════════════════════════════════
    public boolean isMigrateRegularToCorporateVisible() {
        try {
            return migrateRegularToCorporateBtn.isDisplayed();
        } catch (Exception e) {
            return false;
        }
    }

    public boolean isMigrateCorporateToRegularVisible() {
        try {
            return migrateCorporateToRegularBtn.isDisplayed();
        } catch (Exception e) {
            return false;
        }
    }

    public boolean isCoPayChildPlanUpdateVisible() {
        try {
            return coPayChildPlanUpdateBtn.isDisplayed();
        } catch (Exception e) {
            return false;
        }
    }

    public boolean isRectifyBranchBtnVisible() {
        try {
            new WebDriverWait(driver,
                    Duration.ofSeconds(IAutoConstant.SHORT_WAIT))
                    .until(ExpectedConditions.visibilityOf(rectifyBranchBtn));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    // ═══════════════════════════════════════════════
    // CLICK PDF DOWNLOAD — id="download_statement"
    // ═══════════════════════════════════════════════
    public void clickPdfDownload() throws InterruptedException {
        wait.until(ExpectedConditions.elementToBeClickable(pdfDownloadIcon));
        ((JavascriptExecutor) driver)
                .executeScript("arguments[0].click();", pdfDownloadIcon);
        System.out.println("▶ PDF Download clicked");
        Thread.sleep(1500);
    }

    // ═══════════════════════════════════════════════
    // GET TOAST / SUCCESS MESSAGE
    // ═══════════════════════════════════════════════
    public String getToastMessage() {
        try {
            WebElement toast = new WebDriverWait(driver, Duration.ofSeconds(10))
                    .until(ExpectedConditions.visibilityOf(toastMessage));
            String msg = toast.getText().trim();
            System.out.println("✅ Toast: " + msg);
            return msg;
        } catch (Exception e) {
            System.out.println("⚠ Toast not found");
            return "";
        }
    }

    // ═══════════════════════════════════════════════
    // ACCEPT CONFIRMATION ALERT
    // ═══════════════════════════════════════════════
    public void acceptConfirmationAlert() throws InterruptedException {
        try {
            new WebDriverWait(driver, Duration.ofSeconds(5))
                    .until(ExpectedConditions.alertIsPresent());
            driver.switchTo().alert().accept();
            System.out.println("✅ Alert accepted");
            Thread.sleep(1000);
        } catch (Exception e) {
            System.out.println("⚠ No alert: " + e.getMessage());
        }
    }

    // ═══════════════════════════════════════════════
    // SHARED POPDOWN CLOSE
    // ═══════════════════════════════════════════════
    public void closePopdown() throws InterruptedException {
        try {
            wait.until(ExpectedConditions
                    .elementToBeClickable(popdownCloseBtn));
            ((JavascriptExecutor) driver)
                    .executeScript("arguments[0].click();", popdownCloseBtn);
            System.out.println("✅ Popdown closed");
            Thread.sleep(500);
        } catch (Exception e) {
            closeModalByJs();
        }
    }

    // ═══════════════════════════════════════════════
    // ADD CHARGES
    // ═══════════════════════════════════════════════
    public void clickAddCharges() throws InterruptedException {
        wait.until(ExpectedConditions.elementToBeClickable(addChargesLink));
        ((JavascriptExecutor) driver)
                .executeScript("arguments[0].click();", addChargesLink);
        System.out.println("▶ Add Charges clicked");
        Thread.sleep(1000);
    }

    public boolean isAddChargesModalVisible() {
        try {
            new WebDriverWait(driver, Duration.ofSeconds(10))
                    .until(ExpectedConditions.visibilityOf(chargeTypeDropdown));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    // ═══════════════════════════════════════════════
    // CHILD PLAN MODAL
    // ═══════════════════════════════════════════════
    public void clickChildPlan() throws InterruptedException {
        wait.until(ExpectedConditions.elementToBeClickable(childPlanLink));
        ((JavascriptExecutor) driver)
                .executeScript("arguments[0].click();", childPlanLink);
        System.out.println("▶ Child Plan clicked");
        Thread.sleep(1000);
    }

    public boolean isChildPlanModalVisible() {
        try {
            new WebDriverWait(driver, Duration.ofSeconds(10))
                    .until(d -> getPopupTitle().contains("Child Admission Plan"));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public void selectChildPlanYear(String year) throws InterruptedException {
        wait.until(ExpectedConditions.visibilityOf(yearDropdown));
        new Select(yearDropdown).selectByVisibleText(year);
        System.out.println("✅ Year selected: " + year);
        Thread.sleep(500);
    }

    public void clickUpdateFeeCard() throws InterruptedException {
        wait.until(ExpectedConditions.elementToBeClickable(updateFeeCardBtn));
        ((JavascriptExecutor) driver)
                .executeScript("arguments[0].click();", updateFeeCardBtn);
        System.out.println("▶ Update Fee Card clicked");
        Thread.sleep(1000);
    }

    public void clickChildPlanUpdate() throws InterruptedException {
        clickUpdateFeeCard();
    }

    public void closeChildPlanModal() throws InterruptedException {
        closePopdown();
    }

    // ═══════════════════════════════════════════════
    // CENTER PLAN MODAL
    // ═══════════════════════════════════════════════
    public void clickCenterPlan() throws InterruptedException {
        wait.until(ExpectedConditions.elementToBeClickable(centerPlanLink));
        ((JavascriptExecutor) driver)
                .executeScript("arguments[0].click();", centerPlanLink);
        System.out.println("▶ Center Plan clicked");
        Thread.sleep(1000);
    }

    public boolean isCenterPlanModalVisible() {
        try {
            new WebDriverWait(driver, Duration.ofSeconds(10))
                    .until(d -> getPopupTitle().contains("Center Fee Plan"));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public void closeCenterPlanModal() throws InterruptedException {
        closePopdown();
    }

    // ═══════════════════════════════════════════════
    // CENTER PLAN — HALF DAY FEE (SHORT TERM / V2)
    // Confirmed DOM (Center Fee Plan popup table):
    // <tr><td>Half Day</td><td class="amt">V1 amount</td><td class="amt">V2 amount</td></tr>
    // Columns are positional: td[1]=Program label, td[2]=Long Term Fee (V1),
    // td[3]=Short Term Fee (V2) — this is the value used for the Extended
    // Daycare per-day pricing formula.
    // ═══════════════════════════════════════════════
    public double getHalfDayFeeV2FromCenterPlan() {
        try {
            WebElement cell = driver.findElement(By.xpath(
                    "//tr[td[1][normalize-space(.)='Half Day']]/td[3]"));
            String cleaned = cell.getText().replace("₹", "").replace(",", "").trim();
            double amount = Double.parseDouble(cleaned);
            System.out.println("✅ Half Day fee V2 (Center Plan): " + amount);
            return amount;
        } catch (Exception e) {
            System.out.println("⚠ getHalfDayFeeV2FromCenterPlan: " + e.getMessage());
        }
        return -1;
    }

    // ═══════════════════════════════════════════════
    // DIARY NOTES MODAL  — id="note_text", "add_notes_button"
    // ═══════════════════════════════════════════════
    public void clickDiaryNotes() throws InterruptedException {
        wait.until(ExpectedConditions.elementToBeClickable(diaryNotesLink));
        ((JavascriptExecutor) driver)
                .executeScript("arguments[0].click();", diaryNotesLink);
        System.out.println("▶ Diary Notes clicked");
        Thread.sleep(1000);
    }

    public boolean isDiaryNotesModalVisible() {
        try {
            new WebDriverWait(driver, Duration.ofSeconds(10))
                    .until(ExpectedConditions.visibilityOf(diaryCommentInput));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public boolean isNoCommentsYetVisible() {
        try {
            return noCommentsYetMsg.isDisplayed();
        } catch (Exception e) {
            return false;
        }
    }

    public void enterDiaryComment(String comment) throws InterruptedException {
        wait.until(ExpectedConditions.visibilityOf(diaryCommentInput));
        diaryCommentInput.clear();
        diaryCommentInput.sendKeys(comment);
        System.out.println("✅ Diary comment entered");
        Thread.sleep(300);
    }

    public void clickDiarySubmit() throws InterruptedException {
        wait.until(ExpectedConditions.elementToBeClickable(diarySubmitBtn));
        ((JavascriptExecutor) driver)
                .executeScript("arguments[0].click();", diarySubmitBtn);
        System.out.println("▶ Diary Submit clicked");
        Thread.sleep(1000);
    }

    public void closeDiaryNotesModal() throws InterruptedException {
        closePopdown();
    }

    // ═══════════════════════════════════════════════
    // CHILD HISTORY MODAL
    // ═══════════════════════════════════════════════
    public void clickChildHistory() throws InterruptedException {
        wait.until(ExpectedConditions.elementToBeClickable(childHistoryLink));
        ((JavascriptExecutor) driver)
                .executeScript("arguments[0].click();", childHistoryLink);
        System.out.println("▶ Child History clicked");
        Thread.sleep(1000);
    }

    public boolean isChildHistoryModalVisible() {
        try {
            new WebDriverWait(driver, Duration.ofSeconds(10))
                    .until(d -> getPopupTitle().contains("Child Updates History"));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public List<WebElement> getHistoryParagraphs() {
        return historyParagraphs;
    }

    /**
     * Additive fallback for getHistoryParagraphs() — confirmed live
     * (2026-09-22) that the Child History modal has been redesigned into a
     * card-based "Child Updates History (N) / Backend Requests (N)" tabbed
     * layout that no longer matches historyParagraphs' original
     * modal-body/pre-scrollable/p locator (which now finds 0 elements even
     * when entries are clearly visible). Dumps the whole visible modal's
     * text instead, for substring/regex matching — same fallback pattern
     * already used elsewhere in this file (getBillingCancelDateText(),
     * getTransferCaseBannerText()) after narrow element-based locators
     * proved fragile against real app markup.
     */
    public String getChildHistoryFullText() {
        try {
            WebElement modal = driver.findElement(By.xpath(
                    "//*[contains(@class,'modal') and .//*[contains(.,'Child Updates History')]]" +
                            " | //*[contains(.,'Child Updates History')]/ancestor::div[contains(@class,'modal')][1]"));
            String text = modal.getText();
            System.out.println("▶ Child History full text dump:\n" + text);
            return text;
        } catch (Exception e) {
            System.out.println("⚠ getChildHistoryFullText: " + e.getMessage());
            return "";
        }
    }

    /**
     * Waits (up to {@code timeoutSec}) for the Child History popup to contain {@code expected},
     * e.g. "Plan Migration Completed", and returns the popup text ("" if not found).
     */
    public String waitForChildHistoryText(String expected, int timeoutSec) throws InterruptedException {
        long end = System.currentTimeMillis() + timeoutSec * 1000L;
        String text = "";
        while (System.currentTimeMillis() < end) {
            // The redesigned popup's entries are not inside the element getChildHistoryFullText() matches
            // (its XPath hits ".modal-title"), so read the page text from the popup heading onward.
            String body = driver.findElement(By.tagName("body")).getText();
            int i = body.indexOf("Child Updates History");
            text = i < 0 ? "" : body.substring(i);
            if (text.contains(expected)) return text;
            Thread.sleep(1000);
        }
        return text;
    }

    public void closeChildHistoryModal() throws InterruptedException {
        closePopdown();
    }

    // ═══════════════════════════════════════════════
    // CHILD INFO MODAL
    // ═══════════════════════════════════════════════
    public void clickChildInfo() throws InterruptedException {
        wait.until(ExpectedConditions.elementToBeClickable(childInfoLink));
        ((JavascriptExecutor) driver)
                .executeScript("arguments[0].click();", childInfoLink);
        System.out.println("▶ Child Info clicked");
        Thread.sleep(1000);
    }

    public boolean isChildInfoModalVisible() {
        try {
            new WebDriverWait(driver, Duration.ofSeconds(10))
                    .until(ExpectedConditions.visibilityOf(basicInfoTab));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public void clickBasicInfoTab() throws InterruptedException {
        wait.until(ExpectedConditions.elementToBeClickable(basicInfoTab));
        ((JavascriptExecutor) driver)
                .executeScript("arguments[0].click();", basicInfoTab);
        System.out.println("▶ Basic Info tab clicked");
        Thread.sleep(500);
    }

    public void clickHomeAddressTab() throws InterruptedException {
        wait.until(ExpectedConditions.elementToBeClickable(homeAddressTab));
        ((JavascriptExecutor) driver)
                .executeScript("arguments[0].click();", homeAddressTab);
        System.out.println("▶ Home Address tab clicked");
        Thread.sleep(500);
    }

    public void clickBillingInfoTab() throws InterruptedException {
        wait.until(ExpectedConditions.elementToBeClickable(billingInfoTab));
        ((JavascriptExecutor) driver)
                .executeScript("arguments[0].click();", billingInfoTab);
        System.out.println("▶ Billing Info tab clicked");
        Thread.sleep(500);
    }

    public void clickAdmissionPaymentTab() throws InterruptedException {
        wait.until(ExpectedConditions.elementToBeClickable(admissionPaymentTab));
        ((JavascriptExecutor) driver)
                .executeScript("arguments[0].click();", admissionPaymentTab);
        System.out.println("▶ Admission Payment tab clicked");
        Thread.sleep(500);
    }

    public void closeChildInfoModal() throws InterruptedException {
        closePopdown();
    }

    // ═══════════════════════════════════════════════
    // SERVICE REQUEST MODAL
    // ═══════════════════════════════════════════════
    public void clickServiceRequest() throws InterruptedException {
        wait.until(ExpectedConditions.elementToBeClickable(serviceRequestLink));
        ((JavascriptExecutor) driver)
                .executeScript("arguments[0].click();", serviceRequestLink);
        System.out.println("▶ Service Request clicked");
        Thread.sleep(1000);
    }

    public boolean isServiceRequestModalVisible() {
        try {
            new WebDriverWait(driver, Duration.ofSeconds(10))
                    .until(ExpectedConditions.visibilityOf(serviceTypeDropdown));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public void selectServiceType(String serviceType)
            throws InterruptedException {
        wait.until(ExpectedConditions.visibilityOf(serviceTypeDropdown));
        new Select(serviceTypeDropdown).selectByVisibleText(serviceType);
        System.out.println("✅ Service Type: " + serviceType);
        Thread.sleep(500);
    }

    // ═══════════════════════════════════════════════
    // CUSTOMER REQUEST
    // ═══════════════════════════════════════════════
    public void clickCustomerRequest() throws InterruptedException {
        wait.until(ExpectedConditions.elementToBeClickable(customerRequestLink));
        ((JavascriptExecutor) driver)
                .executeScript("arguments[0].click();", customerRequestLink);
        System.out.println("▶ Customer Request clicked");
        Thread.sleep(1500);
    }

    // ═══════════════════════════════════════════════
    // CUSTOMER PORTAL
    // ═══════════════════════════════════════════════
    public void clickCustomerPortal() throws InterruptedException {
        wait.until(ExpectedConditions.elementToBeClickable(customerPortalLink));
        ((JavascriptExecutor) driver)
                .executeScript("arguments[0].click();", customerPortalLink);
        System.out.println("▶ Customer Portal clicked");
        Thread.sleep(1500);
    }

    // ═══════════════════════════════════════════════
    // RECTIFY BRANCH
    // ═══════════════════════════════════════════════
    public void clickRectifyBranch() throws InterruptedException {
        wait.until(ExpectedConditions.elementToBeClickable(rectifyBranchBtn));
        ((JavascriptExecutor) driver)
                .executeScript("arguments[0].click();", rectifyBranchBtn);
        System.out.println("▶ Rectify Branch clicked");
        Thread.sleep(1000);
    }

    public boolean isRectifyBranchModalVisible() {
        try {
            new WebDriverWait(driver, Duration.ofSeconds(10))
                    .until(ExpectedConditions.visibilityOf(popdownCloseBtn));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public void closeRectifyBranchModal() throws InterruptedException {
        closePopdown();
    }

    // ═══════════════════════════════════════════════
    // TAB / WINDOW HELPERS
    // ═══════════════════════════════════════════════
    public boolean isNewTabOpened(int originalTabCount) {
        return driver.getWindowHandles().size() > originalTabCount;
    }

    public String getCurrentUrl() {
        return driver.getCurrentUrl();
    }

    public void switchToNewTab() {
        String current = driver.getWindowHandle();
        for (String handle : driver.getWindowHandles()) {
            if (!handle.equals(current)) {
                driver.switchTo().window(handle);
                System.out.println("✅ Switched to: " + driver.getCurrentUrl());
                break;
            }
        }
    }

    public void closeNewTabAndReturn(String mainHandle) {
        try {
            driver.close();
            driver.switchTo().window(mainHandle);
            System.out.println("✅ Returned to main tab");
        } catch (Exception e) {
            System.out.println("⚠ Close tab: " + e.getMessage());
        }
    }

    // ═══════════════════════════════════════════════
    // MONTHLY SUBSCRIPTION — PLAN AMOUNT
    // Half-day/full-day plan fee varies by center, so tests must read the
    // actual displayed amount rather than assume a fixed value.
    // Confirmed DOM: <div class="col-md-12"><b>Plan Amount :</b>
    //   <i class="fa fa-inr"></i> 12999.00 (Monthly)</div>
    // The Monthly Subscription box renders before the Yearly Subscription
    // box, so the first matching div is the monthly one.
    // ═══════════════════════════════════════════════
    public double getMonthlyPlanAmount() {
        try {
            List<WebElement> planAmountDivs = driver.findElements(By.xpath(
                    "//div[contains(@class,'col-md-12')][b[contains(normalize-space(.),'Plan Amount')]]"));
            if (!planAmountDivs.isEmpty()) {
                String text = planAmountDivs.get(0).getText();
                java.util.regex.Matcher m = java.util.regex.Pattern.compile("([\\d,]+(?:\\.\\d+)?)").matcher(text);
                if (m.find()) {
                    double amount = Double.parseDouble(m.group(1).replace(",", ""));
                    System.out.println("✅ Monthly Plan Amount: " + amount);
                    return amount;
                }
            }
            System.out.println("⚠ getMonthlyPlanAmount: 'Plan Amount' div not found — falling back to text scan");

            // Fallback: scan visible page text between the subscription headers
            String bodyText = driver.findElement(By.tagName("body")).getText();
            int start = bodyText.indexOf("Monthly Subscription");
            if (start == -1) return -1;
            int end = bodyText.indexOf("Yearly Subscription", start);
            String section = end > start ? bodyText.substring(start, end) : bodyText.substring(start);

            java.util.regex.Matcher m2 = java.util.regex.Pattern.compile(
                    "Plan Amount\\s*:?\\s*[₹Rs.]*\\s*([\\d,]+(?:\\.\\d+)?)").matcher(section);
            if (m2.find()) {
                double amount = Double.parseDouble(m2.group(1).replace(",", ""));
                System.out.println("✅ Monthly Plan Amount (fallback): " + amount);
                return amount;
            }
            System.out.println("⚠ getMonthlyPlanAmount: 'Plan Amount' not found in Monthly Subscription section");
        } catch (Exception e) {
            System.out.println("⚠ getMonthlyPlanAmount: " + e.getMessage());
        }
        return -1;
    }

    // ═══════════════════════════════════════════════
    // EXTENDED DAYCARE — INVOICE LINE ITEMS
    // Rendered as sibling .row divs, always visible under the invoice
    // (no expand click needed): Daycare Fee, Preschool Fee, SGST, CGST,
    // Roundoff. Each row: .col-md-3 = label, .col-md-7 = booking comment,
    // .col-md-2 = amount (fa-inr icon glyph has no text content).
    // ═══════════════════════════════════════════════
    public boolean isExtendedDaycareInvoiceVisible() {
        try {
            return !driver.findElements(By.xpath(
                            "//div[contains(@class,'row')]"
                                    + "[.//div[contains(@class,'col-md-3')][normalize-space(.)='Daycare Fee']]"
                                    + "//div[contains(@class,'col-md-7')][contains(normalize-space(.),'Extended Daycare Charges')]"))
                    .isEmpty();
        } catch (Exception e) {
            return false;
        }
    }

    public java.util.Map<String, Double> getExtendedDaycareInvoiceLineItems() {
        java.util.Map<String, Double> items = new java.util.LinkedHashMap<>();
        try {
            WebElement daycareFeeRow = driver.findElement(By.xpath(
                    "//div[contains(@class,'row')]"
                            + "[.//div[contains(@class,'col-md-3')][normalize-space(.)='Daycare Fee']]"));
            WebElement container = daycareFeeRow.findElement(By.xpath(".."));
            List<WebElement> rows = container.findElements(By.xpath("./div[contains(@class,'row')]"));
            for (WebElement row : rows) {
                String label = row.findElement(By.cssSelector(".col-md-3")).getText().trim();
                String amtText = row.findElement(By.cssSelector(".col-md-2")).getText()
                        .replace(",", "").replace("₹", "").trim();
                items.put(label, Double.parseDouble(amtText));
            }
            System.out.println("✅ Extended Daycare invoice line items: " + items);
        } catch (Exception e) {
            System.out.println("⚠ getExtendedDaycareInvoiceLineItems: " + e.getMessage());
        }
        return items;
    }

    public double getExtendedDaycareInvoiceTotal() {
        return getExtendedDaycareInvoiceLineItems().values().stream()
                .mapToDouble(Double::doubleValue).sum();
    }

    // ═══════════════════════════════════════════════
    // TIME EXTENSION — ADDONS LINE
    // Confirmed DOM: <div class="col-md-12"><b>Addons :</b> Time Extension
    //   ( <i class="fa fa-inr"></i> 1500.00)</div>
    // Absent state shows "Addons : Not Available" instead.
    // ═══════════════════════════════════════════════
    public String getAddonsText() {
        try {
            WebElement el = driver.findElement(By.xpath(
                    "//div[contains(@class,'col-md-12')][b[contains(normalize-space(.),'Addons')]]"));
            String text = el.getText().trim();
            System.out.println("✅ Addons: " + text);
            return text;
        } catch (Exception e) {
            System.out.println("⚠ getAddonsText: " + e.getMessage());
            return "";
        }
    }

    public boolean isTimeExtensionAddonPresent() {
        return getAddonsText().toLowerCase().contains("time extension");
    }

    public boolean isTimeExtensionAddonAbsent() {
        String text = getAddonsText();
        return text.toLowerCase().contains("not available") || !text.toLowerCase().contains("time extension");
    }

    // ═══════════════════════════════════════════════
    // TIME EXTENSION — INVOICE LINE ITEMS
    // Same row structure as Extended Daycare (.col-md-3/7/2), but the booking
    // comment reads "Prorated Time Extension Charges - <Month>, <Year> (<N>
    // days)" instead of "Extended Daycare Charges". Confirmed DOM shows only
    // Daycare Fee/SGST/CGST rows (no separate Preschool Fee/Roundoff), but the
    // sibling-row scan below captures whatever rows are actually present.
    // ═══════════════════════════════════════════════
    public boolean isTimeExtensionInvoiceVisible() {
        try {
            return !driver.findElements(By.xpath(
                            "//div[contains(@class,'col-md-7')]"
                                    + "[contains(normalize-space(.),'Prorated Time Extension Charges')]"))
                    .isEmpty();
        } catch (Exception e) {
            return false;
        }
    }

    public java.util.Map<String, Double> getTimeExtensionInvoiceLineItems() {
        java.util.Map<String, Double> items = new java.util.LinkedHashMap<>();
        try {
            WebElement anchorComment = driver.findElement(By.xpath(
                    "//div[contains(@class,'col-md-7')]"
                            + "[contains(normalize-space(.),'Prorated Time Extension Charges')]"));
            WebElement anchorRow = anchorComment.findElement(By.xpath(".."));
            WebElement container = anchorRow.findElement(By.xpath(".."));
            List<WebElement> rows = container.findElements(By.xpath("./div[contains(@class,'row')]"));
            for (WebElement row : rows) {
                String label = row.findElement(By.cssSelector(".col-md-3")).getText().trim();
                String amtText = row.findElement(By.cssSelector(".col-md-2")).getText()
                        .replace(",", "").replace("₹", "").trim();
                items.put(label, Double.parseDouble(amtText));
            }
            System.out.println("✅ Time Extension invoice line items: " + items);
        } catch (Exception e) {
            System.out.println("⚠ getTimeExtensionInvoiceLineItems: " + e.getMessage());
        }
        return items;
    }

    public double getTimeExtensionInvoiceTotal() {
        return getTimeExtensionInvoiceLineItems().values().stream()
                .mapToDouble(Double::doubleValue).sum();
    }

    public boolean isCancelRegistrationButtonVisible() {
        try {
            return cancelRegistrationLink.isDisplayed();
        } catch (Exception e) {
            return false;
        }
    }

    public void clickCancelRegistration() throws InterruptedException {
        wait.until(ExpectedConditions.elementToBeClickable(cancelRegistrationLink));
        ((JavascriptExecutor) driver)
                .executeScript("arguments[0].click();", cancelRegistrationLink);
        System.out.println("▶ Cancel Registration clicked");
        Thread.sleep(1200);
    }

    public boolean isCancelRegistrationModalVisible() {
        try {
            new WebDriverWait(driver, Duration.ofSeconds(10))
                    .until(ExpectedConditions.visibilityOf(cancelRegistrationReasonInput));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    // ═══════════════════════════════════════════════
    // CANCEL REGISTRATION — DEFAULT VIEW (SC_011_TC_002)
    // Consolidated single check covering: title, close icon,
    // Child ID field, Reason field, submit button.
    // ═══════════════════════════════════════════════
    public boolean isCancelRegistrationDefaultViewCorrect() {
        try {
            boolean titleVisible = !driver.findElements(By.xpath(
                    "//*[contains(normalize-space(.),'Cancel Registration')]")).isEmpty();
            boolean closeIconVisible = !driver.findElements(By.xpath(
                    "//button[contains(@class,'close')]" +
                            " | //span[@aria-hidden='true' and (text()='×' or text()='x')]" +
                            " | //i[contains(@class,'fa-times')]" +
                            " | //i[contains(@class,'fa-remove')]")).isEmpty();
            boolean childIdFieldVisible = !driver.findElements(By.xpath(
                    "//*[contains(normalize-space(.),'Child ID')]")).isEmpty();
            boolean reasonFieldVisible = cancelRegistrationReasonInput.isDisplayed();
            boolean submitBtnVisible = cancelRegistrationSubmitBtn.isDisplayed();
            boolean allVisible = titleVisible && closeIconVisible && childIdFieldVisible
                    && reasonFieldVisible && submitBtnVisible;
            System.out.println("✅ Cancel Registration default view — title:" + titleVisible
                    + " closeIcon:" + closeIconVisible + " childIdField:" + childIdFieldVisible
                    + " reasonField:" + reasonFieldVisible + " submitBtn:" + submitBtnVisible);
            return allVisible;
        } catch (Exception e) {
            System.out.println("⚠ isCancelRegistrationDefaultViewCorrect: " + e.getMessage());
            return false;
        }
    }

    public void enterCancelRegistrationReason(String reason) throws InterruptedException {
        wait.until(ExpectedConditions.visibilityOf(cancelRegistrationReasonInput));
        cancelRegistrationReasonInput.clear();
        cancelRegistrationReasonInput.sendKeys(reason);
        System.out.println("✅ Cancel Registration reason entered: " + reason);
        Thread.sleep(300);
    }

    // ═══════════════════════════════════════════════
    // SUBMIT CANCEL REGISTRATION
    // Accepts the native confirm() ("Are you sure you want to
    // cancel registration?") and returns its text.
    // ═══════════════════════════════════════════════
    public String submitCancelRegistration() throws InterruptedException {
        wait.until(ExpectedConditions.elementToBeClickable(cancelRegistrationSubmitBtn));
        ((JavascriptExecutor) driver)
                .executeScript("arguments[0].click();", cancelRegistrationSubmitBtn);
        System.out.println("▶ Cancel Registration submit clicked");
        Thread.sleep(800);

        String alertText = "";
        try {
            new WebDriverWait(driver, Duration.ofSeconds(5))
                    .until(ExpectedConditions.alertIsPresent());
            org.openqa.selenium.Alert alert = driver.switchTo().alert();
            alertText = alert.getText();
            System.out.println("▶ Confirm popup: " + alertText);
            alert.accept();
            System.out.println("✅ Alert accepted — cancel registration submitted");
            Thread.sleep(1500);
        } catch (Exception e) {
            System.out.println("⚠ No confirm alert after Cancel Registration submit: " + e.getMessage());
        }
        return alertText;
    }

    public String getCancelRegistrationSuccessMessage() {
        try {
            WebElement banner = new WebDriverWait(driver, Duration.ofSeconds(10))
                    .until(ExpectedConditions.visibilityOf(cancelRegistrationSuccessBanner));
            String msg = banner.getText().trim();
            System.out.println("✅ Cancel Registration success message: " + msg);
            return msg;
        } catch (Exception e) {
            System.out.println("⚠ getCancelRegistrationSuccessMessage: " + e.getMessage());
            return "";
        }
    }

    public boolean isRefundWelcomeKitButtonVisible() {
        try {
            return refundWelcomeKitBtn.isDisplayed();
        } catch (Exception e) {
            return false;
        }
    }

    // ═══════════════════════════════════════════════
    // CHILD STATUS LABEL — reads the parenthesised status next to
    // the child's name in the header line, e.g. "#73014 AADISHREE
    // YADAV   (ATTRITION)   [PAYMENT PLAN : V1]". A positional
    // xpath to the containing <legend> proved fragile (differs by
    // child/page state) — scans the full body text instead, same
    // fallback style already used by getMonthlyPlanAmount().
    // ═══════════════════════════════════════════════
    public String getChildStatusLabel() {
        try {
            String bodyText = driver.findElement(By.tagName("body")).getText();
            java.util.regex.Matcher m = java.util.regex.Pattern.compile(
                    "#\\d+\\s+[^()\\n]*\\(([^)]+)\\)\\s*\\[PAYMENT PLAN").matcher(bodyText);
            if (m.find()) {
                String status = m.group(1).trim();
                System.out.println("✅ Child status label: " + status);
                return status;
            }
            System.out.println("⚠ getChildStatusLabel: header line not found in body text");
        } catch (Exception e) {
            System.out.println("⚠ getChildStatusLabel: " + e.getMessage());
        }
        return "";
    }

    public boolean isChildStatusAttrition() {
        return getChildStatusLabel().toUpperCase().contains("ATTRITION");
    }

    // ═══════════════════════════════════════════════
    // BILLING CANCEL DATE — "Billing Cancel Date : 09 Sep, 2026" is
    // rendered as a label element plus a sibling text node, so an
    // xpath text() match only ever returns the label itself (same
    // trap documented for AdmissionMigrationRequest's banner text).
    // Scans the body text instead.
    // ═══════════════════════════════════════════════
    public String getBillingCancelDateText() {
        try {
            String bodyText = driver.findElement(By.tagName("body")).getText();
            java.util.regex.Matcher m = java.util.regex.Pattern.compile(
                    "Billing Cancel Date\\s*:?\\s*([^\\n]+)").matcher(bodyText);
            if (m.find()) {
                String date = m.group(1).trim();
                System.out.println("✅ Billing Cancel Date: " + date);
                return date;
            }
            System.out.println("⚠ getBillingCancelDateText: not found in body text");
        } catch (Exception e) {
            System.out.println("⚠ getBillingCancelDateText: " + e.getMessage());
        }
        return "";
    }

    // ═══════════════════════════════════════════════
    // VOIDED INVOICE REFERENCES — scans the ledger table for
    // any row whose text contains "Voided on" and reads that
    // row's first cell (the Reference column), e.g. "PI/985388".
    // ═══════════════════════════════════════════════
    public List<String> getVoidedInvoiceReferences() {
        List<String> refs = new java.util.ArrayList<>();
        try {
            ((JavascriptExecutor) driver).executeScript("window.scrollTo(0, document.body.scrollHeight);");
            Thread.sleep(500);
            List<WebElement> voidedRows = driver.findElements(By.xpath(
                    "//tr[.//*[contains(normalize-space(.),'Voided on')]]"));
            for (WebElement row : voidedRows) {
                try {
                    String ref = row.findElement(By.xpath("./td[1]")).getText().trim();
                    if (!ref.isEmpty()) {
                        refs.add(ref);
                    }
                } catch (Exception ignored) {
                }
            }
            System.out.println("✅ Voided invoice references: " + refs);
        } catch (Exception e) {
            System.out.println("⚠ getVoidedInvoiceReferences: " + e.getMessage());
        }
        return refs;
    }

    // ═══════════════════════════════════════════════
    // EXTENDED DAYCARE EARLY STOP CREDIT — additive, for the new Stop /
    // Early Resume enhancement's "already-paid invoice" settlement path
    // (a credit note is raised instead of voiding the original invoice).
    // Confirmed live text pattern: "Credits - Extended DayCare |
    // Extended Daycare Early Stop Credit, Period - <start> To <end>".
    // ═══════════════════════════════════════════════
    public String getExtendedDaycareEarlyStopCreditText() {
        try {
            ((JavascriptExecutor) driver).executeScript("window.scrollTo(0, document.body.scrollHeight);");
            Thread.sleep(500);
            // Confirmed live: this ledger entry is a plain <div> stack, NOT a <tr> —
            // e.g. <div style="border-left:5px solid #FF5722;">Credit issued on ...
            // <div class="row">...Extended Daycare Early Stop Credit...</div></div>.
            // Find the innermost element carrying the marker text, then walk up to
            // the outer "Credit issued on" wrapper div for the full description.
            WebElement innermost = driver.findElement(By.xpath(
                    "//*[contains(normalize-space(.),'Extended Daycare Early Stop Credit')]" +
                            "[not(.//*[contains(normalize-space(.),'Extended Daycare Early Stop Credit')])]"));
            WebElement rowDiv;
            try {
                rowDiv = innermost.findElement(By.xpath("./ancestor::div[contains(.,'Credit issued on')][1]"));
            } catch (Exception e) {
                rowDiv = innermost; // fall back to whatever we found if the wrapper isn't there
            }
            String text = rowDiv.getText().trim();
            System.out.println("✅ Extended Daycare Early Stop Credit row: " + text);
            return text;
        } catch (Exception e) {
            System.out.println("▶ No Extended Daycare Early Stop Credit row found: " + e.getMessage());
            return "";
        }
    }

    public boolean isExtendedDaycareEarlyStopCreditVisible() {
        return !getExtendedDaycareEarlyStopCreditText().isEmpty();
    }

    /**
     * Counts how many distinct "Extended Daycare Early Stop Credit" ledger
     * entries exist for the currently-generated Account Statement — used to
     * confirm a duplicate/no-op Early Resume submission does NOT create a
     * second credit entry (AC #7).
     */
    public int countExtendedDaycareEarlyStopCreditEntries() {
        try {
            ((JavascriptExecutor) driver).executeScript("window.scrollTo(0, document.body.scrollHeight);");
            Thread.sleep(500);
            List<WebElement> matches = driver.findElements(By.xpath(
                    "//*[contains(normalize-space(.),'Extended Daycare Early Stop Credit')]" +
                            "[not(.//*[contains(normalize-space(.),'Extended Daycare Early Stop Credit')])]"));
            System.out.println("✅ Extended Daycare Early Stop Credit entry count: " + matches.size());
            return matches.size();
        } catch (Exception e) {
            System.out.println("⚠ countExtendedDaycareEarlyStopCreditEntries: " + e.getMessage());
            return -1;
        }
    }

    // ═══════════════════════════════════════════════
    // REFUND LIST — SC_011_TC_004 (UI-verify only, no exact
    // refund-amount math). Checks that a given invoice/reference
    // text appears somewhere on the refund_list screen.
    // ═══════════════════════════════════════════════
    public boolean isReferenceVisibleOnRefundList(String reference) {
        try {
            return !driver.findElements(By.xpath(
                    "//*[contains(normalize-space(.),'" + reference + "')]")).isEmpty();
        } catch (Exception e) {
            return false;
        }
    }

    public void closeCancelRegistrationModal() throws InterruptedException {
        closeModalByJs();
    }

    public boolean isRectifyBranchButtonVisible() {
        try {
            return rectifyBranchLink.isDisplayed();
        } catch (Exception e) {
            return false;
        }
    }

    public void clickRectifyBranchSelection() throws InterruptedException {
        wait.until(ExpectedConditions.elementToBeClickable(rectifyBranchLink));
        ((JavascriptExecutor) driver)
                .executeScript("arguments[0].click();", rectifyBranchLink);
        System.out.println("▶ Rectify Branch Selection clicked");
        Thread.sleep(1200);
    }

    // Named distinctly from the pre-existing, generic isRectifyBranchModalVisible()
    // (built earlier against an imprecise button locator, left untouched per
    // this project's "never edit existing methods" convention) to avoid a
    // method-name collision — this one checks the real form.new_center select.
    public boolean isRectifyBranchFormVisible() {
        try {
            new WebDriverWait(driver, Duration.ofSeconds(10))
                    .until(ExpectedConditions.visibilityOf(rectifyShiftToSelect));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    // ═══════════════════════════════════════════════
    // RECTIFY BRANCH — DEFAULT VIEW (SC_010_TC_003)
    // Consolidated single check: Shift To, Joining Date, Submit,
    // close icon — per project's default-view-testcase-format
    // convention (one step, not split per field).
    // ═══════════════════════════════════════════════
    public boolean isRectifyBranchDefaultViewCorrect() {
        try {
            boolean shiftToVisible = rectifyShiftToSelect.isDisplayed();
            boolean joiningDateVisible = rectifyJoiningDateInput.isDisplayed();
            boolean submitVisible = rectifySubmitBtn.isDisplayed();
            boolean closeIconVisible = !driver.findElements(
                    By.cssSelector("button.close-popdown")).isEmpty();
            boolean allVisible = shiftToVisible && joiningDateVisible
                    && submitVisible && closeIconVisible;
            System.out.println("✅ Rectify Branch default view — shiftTo:" + shiftToVisible
                    + " joiningDate:" + joiningDateVisible + " submit:" + submitVisible
                    + " closeIcon:" + closeIconVisible);
            return allVisible;
        } catch (Exception e) {
            System.out.println("⚠ isRectifyBranchDefaultViewCorrect: " + e.getMessage());
            return false;
        }
    }

    // centerName == null picks the first real option (skips the
    // "-- Select --" placeholder) — same null-param convention already
    // used by Corporate Transfer's submitCorporateTransfer(month, null...).
    public void selectRectifyBranchShiftToCenter(String centerName) {
        wait.until(ExpectedConditions.visibilityOf(rectifyShiftToSelect));
        Select select = new Select(rectifyShiftToSelect);
        if (centerName == null) {
            for (WebElement option : select.getOptions()) {
                String text = option.getText().trim();
                if (!text.isEmpty() && !text.equalsIgnoreCase("-- Select --")) {
                    select.selectByVisibleText(text);
                    System.out.println("✅ Rectify Branch Shift To (auto-picked): " + text);
                    return;
                }
            }
            System.out.println("⚠ selectRectifyBranchShiftToCenter: no real option found to auto-pick");
        } else {
            select.selectByVisibleText(centerName);
            System.out.println("✅ Rectify Branch Shift To: " + centerName);
        }
    }

    /**
     * Drives the real pickadate.js widget for Joining Date via a direct
     * day-cell click — both nav arrows and the year/month selects are
     * disabled on this widget, so the target date must fall within the
     * single month already shown (confirmed live: the ~7-day window from
     * the current joining date). No month navigation is attempted.
     */
    public void setRectifyBranchJoiningDate(String isoDate) throws InterruptedException {
        java.time.LocalDate target = java.time.LocalDate.parse(isoDate);
        ((JavascriptExecutor) driver).executeScript(
                "arguments[0].removeAttribute('readonly');", rectifyJoiningDateInput);
        wait.until(ExpectedConditions.elementToBeClickable(rectifyJoiningDateInput));
        rectifyJoiningDateInput.click();
        Thread.sleep(500);

        WebElement root = driver.findElement(By.id("new_joining_root"));
        wait.until(ExpectedConditions.visibilityOf(root));

        try {
            String monthText = root.findElement(
                    By.cssSelector(".picker__select--month option[selected]")).getText().trim();
            String yearText = root.findElement(
                    By.cssSelector(".picker__select--year option[selected]")).getText().trim();
            System.out.println("ℹ Rectify Branch picker shown month/year: " + monthText + " " + yearText);
        } catch (Exception ignored) {
        }

        try {
            WebElement dayCell = root.findElement(By.xpath(
                    ".//div[contains(@class,'picker__day--infocus') and not(contains(@class,'picker__day--disabled'))]"
                            + "[normalize-space(text())='" + target.getDayOfMonth() + "']"));
            dayCell.click();
            System.out.println("✅ Rectify Branch Joining Date set: " + isoDate);
        } catch (Exception e) {
            System.out.println("⚠ Day cell not enabled/found for " + isoDate + " — trying JS click fallback");
            WebElement dayCell = root.findElement(By.xpath(
                    ".//div[contains(@class,'picker__day--infocus')]"
                            + "[normalize-space(text())='" + target.getDayOfMonth() + "']"));
            ((JavascriptExecutor) driver).executeScript("arguments[0].click();", dayCell);
            System.out.println("✅ Rectify Branch Joining Date set (JS fallback): " + isoDate);
        }
        Thread.sleep(500);
    }

    /**
     * Clicks Submit and accepts the native confirm() ("Do you want to
     * change center?"), returning its text.
     */
    public String submitRectifyBranch() throws InterruptedException {
        wait.until(ExpectedConditions.elementToBeClickable(rectifySubmitBtn));
        ((JavascriptExecutor) driver)
                .executeScript("arguments[0].click();", rectifySubmitBtn);
        System.out.println("▶ Rectify Branch submit clicked");
        Thread.sleep(800);

        String alertText = "";
        try {
            new WebDriverWait(driver, Duration.ofSeconds(10))
                    .until(ExpectedConditions.alertIsPresent());
            org.openqa.selenium.Alert alert = driver.switchTo().alert();
            alertText = alert.getText();
            System.out.println("▶ Confirm popup: " + alertText);
            alert.accept();
            System.out.println("✅ Alert accepted — rectify branch submitted");
            Thread.sleep(2000);
        } catch (Exception e) {
            System.out.println("⚠ No confirm alert after Rectify Branch submit: " + e.getMessage());
        }
        return alertText;
    }

    public String getRectifyBranchSuccessMessage() {
        try {
            WebElement banner = new WebDriverWait(driver, Duration.ofSeconds(15))
                    .until(ExpectedConditions.visibilityOf(rectifyBranchSuccessBanner));
            String msg = banner.getText().trim();
            System.out.println("✅ Rectify Branch success message: " + msg);
            return msg;
        } catch (Exception e) {
            System.out.println("⚠ getRectifyBranchSuccessMessage: " + e.getMessage());
            return "";
        }
    }

    public String extractNewChildIdFromRectifyMessage(String message) {
        // WebElement.getText() returns the RENDERED text — this banner is
        // CSS-uppercased on screen ("NEW CHILD ID #74235...") even though the
        // raw DOM text is mixed-case ("New child ID #..."). Confirmed live
        // (2026-09-23): a case-sensitive match on "New" silently returned ""
        // against the real uppercased rendering. Match case-insensitively.
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("new child id\\s*#(\\d+)", java.util.regex.Pattern.CASE_INSENSITIVE)
                .matcher(message);
        return m.find() ? m.group(1) : "";
    }

    /**
     * Reads the "TRANSFER CASE TO #<id>" legend banner on the OLD
     * child's Account Statement after a successful rectify — distinct
     * wording from Admission Migration's "TRANSFER CASE FROM #<id>"
     * (different page object, opposite direction of the pointer).
     */
    public String getTransferCaseToBannerText() {
        try {
            String bodyText = driver.findElement(By.tagName("body")).getText();
            java.util.regex.Matcher m = java.util.regex.Pattern.compile(
                    "TRANSFER CASE TO #\\d+").matcher(bodyText);
            if (m.find()) {
                String text = m.group().trim();
                System.out.println("✅ Transfer Case To banner: " + text);
                return text;
            }
            System.out.println("⚠ getTransferCaseToBannerText: not found in body text");
        } catch (Exception e) {
            System.out.println("⚠ getTransferCaseToBannerText: " + e.getMessage());
        }
        return "";
    }

    // Named distinctly from the pre-existing closeRectifyBranchModal()
    // (uses closePopdown(), left untouched) to avoid a collision.
    public void closeRectifyBranchPopup() throws InterruptedException {
        closeModalByJs();
    }

    // ═══════════════════════════════════════════════
    // FORCE-CLOSE ALL MODALS VIA JS — used in @AfterMethod
    // ═══════════════════════════════════════════════
    public void closeModalByJs() {
        try {
            ((JavascriptExecutor) driver).executeScript(
                    "document.querySelectorAll('.modal-backdrop')" +
                            ".forEach(el => el.remove());" +
                            "document.querySelectorAll('.modal')" +
                            ".forEach(el => {" +
                            "  el.style.display='none';" +
                            "  el.classList.remove('in','show');" +
                            "});" +
                            "document.body.classList.remove('modal-open');" +
                            "var pd=document.getElementById('popdown-dialog'); if(pd){pd.style.display='none';}" +
                            "var po=document.getElementById('popdown-opacity'); if(po){po.style.display='none';}"
            );
            Thread.sleep(500);
        } catch (Exception e) {
            System.out.println("⚠ JS close: " + e.getMessage());
        }
    }

    // ═══════════════════════════════════════════════
    // PAYMENT PLAN MIGRATION — V2 (Short Term) → V1 (Long Term)
    // Confirmed live 2026-10-13 (child 49851):
    //  1. "Migrate in Long Term Payment Plan" → native confirm
    //     "Are you sure you want to migrate plan from V2 to V1?"
    //  2. Modal #modal_form_migration_request "Plan Migration Request - V2 to V1"
    //     → select #next_yearly_billing_date → "Confirm Migration"
    //  3. Native confirm "...The new plan will be effective from next month"
    //     → message in .migration-error-msg → page reloads after ~3 s.
    // ═══════════════════════════════════════════════
    private static final By MIGRATE_LONG_TERM_BTN = By.xpath(
            "//a[contains(@href,'migratePlanV1V2newPlan') and contains(normalize-space(.),'Migrate in Long Term Payment Plan')]");
    private static final By MIGRATE_SHORT_TERM_BTN = By.xpath(
            "//a[contains(normalize-space(.),'Migrate in Short Term Payment Plan')]");
    private static final By PLAN_MIGRATION_MODAL = By.id("modal_form_migration_request");
    private static final By PLAN_MIGRATION_TITLE = By.cssSelector("#modal_form_migration_request .modal-title");
    private static final By PLAN_MIGRATION_MONTHLY = By.id("display-monthly-amount");
    private static final By PLAN_MIGRATION_YEARLY = By.id("display-yearly-amount");
    private static final By PLAN_MIGRATION_DATE = By.id("next_yearly_billing_date");
    private static final By PLAN_MIGRATION_NOTE = By.cssSelector("#frm-plan-migration-request .invoice-text");
    private static final By PLAN_MIGRATION_CONFIRM = By.cssSelector("#modal_form_migration_request .btn-model-migrate");
    // flash_message() inserts a sibling <div class="flash-msg"><div class="alert ...">text</div></div>
    // after the target element (confirmed live), not text inside it.
    private static final By PLAN_MIGRATION_MESSAGE = By.cssSelector(
            "#modal_form_migration_request .migration-error-msg, #modal_form_migration_request .flash-msg");
    private static final By PLAN_MIGRATION_PAGE_MESSAGE = By.cssSelector(
            ".message-plan-migration, .message-plan-migration ~ .flash-msg");

    /** Reads the header span, e.g. {@code <span class="">[Payment Plan : V1]</span>} → "V1". */
    public String getPaymentPlanLabel() {
        for (WebElement span : driver.findElements(By.xpath("//legend//span[contains(normalize-space(.),'Payment Plan :')]"))) {
            java.util.regex.Matcher sm = java.util.regex.Pattern.compile("(?i)Payment Plan\\s*:\\s*(V\\d)").matcher(span.getText());
            if (sm.find()) return sm.group(1).toUpperCase();
        }
        java.util.regex.Matcher m = java.util.regex.Pattern.compile("(?i)\\[PAYMENT PLAN\\s*:\\s*(V\\d)\\]")
                .matcher(driver.findElement(By.tagName("body")).getText());
        return m.find() ? m.group(1).toUpperCase() : "";
    }

    public boolean isMigrateToLongTermPlanVisible() {
        return !driver.findElements(MIGRATE_LONG_TERM_BTN).isEmpty()
                && driver.findElement(MIGRATE_LONG_TERM_BTN).isDisplayed();
    }

    public boolean isMigrateToShortTermPlanVisible() {
        List<WebElement> els = driver.findElements(MIGRATE_SHORT_TERM_BTN);
        return !els.isEmpty() && els.get(0).isDisplayed();
    }

    /** Clicks the button and returns the first native confirm's text; accepts it when {@code accept} is true. */
    public String clickMigrateToLongTermPlan(boolean accept) {
        WebElement btn = wait.until(ExpectedConditions.elementToBeClickable(MIGRATE_LONG_TERM_BTN));
        ((JavascriptExecutor) driver).executeScript("arguments[0].scrollIntoView({block:'center'});", btn);
        btn.click();
        org.openqa.selenium.Alert alert = wait.until(ExpectedConditions.alertIsPresent());
        String text = alert.getText();
        if (accept) alert.accept(); else alert.dismiss();
        return text;
    }

    public boolean isPlanMigrationModalVisible() {
        try {
            wait.until(ExpectedConditions.visibilityOfElementLocated(PLAN_MIGRATION_DATE));
            return true;
        } catch (Exception e) {
            return false;
        }
    }

    public String getPlanMigrationModalTitle() {
        return driver.findElement(PLAN_MIGRATION_TITLE).getText().trim();
    }

    /** Popup title via textContent (getText() is empty when the title is CSS-hidden or styled away);
     *  falls back to any heading inside the popup. */
    public String getPlanMigrationModalTitleText() {
        Object t = ((JavascriptExecutor) driver).executeScript(
                "var m=document.getElementById('modal_form_migration_request'); if(!m) return '';"
                + "var els=m.querySelectorAll('.modal-title, .panel-title, .clx-pop-head h3, h3, h4, h5');"
                + "for (var i=0;i<els.length;i++){ var x=els[i].textContent.replace(/\\s+/g,' ').trim(); if(x) return x; } return '';");
        return String.valueOf(t);
    }

    public String getPlanMigrationMonthlyAmount() {
        return driver.findElement(PLAN_MIGRATION_MONTHLY).getText().trim();
    }

    public String getPlanMigrationYearlyAmount() {
        return driver.findElement(PLAN_MIGRATION_YEARLY).getText().trim();
    }

    public String getPlanMigrationNote() {
        return driver.findElement(PLAN_MIGRATION_NOTE).getText().trim();
    }

    public List<String> getAnnualRecurringDateOptions() {
        List<String> values = new java.util.ArrayList<>();
        for (WebElement o : new Select(driver.findElement(PLAN_MIGRATION_DATE)).getOptions()) {
            if (!o.getAttribute("value").isEmpty()) values.add(o.getAttribute("value"));
        }
        return values;
    }

    /** {@code isoDate} = option value, e.g. "2026-11-01". */
    public void selectAnnualRecurringDate(String isoDate) {
        new Select(driver.findElement(PLAN_MIGRATION_DATE)).selectByValue(isoDate);
    }

    /** Clicks "Confirm Migration" without a date and returns the validation message. */
    public String confirmPlanMigrationWithoutDate() {
        driver.findElement(PLAN_MIGRATION_CONFIRM).click();
        return waitForText(PLAN_MIGRATION_MESSAGE, 5000);
    }

    /**
     * Clicks "Confirm Migration", accepts the second native confirm and returns
     * {confirmText, resultMessage}. The message is read straight away because the
     * page reloads ~3 s after a successful save.
     */
    public String[] confirmPlanMigration() {
        driver.findElement(PLAN_MIGRATION_CONFIRM).click();
        org.openqa.selenium.Alert alert = wait.until(ExpectedConditions.alertIsPresent());
        String confirmText = alert.getText();
        alert.accept();
        return new String[]{confirmText, waitForText(PLAN_MIGRATION_MESSAGE, 8000)};
    }

    /** Error shown on the page (outside the modal) when step 1 is rejected, e.g. dues. */
    public String getPlanMigrationPageMessage() {
        return waitForText(PLAN_MIGRATION_PAGE_MESSAGE, 5000);
    }

    private String waitForText(By locator, long timeoutMs) {
        long end = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() < end) {
            try {
                for (WebElement el : driver.findElements(locator)) {
                    String t = el.getText().trim();
                    if (!t.isEmpty()) return t;
                }
                Thread.sleep(150);
            } catch (Exception ignored) {
                // page may be reloading — keep polling
            }
        }
        return "";
    }

    // ✅ Corporate Account Summary value on a corporate child's Account Statement, e.g. "Corporate Credit Balance" → 2564.0
    //    (rows read "Corporate Credit Balance 2,564.00 Refresh"; a zero shows as "0"). NaN when the label is not on the page
    public double getCorporateSummaryAmount(String label) {
        String body = String.valueOf(((JavascriptExecutor) driver).executeScript("return document.body.innerText;")).replace('\u00a0', ' ');
        java.util.regex.Matcher m = java.util.regex.Pattern.compile(java.util.regex.Pattern.quote(label) + "\\s+(-?[\\d,]+(?:\\.\\d+)?)").matcher(body);
        return m.find() ? Double.parseDouble(m.group(1).replace(",", "")) : Double.NaN;
    }

    // ═══════════════════════════════════════════════
    // REDESIGNED UI (2026-11-19) — generic helpers
    // Confirmed live as Jaydeep Kar on children 49149 (Regular V1), 49190 (Corporate + Co-Pay),
    // 49194 (Attrition). Action icons in the header <legend> are plain anchors (no <span>);
    // labels are CSS-uppercased, so raw text is read with textContent.
    // Popups: #popdown-dialog with a header close icon (button.close); the API Debug panel
    // (#api-debug-panel, UAT only) sits at the bottom of the page and can cover elements.
    // ═══════════════════════════════════════════════
    private JavascriptExecutor js() {
        return (JavascriptExecutor) driver;
    }

    /** Hides the UAT-only "API Debug (Test)" panel so it cannot intercept clicks or screenshots. */
    public void hideApiDebugPanel() {
        try {
            js().executeScript("var p=document.getElementById('api-debug-panel'); if(p){p.style.display='none';}");
        } catch (Exception ignored) {
        }
    }

    /** Opens account_statement?child_id=<id> directly (the page generates the statement itself). */
    public void openAccountStatementFor(String childId) throws InterruptedException {
        driver.get(IAutoConstant.ACCOUNT_STATEMENT_URL + childId);
        new WebDriverWait(driver, Duration.ofSeconds(IAutoConstant.EXPLICIT_WAIT))
                .until(d -> !d.findElements(By.tagName("legend")).isEmpty());
        Thread.sleep(1000);
        hideApiDebugPanel();
    }

    /** Page heading, e.g. "Account Statement" before Generate, "Account Statement (#49149)" after. */
    public String getPageHeading() {
        // 19-Nov redesign: h4.clx-task-title; since 17-Dec-2026 the page shows the heading as h5.panel-title
        for (String css : new String[]{"h4.clx-task-title", ".content-wrapper h5.panel-title"}) {
            for (WebElement h : driver.findElements(By.cssSelector(css))) {
                try { if (h.isDisplayed() && !h.getText().trim().isEmpty()) return h.getText().trim(); } catch (Exception ignored) { }
            }
        }
        return "";
    }

    /** Whole header <legend> text as rendered (upper case), with whitespace collapsed. */
    public String getStatementHeaderText() {
        try {
            return driver.findElement(By.tagName("legend")).getText().replaceAll("\\s+", " ").trim();
        } catch (Exception e) {
            return "";
        }
    }

    /** Period from the header, e.g. "SEP-2024 TO TILL DATE". */
    public String getStatementPeriod() {
        java.util.regex.Matcher m = java.util.regex.Pattern
                .compile("ACCOUNT STATEMENT \\(([^)]*)\\)", java.util.regex.Pattern.CASE_INSENSITIVE)
                .matcher(getStatementHeaderText());
        return m.find() ? m.group(1).trim() : "";
    }

    /** Child name as stored in the DOM (mixed case), e.g. "Dhruvam Sen Verma". */
    public String getChildNameRaw() {
        try {
            return String.valueOf(js().executeScript("return arguments[0].textContent;", childNameLink)).trim();
        } catch (Exception e) {
            return "";
        }
    }

    /**
     * Header action links, in page order: raw label (textContent, whitespace collapsed) → tooltip (title).
     * Covers the icon links (btn-float) and the coloured buttons (Migrate / Apply Daycare Addon / ...).
     */
    @SuppressWarnings("unchecked")
    public java.util.LinkedHashMap<String, String> getHeaderActionLinks() {
        java.util.LinkedHashMap<String, String> map = new java.util.LinkedHashMap<>();
        Object res = js().executeScript(
                "var out=[]; document.querySelectorAll('legend a.btn, a.btn-apply-addon').forEach(function(a){" +
                        " var r=a.getBoundingClientRect(); if(r.width==0) return;" +
                        " var t=(a.textContent||'').replace(/\\s+/g,' ').trim(); if(!t) return;" +
                        " out.push([t, a.getAttribute('title')||'', a.getAttribute('href')||'']);});" +
                        "return out;");
        for (Object o : (List<Object>) res) {
            List<Object> row = (List<Object>) o;
            map.put(String.valueOf(row.get(0)), String.valueOf(row.get(1)));
        }
        return map;
    }

    /** Visible header action link whose href starts with the prefix (e.g. "pop_plan_view"). */
    public boolean isHeaderLinkVisible(String hrefPrefix) {
        for (WebElement a : driver.findElements(By.xpath("//a[starts-with(@href,'" + hrefPrefix + "')]"))) {
            try {
                if (a.isDisplayed()) return true;
            } catch (Exception ignored) {
            }
        }
        return false;
    }

    /** Clicks the first visible link whose href starts with / contains the given text. */
    public void clickHeaderLink(String hrefPart) throws InterruptedException {
        WebElement target = null;
        for (WebElement a : driver.findElements(By.xpath("//a[contains(@href,'" + hrefPart + "')]"))) {
            if (a.isDisplayed()) {
                target = a;
                break;
            }
        }
        if (target == null) throw new org.openqa.selenium.NoSuchElementException("No visible link with href containing " + hrefPart);
        js().executeScript("arguments[0].scrollIntoView({block:'center'}); arguments[0].click();", target);
        System.out.println("▶ Clicked link: " + hrefPart);
        Thread.sleep(1500);
    }

    /** Section headings below the header, e.g. [Subscriptions, Transactions, Account Summary]. */
    public List<String> getSectionHeadings() {
        List<String> out = new java.util.ArrayList<>();
        for (WebElement h : driver.findElements(By.tagName("h3"))) {
            String t = h.getText().trim();
            if (!t.isEmpty() && h.isDisplayed()) out.add(t);
        }
        // Since 17-Dec-2026 the page has no "Subscriptions / Transactions / Account Summary" h3 headings: derive the
        // sections from the content that is shown (subscription panels, transactions table, summary table)
        if (!out.contains("Subscriptions") && !out.contains("Transactions") && !out.contains("Account Summary")) {
            out.removeIf(t -> t.startsWith("₹"));
            Object sub = js().executeScript("return /Monthly Subscription|Yearly Subscription/.test(document.body.innerText);");
            if (Boolean.TRUE.equals(sub)) out.add("Subscriptions");
            if (!driver.findElements(By.cssSelector("table#lead_data.design_tb:not(.design_tb_sum)")).isEmpty()) out.add("Transactions");
            if (!driver.findElements(By.cssSelector("table.design_tb_sum")).isEmpty()) out.add("Account Summary");
            System.out.println("ℹ No section headings on the page — sections taken from the content: " + out);
        }
        return out;
    }

    /** Text of the "Monthly Subscription" / "Yearly Subscription" panel (heading + lines below it). */
    public String getSubscriptionPanelText(String panelTitle) {
        Object t = js().executeScript(
                "var t=arguments[0]; var hs=Array.from(document.querySelectorAll('*')).filter(function(e){return e.children.length==0 && e.textContent.trim()==t;});" +
                        "if(!hs.length) return '';" +
                        "var n=hs[0]; for(var i=0;i<6 && n;i++){ n=n.parentElement; if(n && /Plan Name/.test(n.innerText) && n.innerText.indexOf(t)>=0 && n.innerText.length<1200) return n.innerText; }" +
                        "return '';", panelTitle);
        return String.valueOf(t).replace(' ', ' ').trim();
    }

    /** Transactions table header cells (first table#lead_data), whitespace collapsed. */
    public List<String> getTransactionHeaders() {
        List<String> out = new java.util.ArrayList<>();
        for (WebElement th : driver.findElements(By.cssSelector("table#lead_data:not(.design_tb_sum) thead th"))) {
            out.add(String.valueOf(js().executeScript("return arguments[0].textContent;", th)).replaceAll("\\s+", " ").trim());
        }
        return out;
    }

    /** Number of Transactions body rows (0 when "Account statement not retrieved"). */
    public int getTransactionRowCount() {
        return driver.findElements(By.cssSelector("table#lead_data:not(.design_tb_sum) tbody tr")).size();
    }

    /** Account Summary rows: label → value (first value column), e.g. "Invoice Raised" → "₹ 290,241.66". */
    public java.util.LinkedHashMap<String, String> getAccountSummary() {
        java.util.LinkedHashMap<String, String> map = new java.util.LinkedHashMap<>();
        for (WebElement tr : driver.findElements(By.cssSelector("table.design_tb_sum tr"))) {
            List<WebElement> td = tr.findElements(By.cssSelector("th, td"));
            if (td.size() >= 2) {
                String label = td.get(0).getText().trim();
                if (!label.isEmpty()) map.put(label, td.get(1).getText().replace("Refresh", "").replace(' ', ' ').trim());
            }
        }
        return map;
    }

    /** Selected text of the Duration From / To selects. */
    public String[] getDurationSelections() {
        return new String[]{
                new Select(fromMonthSelect).getFirstSelectedOption().getText().trim(),
                new Select(toMonthSelect).getFirstSelectedOption().getText().trim()};
    }

    public List<String> getDurationOptions(boolean from) {
        List<String> out = new java.util.ArrayList<>();
        for (WebElement o : new Select(from ? fromMonthSelect : toMonthSelect).getOptions()) out.add(o.getText().trim());
        return out;
    }

    public boolean isGenerateButtonVisible() {
        try {
            return generateBtn.isDisplayed() && "Generate Report".equals(generateBtn.getAttribute("value"));
        } catch (Exception e) {
            return false;
        }
    }

    public boolean isPdfIconVisible() {
        return !driver.findElements(By.cssSelector("a[title='Download Account Summary']")).isEmpty()
                && driver.findElement(By.cssSelector("a[title='Download Account Summary']")).isDisplayed();
    }

    // ─── Popups (#popdown-dialog) ───

    private WebElement visiblePopup() {
        for (WebElement d : driver.findElements(By.cssSelector("#popdown-dialog, .modal.in, .modal.show"))) {
            try {
                if (d.isDisplayed() && d.getSize().getHeight() > 0) return d;
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    public boolean isPopupOpen() {
        return visiblePopup() != null;
    }

    /** Popup title (h4/h5/.modal-title or the coloured header), e.g. "Apply One Time Charges". */
    public String getPopupTitle() {
        WebElement p = visiblePopup();
        if (p == null) return "";
        for (String css : new String[]{".modal-title", ".clx-pop-head h3", ".panel-title", "h4", "h5", "h6", "h3"}) {
            for (WebElement h : p.findElements(By.cssSelector(css))) {
                try {
                    String t = h.getText().replaceAll("\\s+", " ").trim();
                    if (!t.isEmpty()) return t;
                } catch (Exception ignored) {
                }
            }
        }
        // some popups (e.g. Center Fee Plan) render the title as plain text, not a heading
        for (String line : p.getText().split("\n")) {
            if (!line.trim().isEmpty()) return line.trim();
        }
        return "";
    }

    /** Whole popup text as rendered. */
    public String getPopupText() {
        WebElement p = visiblePopup();
        return p == null ? "" : p.getText().replace(' ', ' ');
    }

    /** Waits up to timeoutSec for a popup whose title contains the text. */
    public boolean waitForPopupTitle(String titlePart, int timeoutSec) {
        try {
            new WebDriverWait(driver, Duration.ofSeconds(timeoutSec))
                    .until(d -> getPopupTitle().toLowerCase().contains(titlePart.toLowerCase()));
            return true;
        } catch (Exception e) {
            System.out.println("⚠ Popup title '" + titlePart + "' not seen; current: '" + getPopupTitle() + "'");
            return false;
        }
    }

    /** Clicks the popup's header close icon and returns true once the popup is gone. */
    public boolean closePopupByIcon() throws InterruptedException {
        WebElement p = visiblePopup();
        if (p == null) return true;
        for (WebElement b : p.findElements(By.cssSelector(".close-popdown, button.close, [data-dismiss='modal']"))) {
            if (b.isDisplayed()) {
                js().executeScript("arguments[0].click();", b);
                break;
            }
        }
        long end = System.currentTimeMillis() + 5000;
        while (System.currentTimeMillis() < end) {
            if (visiblePopup() == null) return true;
            Thread.sleep(200);
        }
        return false;
    }

    /** Visible element in the popup by CSS (null if absent / hidden). */
    public WebElement findInPopup(String css) {
        WebElement p = visiblePopup();
        if (p == null) return null;
        for (WebElement e : p.findElements(By.cssSelector(css))) {
            try {
                if (e.isDisplayed()) return e;
            } catch (Exception ignored) {
            }
        }
        return null;
    }

    /** Clicks a popup element by CSS (JS click). */
    public void clickInPopup(String css) throws InterruptedException {
        WebElement e = findInPopup(css);
        if (e == null) throw new org.openqa.selenium.NoSuchElementException("Not in popup: " + css);
        js().executeScript("arguments[0].click();", e);
        Thread.sleep(1200);
    }

    /** Option texts of a select inside the popup. */
    public List<String> getPopupSelectOptions(String css) {
        List<String> out = new java.util.ArrayList<>();
        WebElement p = visiblePopup();
        if (p == null) return out;
        for (WebElement sel : p.findElements(By.cssSelector(css))) {
            for (WebElement o : new Select(sel).getOptions()) out.add(o.getText().trim());
            break;
        }
        return out;
    }

    /** Visible validation / flash message inside the popup ("" when none appears within 5 s). */
    public String getPopupValidationMessage() {
        long end = System.currentTimeMillis() + 5000;
        while (System.currentTimeMillis() < end) {
            WebElement p = visiblePopup();
            if (p != null) {
                for (WebElement e : p.findElements(By.cssSelector(
                        ".flash-msg .alert, p.clx-ferr, label.text-danger, label.error, .error-msg"))) {
                    try {
                        String t = e.getText().trim();
                        if (e.isDisplayed() && !t.isEmpty() && !t.equals("*")) return t;
                    } catch (Exception ignored) {
                    }
                }
            }
            try {
                Thread.sleep(200);
            } catch (InterruptedException ie) {
                Thread.currentThread().interrupt();
                return "";
            }
        }
        return "";
    }

    /** Text of a Child Info tab pane after clicking its tab, e.g. "#tab-home-address". */
    public String getChildInfoTabText(String paneId) {
        try {
            WebElement pane = driver.findElement(By.cssSelector("#popdown-dialog " + paneId));
            new WebDriverWait(driver, Duration.ofSeconds(5)).until(d -> pane.isDisplayed());
            return pane.getText().replace(' ', ' ');
        } catch (Exception e) {
            return "";
        }
    }

    /** Ids/names of the visible form fields in the Service Request popup (after picking a service). */
    public List<String> getVisiblePopupFieldIds() {
        List<String> out = new java.util.ArrayList<>();
        WebElement p = visiblePopup();
        if (p == null) return out;
        for (WebElement e : p.findElements(By.cssSelector("input, select, textarea"))) {
            try {
                if (!"hidden".equals(e.getAttribute("type")) && e.isDisplayed()) {
                    String id = e.getAttribute("id");
                    out.add(id == null || id.isEmpty() ? e.getAttribute("name") : id);
                }
            } catch (Exception ignored) {
            }
        }
        return out;
    }

    public boolean isServiceTypeDropdownEnabled() {
        try {
            return serviceTypeDropdown.isEnabled();
        } catch (Exception e) {
            return false;
        }
    }

    public List<String> getServiceTypeOptions() {
        List<String> out = new java.util.ArrayList<>();
        for (WebElement o : new Select(serviceTypeDropdown).getOptions()) out.add(o.getText().trim());
        return out;
    }

    /** Diary Notes list text (the notes below the form). */
    public String getDiaryNotesListText() {
        String all = getPopupText();
        int i = all.indexOf("Submit");
        return i < 0 ? all : all.substring(i + "Submit".length()).trim();
    }

    public boolean isApplyDaycareAddonVisible() {
        return isHeaderLinkVisible("pop_extended_addon");
    }

    /** Whole Account Summary table text (both columns for corporate children). */
    public String getAccountSummaryText() {
        StringBuilder sb = new StringBuilder();
        for (WebElement t : driver.findElements(By.cssSelector("table.design_tb_sum"))) sb.append(t.getText()).append('\n');
        return sb.toString().replace('\u00a0', ' ');
    }
}
