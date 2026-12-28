package utils;

import java.io.File;

public final class IAutoConstant {

    // ═══════════════════════════════════════════════
    // BASE PATH — works on Mac & Windows
    // ═══════════════════════════════════════════════
    public static final String BASE_PATH =
            System.getProperty("user.dir");

    // ═══════════════════════════════════════════════
    // APPLICATION URLs
    // ═══════════════════════════════════════════════
    public static final String LOGIN_URL =
            "https://test-franchise.footprintseducation.in/login";

    // Account Statement — append the child id (the page generates the statement on load)
    public static final String ACCOUNT_STATEMENT_URL =
            "https://test-franchise.footprintseducation.in/account_statement?child_id=";

    public static final String SMS_VIEW_URL =
            "https://test-franchise.footprintseducation.in/sms_view";

    // Invoices screen — "Download All Invoice" (Due + Overdue by default)
    // is the source of child IDs for the ICICI Customer Portal payment tests.
    public static final String INVOICES_URL =
            "https://test-franchise.footprintseducation.in/invoices";

    // Support → Parent Support Quality (automated 2026-12-28)
    public static final String CALL_AUDITS_URL =
            "https://test-franchise.footprintseducation.in/parent_support_audit_listing";
    public static final String CALL_AUDIT_FEEDBACK_SUMMARY_URL =
            "https://test-franchise.footprintseducation.in/parent_support_audit_feedback_summary?type=parent_support";
    public static final String TRANSACTION_AUDITS_URL =
            "https://test-franchise.footprintseducation.in/support_transaction_audit_listing";
    public static final String TRANSACTION_AUDIT_FEEDBACK_SUMMARY_URL =
            "https://test-franchise.footprintseducation.in/support_transaction_audit_feedback_summary?type=support_transaction_audit";
    public static final String TRANSACTIONS_QUALITY_DASHBOARD_URL =
            "https://test-franchise.footprintseducation.in/support_transaction_quality_dashboard";
    public static final String CALLS_QUALITY_DASHBOARD_URL =
            "https://test-franchise.footprintseducation.in/support_calls_quality_dashboard";

    // Support → Payout (automated 2026-12-23)
    public static final String PAYOUT_BUDGET_HEADS_URL =
            "https://test-franchise.footprintseducation.in/payout_budget_heads";
    public static final String PAYOUT_FINANCIAL_CONFIGURATIONS_URL =
            "https://test-franchise.footprintseducation.in/fp_shares_list";
    public static final String PAYOUT_ADJUSTMENT_TRANSFER_URL =
            "https://test-franchise.footprintseducation.in/transfer_payout";
    public static final String PAYOUT_LINE_ITEMS_REPORT_GST_URL =
            "https://test-franchise.footprintseducation.in/gst_line_items_report";
    public static final String PAYOUT_LINE_ITEMS_REPORT_URL =
            "https://test-franchise.footprintseducation.in/line_items_report";
    public static final String PAYOUT_CONSOLIDATED_REPORT_URL =
            "https://test-franchise.footprintseducation.in/consolidated_payment_report";
    public static final String PAYOUT_MONTHLY_CALCULATIONS_URL =
            "https://test-franchise.footprintseducation.in/franchise_settlement_calculation";
    public static final String PAYOUT_MONTHLY_EXPENSES_URL =
            "https://test-franchise.footprintseducation.in/payout_centers_monthly_expenses";

    // Support → Financial Reports (read-only report pages, automated 2026-12-16)
    public static final String KITS_DATA_URL =
            "https://test-franchise.footprintseducation.in/kit_finance_data";
    public static final String UPFRONT_INVOICE_URL =
            "https://test-franchise.footprintseducation.in/upfront_payment_invoice";
    public static final String PLANS_PRICING_URL =
            "https://test-franchise.footprintseducation.in/child_financial_info";
    public static final String DISCOUNT_USAGE_URL =
            "https://test-franchise.footprintseducation.in/discount_usage";
    public static final String ADMISSIONS_REPORT_URL =
            "https://test-franchise.footprintseducation.in/recent_admissions_report";

    // Settings → Email View — confirmed live (2026-09-22): only the Rakesh
    // user has access to this screen (not other switched-to users like
    // Jaydeep Kar).
    public static final String EMAIL_VIEW_URL =
            "https://test-franchise.footprintseducation.in/email_view";

    public static final String REFUND_LIST_URL =
            "https://test-franchise.footprintseducation.in/refund_list";

    // Support → Financial Updates → Security Fee
    public static final String SECURITY_FEE_URL =
            "https://test-franchise.footprintseducation.in/security_deposit";

    // Support → Financial Updates → Security Offsetting
    public static final String SECURITY_OFFSETTING_URL =
            "https://test-franchise.footprintseducation.in/security_offsetting";

    // Settings → User Rights Management, per user (append user_id)
    public static final String MANAGE_USER_RIGHTS_URL =
            "https://test-franchise.footprintseducation.in/manage_user_rights?user_id=";

    // Support → Financial Updates → Credits Issued
    public static final String CREDITS_ISSUED_URL =
            "https://test-franchise.footprintseducation.in/issue_credits";

    // Support → Financial Updates → Update Payments
    public static final String UPDATE_PAYMENTS_URL =
            "https://test-franchise.footprintseducation.in/invoices?type=due";

    // Support → Financial Updates → Delay Penalty Waivers / Non Satisfaction Refunds
    public static final String DELAY_PENALTY_WAIVERS_URL =
            "https://test-franchise.footprintseducation.in/waive-off_delay_penalty";
    public static final String NON_SATISFACTION_REFUND_URL =
            "https://test-franchise.footprintseducation.in/non_satisfaction_refund";

    // Support → Financial Updates → Payment Disputes
    public static final String PAYMENT_DISPUTES_URL =
            "https://test-franchise.footprintseducation.in/payment_disputes";

    // Support → Financial Updates → Backend Update Requests
    public static final String BACKEND_UPDATE_REQUESTS_URL =
            "https://test-franchise.footprintseducation.in/backend_update_requests";

    // Support → Financial Updates → Refunds Issued
    public static final String REFUNDS_ISSUED_URL =
            "https://test-franchise.footprintseducation.in/refund_list";

    // Settings → System Logs → Daily Observer Data
    public static final String DAILY_OBSERVER_DATA_URL =
            "https://test-franchise.footprintseducation.in/daily_observer_data";

    // Franchise → Corporate Tie-ups → Tie Ups Details (list) / Add Corporate Offer
    public static final String CORPORATE_OFFERS_URL =
            "https://test-franchise.footprintseducation.in/corporate_offers";
    public static final String ADD_CORPORATE_OFFER_URL =
            "https://test-franchise.footprintseducation.in/add_corporate_offer";
    public static final String ADMISSION_INVITES_URL =
            "https://test-franchise.footprintseducation.in/corporate_admission_invites";
    public static final String ADMISSION_RECORDS_URL =
            "https://test-franchise.footprintseducation.in/corporate_admissions";
    public static final String PAYMENT_RETENTION_URL =
            "https://test-franchise.footprintseducation.in/payment_retention_list";
    public static final String PICKUP_AUTHORIZATION_URL =
            "https://test-franchise.footprintseducation.in/pickup_authorization";
    public static final String ATTENDANCE_UPDATES_URL =
            "https://test-franchise.footprintseducation.in/attendance_updates";
    public static final String ATTENDANCE_RETENTION_URL =
            "https://test-franchise.footprintseducation.in/attendance_retention_call_list";
    public static final String ADMISSION_COUNT_URL =
            "https://test-franchise.footprintseducation.in/tieup_admission_count";
    public static final String CORPORATE_INVOICE_URL =
            "https://test-franchise.footprintseducation.in/corporate_invoice";
    public static final String PARENT_COMPANY_REPORT_URL =
            "https://test-franchise.footprintseducation.in/existing_children_parent_company_report";
    public static final String CORPORATE_COMPANY_URL =
            "https://test-franchise.footprintseducation.in/corporate_company";
    public static final String CORPORATE_CREDITS_URL =
            "https://test-franchise.footprintseducation.in/issue_corporate_credits";
    public static final String ADJUST_CORPORATE_CREDITS_URL =
            "https://test-franchise.footprintseducation.in/corporate_invoice?type=due";
    public static final String TIEUP_PLANS_PRICING_URL =
            "https://test-franchise.footprintseducation.in/tie_up_child_financial_info";
    public static final String PENDING_COPAY_SETUP_URL =
            "https://test-franchise.footprintseducation.in/pending_copay_setup";
    public static final String COPAY_MIGRATION_DATA_URL =
            "https://test-franchise.footprintseducation.in/copay_migration_data";
    public static final String TIEUP_EXPIRY_MIGRATION_URL =
            "https://test-franchise.footprintseducation.in/tieup_expiry_migrations";
    // Teacher Payout Report — direct URL only (not linked in any menu yet, 2026-11-02)
    public static final String TEACHER_PAYOUT_REPORT_URL =
            "https://test-franchise.footprintseducation.in/teacher_payout_report_details";


    // ═══════════════════════════════════════════════
    // LOGIN CREDENTIALS
    // ═══════════════════════════════════════════════
    public static final String USERNAME = "Rakesh";
    public static final String PASSWORD = "Test!123";


    // ═══════════════════════════════════════════════
    // EXCEL INPUT FILES
    // ═══════════════════════════════════════════════
    public static final String INPUT_CREDENTIALS =
            BASE_PATH + File.separator + "testData" +
                    File.separator + "input_Credential.xlsx";

    public static final String USER_RIGHTS_EXCEL =
            BASE_PATH + File.separator + "testData" +
                    File.separator + "input_UserRights.xlsx";
    // ═══════════════════════════════════════════════
    // OUTPUT PATHS
    // ═══════════════════════════════════════════════
    public static final String REPORT_PATH =
            BASE_PATH + File.separator + "result" +
                    File.separator + "report.xlsx";

    public static final String SCREENSHOT_PATH =
            BASE_PATH + File.separator + "screenshots" +
                    File.separator;

    // ═══════════════════════════════════════════════
    // SHEET NAMES
    // ═══════════════════════════════════════════════
    public static final String SHEET_LOGIN = "LoginValidations";
    public static final String SHEET_USER_RIGHTS = "UserRights";
    // ═══════════════════════════════════════════════

    // CSV FILES : Due Invoices — Invoice Report
    // ═══════════════════════════════════════════════
    public static final String INVOICE_REPORT_CSV =
            BASE_PATH + File.separator + "testData" +
                    File.separator + "Invoices_Due.csv";

    // CSV FILES : OnlinePayment Received page
    // ═══════════════════════════════════════════════
    public static final String PAYMENT_NOT_RECEIVED_CSV =
            BASE_PATH + File.separator + "testData" +
                    File.separator + "payment_not_received.csv";

    // CSV FILES : JMeter load-test payload data
    // Columns: child_id, payment_mode, txn_id, amount, firstname, json_payload
    // ═══════════════════════════════════════════════
    public static final String JMETER_PAYMENTS_CSV =
            BASE_PATH + File.separator + "testData" +
                    File.separator + "jmeter_payment_data.csv";
    // ═══════════════════════════════════════════════
    // TIMEOUTS (seconds)
    // ═══════════════════════════════════════════════
    public static final int EXPLICIT_WAIT = 30;
    public static final int PAGE_LOAD_WAIT = 60;
    public static final int SHORT_WAIT = 5;

    // Prevent instantiation
    private IAutoConstant() {
    }

    // ═══════════════════════════════════════════════
    // FOLDER INITIALISER — called once in @BeforeSuite
    // ═══════════════════════════════════════════════
    public static void initFolders() {
        new File(BASE_PATH + File.separator + "result").mkdirs();
        new File(SCREENSHOT_PATH).mkdirs();
        new File(BASE_PATH + File.separator + "testData").mkdirs();
        System.out.println("▶ Framework folders initialised.");
        System.out.println("   Base path : " + BASE_PATH);
    }
}
