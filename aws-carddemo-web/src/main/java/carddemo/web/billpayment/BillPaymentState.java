package carddemo.web.billpayment;

/**
 * What a bill payment page carries until it comes back: the screen to return to, and the balance
 * it shows.
 *
 * <p>The user cannot type into the balance field, and a web page sends back only fields that can
 * be typed into. The original terminal sent the balance back with every key. So a response that
 * does not set the balance shows the old one again, even next to a different account number.
 * The page carries the balance to do the same.
 *
 * <p>Nothing else is remembered: not which account was looked up, and not that a confirmation was
 * asked for. Each key press works on the account whose number is in the account number field.
 *
 * @param caller the program name of the screen the user came from, where F3 returns to; blank
 *     when there was none
 * @param balance what the balance field shows; empty when it shows nothing
 */
public record BillPaymentState(String caller, String balance) {
}
