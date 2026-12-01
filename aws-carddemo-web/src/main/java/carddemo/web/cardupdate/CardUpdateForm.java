package carddemo.web.cardupdate;

import carddemo.web.screen.Field;
import java.util.List;

/**
 * The fields of the card update form: the account number and the card number, the four details
 * of the card, the day of the expiry date that nobody sees, the information line and the two
 * key lines.
 *
 * <p>The protection declared here is only where each field starts from: the screen sets the
 * protection of the six typed fields on every page, and opens the information line and, on one
 * page, the second key line.
 */
public final class CardUpdateForm {

    /** Starts protected and with the cursor; the screen opens it while it asks for the two numbers. */
    public final Field accountNumber = Field.output("ACCTSID", 11).initialCursor();
    public final Field cardNumber = Field.input("CARDSID", 16);

    public final Field embossedName = Field.input("CRDNAME", 50);
    public final Field activeStatus = Field.input("CRDSTCD", 1);
    public final Field expiryMonth = Field.input("EXPMON", 2).rightJustified();
    public final Field expiryYear = Field.input("EXPYEAR", 4).rightJustified();

    /** Hidden and protected on every page. */
    public final Field expiryDay = Field.output("EXPDAY", 2).rightJustified().dark();

    public final Field informationLine = Field.output("INFOMSG", 40);

    /** The two key lines are fields of this form; the screen never changes their text. */
    public final Field keyLine = Field.output("FKEYS", 21).initial("ENTER=Process F3=Exit");
    public final Field saveKeyLine = Field.output("FKEYSC", 18).dark().initial("F5=Save F12=Cancel");

    /** Every field, in the order of the form. */
    public List<Field> fields() {
        return List.of(accountNumber, cardNumber, embossedName, activeStatus, expiryMonth, expiryYear, expiryDay,
                informationLine, keyLine, saveKeyLine);
    }

    Field of(CardField field) {
        return switch (field) {
            case ACCOUNT_NUMBER -> accountNumber;
            case CARD_NUMBER -> cardNumber;
            case NAME -> embossedName;
            case STATUS -> activeStatus;
            case EXPIRY_MONTH -> expiryMonth;
            case EXPIRY_YEAR -> expiryYear;
        };
    }
}
