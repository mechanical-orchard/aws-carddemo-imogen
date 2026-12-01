package carddemo.web.accountview;

/** How the screen responds to a key press. */
enum AccountViewResponse {
    /** The form and the page are filled: this screen is shown again. */
    PAGE_SHOWN,
    /** The request ended abnormally and shows only its abend report. */
    ABNORMAL_END
}
