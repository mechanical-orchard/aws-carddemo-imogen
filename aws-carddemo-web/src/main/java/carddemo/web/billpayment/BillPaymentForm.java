package carddemo.web.billpayment;

import carddemo.web.screen.Field;
import java.util.List;

/**
 * The fields of the bill payment screen, apart from the header and message line every screen
 * shares: the account number, the balance and the confirmation.
 *
 * <p>The balance is display only; the user can always type into the other two. What the user
 * types is not adjusted: each field arrives as typed, padded on the right with spaces, or empty
 * (never filled in) when nothing was typed.
 */
public final class BillPaymentForm {

    public final Field accountNumber = Field.input("ACTIDIN", 11).initialCursor();
    public final Field balance = Field.output("CURBAL", 14);
    public final Field confirmation = Field.input("CONFIRM", 1);

    /** Every field, in the order they appear on the screen. */
    public List<Field> fields() {
        return List.of(accountNumber, balance, confirmation);
    }
}
