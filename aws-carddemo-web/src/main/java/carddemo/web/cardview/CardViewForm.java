package carddemo.web.cardview;

import carddemo.web.screen.Field;
import java.util.List;

/**
 * The fields of the card view page besides those every page has: the account number and
 * the card number, the two fields a user types into, four fields of the card, the information
 * line and the key line.
 */
public final class CardViewForm {

    public final Field accountNumber = Field.input("ACCTSID", 11).initialCursor();
    public final Field cardNumber = Field.input("CARDSID", 16);

    public final Field embossedName = Field.output("CRDNAME", 50);
    public final Field activeStatus = Field.output("CRDSTCD", 1);
    public final Field expiryMonth = Field.output("EXPMON", 2);
    public final Field expiryYear = Field.output("EXPYEAR", 4);

    public final Field infoMessage = Field.output("INFOMSG", 40);

    /** The key line is a field of this page; the screen never changes its text. */
    public final Field keyLine = Field.output("FKEYS", 75).initial("ENTER=Search Cards  F3=Exit");

    /** Every field, in the order of the page. */
    public List<Field> fields() {
        return List.of(accountNumber, cardNumber, embossedName, activeStatus, expiryMonth, expiryYear,
                infoMessage, keyLine);
    }
}
