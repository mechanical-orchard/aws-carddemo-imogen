package carddemo.web.demo;

import carddemo.web.screen.Field;
import java.util.List;

/** The fields of the demonstration page: those of the Card Update map (COCRDUP, map CCRDUPA). */
public final class DemoForm {

    public final Field account = Field.output("ACCTSID", 11).initialCursor();
    public final Field cardNumber = Field.input("CARDSID", 16);
    public final Field name = Field.input("CRDNAME", 50);
    public final Field active = Field.input("CRDSTCD", 1);
    public final Field expiryMonth = Field.input("EXPMON", 2).rightJustified();
    public final Field expiryYear = Field.input("EXPYEAR", 4).rightJustified();
    public final Field expiryDay = Field.output("EXPDAY", 2).rightJustified().dark();
    public final Field info = Field.output("INFOMSG", 40);
    public final Field keys = Field.output("FKEYS", 21).initial("ENTER=Process F3=Exit");
    public final Field confirmKeys = Field.output("FKEYSC", 18).initial("F5=Save F12=Cancel").dark();

    /** Every field, in map order. */
    public List<Field> fields() {
        return List.of(account, cardNumber, name, active, expiryMonth, expiryYear, expiryDay, info, keys, confirmKeys);
    }
}
