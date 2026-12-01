package carddemo.web.cardview;

/** How the screen responds to an arrival or a key press. */
enum CardViewResponse {
    /** The form and the page are filled: this screen is shown. */
    PAGE_SHOWN,
    /** The request ended abnormally and shows only its abend report. */
    ABNORMAL_END
}
