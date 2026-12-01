package carddemo.web.billpayment;

/** How the bill payment screen responded to Enter. */
enum BillPaymentResponse {

    /** The form was filled in and is shown again. */
    PAGE_SHOWN,

    /**
     * The payment broke off because the transaction file could not be searched. The page is still
     * shown, but the session must end.
     */
    SESSION_ENDED
}
