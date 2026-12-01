package carddemo.web.navigation;

/**
 * The program names of the seventeen screens. A screen is identified by the name of the program
 * it replaces: the route table is keyed by it, the page header shows it, and a hand-over between
 * screens carries it. The names are data and are declared here once.
 */
public final class Programs {

    public static final String SIGN_ON = "COSGN00C";
    public static final String MAIN_MENU = "COMEN01C";
    public static final String ADMIN_MENU = "COADM01C";
    public static final String ACCOUNT_VIEW = "COACTVWC";
    public static final String ACCOUNT_UPDATE = "COACTUPC";
    public static final String CARD_LIST = "COCRDLIC";
    public static final String CARD_VIEW = "COCRDSLC";
    public static final String CARD_UPDATE = "COCRDUPC";
    public static final String TRANSACTION_LIST = "COTRN00C";
    public static final String TRANSACTION_VIEW = "COTRN01C";
    public static final String TRANSACTION_ADD = "COTRN02C";
    public static final String BILL_PAYMENT = "COBIL00C";
    public static final String REPORT_REQUEST = "CORPT00C";
    public static final String USER_LIST = "COUSR00C";
    public static final String USER_ADD = "COUSR01C";
    public static final String USER_UPDATE = "COUSR02C";
    public static final String USER_DELETE = "COUSR03C";

    private Programs() {
    }
}
