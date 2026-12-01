package carddemo.screens.cousr02c;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import org.junit.jupiter.api.TestTemplate;

/**
 * The state of the page of the form that updates a user (map COUSR2A as COUSR02C sends it): the
 * same five fields open for typing and the same seven protected in every answer, the password
 * dark in every answer, the header built anew at every send, one message per answer, and the
 * fields each answer leaves on the page.
 */
@ScreenTest(config = HarnessConfig.class)
class Cousr02cPageScreenTest extends Cousr02cConversation {

    private static final Shown ARJUN_KUMAR = AJITH_KUMAR.withFirstName("ARJUN");

    /**
     * Protection never changes, and the header is built anew at every send: the empty form, the
     * fetched form, the answers 'User ID NOT found...', 'User ID can NOT be empty...', 'Please
     * modify to update ...' and 'User USER0002 has been updated ...', the form after F4, after
     * an invalid key and after Clear each show CU02, COUSR02C, the titles, date and time, the
     * user id, the names, the password and the type open for typing, and the header and the
     * message line protected. In particular the user id can be typed over after a fetch and
     * after a save.
     */
    @TestTemplate
    void protectionAndHeaderAreTheSameInEveryAnswer(ScreenTestContext screen) {
        openForm(screen);
        assertForm(screen, BLANK, NO_MESSAGE);

        fetch(screen, "NOUSER01");
        assertForm(screen, idOnly("NOUSER01"), NOT_FOUND);

        screen.clearField("USRIDIN");
        screen.pressEnter();
        assertForm(screen, BLANK, USER_ID_EMPTY);

        fetch(screen, "USER0002");
        assertForm(screen, AJITH_KUMAR, PRESS_F5);

        screen.pressFunctionKey("F5");
        assertForm(screen, AJITH_KUMAR, NOTHING_MODIFIED);

        screen.fillIn("FNAME", "ARJUN");
        screen.pressFunctionKey("F5");
        assertForm(screen, ARJUN_KUMAR, USER0002_UPDATED);

        screen.pressFunctionKey("F10");
        assertForm(screen, ARJUN_KUMAR, INVALID_KEY);

        screen.pressFunctionKey("F4");
        assertForm(screen, BLANK, NO_MESSAGE);

        Keys.clear(screen);
        assertForm(screen, BLANK, INVALID_KEY);
        assertSampleUsersExcept(USER0002.withFirstName("ARJUN"));
    }

    /**
     * Each refusal of F5 leaves the same protection: under 'First Name can NOT be empty...',
     * 'Last Name can NOT be empty...', 'Password can NOT be empty...' and 'User Type can NOT be
     * empty...' the five fields are open for typing and no other is; the field refused is
     * blank and nothing else on the page differs from what was sent.
     */
    @TestTemplate
    void everyRefusalLeavesTheFiveFieldsOpenForTyping(ScreenTestContext screen) {
        openFormWithUser0002(screen);

        screen.clearField("FNAME");
        screen.pressFunctionKey("F5");
        assertForm(screen, AJITH_KUMAR.withFirstName(""), FIRST_NAME_EMPTY);

        screen.fillIn("FNAME", "AJITH");
        screen.clearField("LNAME");
        screen.pressFunctionKey("F5");
        assertForm(screen, AJITH_KUMAR.withLastName(""), LAST_NAME_EMPTY);

        screen.fillIn("LNAME", "KUMAR");
        screen.clearField("PASSWD");
        screen.pressFunctionKey("F5");
        assertForm(screen, AJITH_KUMAR, PASSWORD_EMPTY);

        screen.fillIn("PASSWD", "PASSWORD");
        screen.clearField("USRTYPE");
        screen.pressFunctionKey("F5");
        assertForm(screen, AJITH_KUMAR.withType(""), USER_TYPE_EMPTY);

        screen.fillIn("USRTYPE", "U");
        screen.pressFunctionKey("F5");
        assertForm(screen, AJITH_KUMAR, NOTHING_MODIFIED);
        assertNothingWritten();
    }

    /**
     * The password is never shown and comes back untouched: after the fetch of USER0002 the
     * screen shows nothing of PASSWORD; ARJUN saved with the password not touched keeps PASSWORD
     * in the record; NEWPASS1 typed is shown on no page, survives an invalid key and is saved by
     * the next F5.
     */
    @TestTemplate
    void thePasswordIsNeverShownAndComesBackUntouched(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        assertNotOnScreen(screen, "PASSWORD");

        screen.fillIn("FNAME", "ARJUN");
        screen.pressFunctionKey("F5");
        assertForm(screen, ARJUN_KUMAR, USER0002_UPDATED);
        assertNotOnScreen(screen, "PASSWORD");
        assertSampleUsersExcept(USER0002.withFirstName("ARJUN"));

        screen.fillIn("PASSWD", "NEWPASS1");
        screen.pressFunctionKey("F1");
        assertForm(screen, ARJUN_KUMAR, INVALID_KEY);
        assertNotOnScreen(screen, "NEWPASS1");

        screen.pressFunctionKey("F5");
        assertForm(screen, ARJUN_KUMAR, USER0002_UPDATED);
        assertNotOnScreen(screen, "NEWPASS1");
        assertSampleUsersExcept(USER0002.withFirstName("ARJUN").withPassword("NEWPASS1"));
    }

    /**
     * A message lasts for one answer, and each answer has one: after 'User USER0002 has been
     * updated ...', Enter shows 'Press PF5 key to save your updates ...' with no trace of the
     * success message; F4 shows none; NOUSER01 and Enter 'User ID NOT found...'; USER0002 and
     * Enter the fetch message again.
     */
    @TestTemplate
    void aMessageLastsForOneAnswer(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        screen.fillIn("FNAME", "ARJUN");
        screen.pressFunctionKey("F5");
        assertForm(screen, ARJUN_KUMAR, USER0002_UPDATED);

        screen.pressEnter();
        assertForm(screen, ARJUN_KUMAR, PRESS_F5);
        assertNotOnScreen(screen, "has been updated");

        screen.pressFunctionKey("F4");
        assertForm(screen, BLANK, NO_MESSAGE);
        assertNotOnScreen(screen, "Press PF5");

        fetch(screen, "NOUSER01");
        assertForm(screen, idOnly("NOUSER01"), NOT_FOUND);

        fetch(screen, "USER0002");
        assertForm(screen, ARJUN_KUMAR, PRESS_F5);
        assertNotOnScreen(screen, "NOT found");
    }

    /**
     * A fetch ends on the filled form with its message, never on that message over blank fields:
     * the answer to Enter with USER0003 shows LAURITZ, ALME and U beside 'Press PF5 key to save
     * your updates ...'.
     */
    @TestTemplate
    void aFetchEndsOnTheFilledFormWithItsMessage(ScreenTestContext screen) {
        openForm(screen);

        fetch(screen, "USER0003");

        assertForm(screen, LAURITZ_ALME, PRESS_F5);
        assertNothingWritten();
    }

    /**
     * The success message names the id up to its first space: 'User AB has been updated ...'
     * for the record AB; 'User A has been updated ...' for the record whose key is 'A B', which
     * is the record rewritten; and 'User  has been updated ...' with no id for the record whose
     * key starts with a space.
     */
    @TestTemplate
    void theSuccessMessageNamesTheIdUpToItsFirstSpace(ScreenTestContext screen) {
        Person shortId = new Person("AB", "SHORT", "ID", "PASSWORD", "U");
        Person spaced = new Person("A B", "SPACE", "ID", "PASSWORD", "U");
        Person leading = new Person(" LEADING", "LEAD", "SPACE", "PASSWORD", "U");
        reseed(data -> sampleUsersAnd(data, shortId, spaced, leading));
        openForm(screen);

        fetch(screen, "AB");
        assertForm(screen, shownOf(shortId), PRESS_F5);
        screen.fillIn("FNAME", "LONG");
        screen.pressFunctionKey("F5");
        assertForm(screen, shownOf(shortId).withFirstName("LONG"), "User AB has been updated ...");
        assertRecordIs(shortId.withFirstName("LONG"));

        fetch(screen, "A B");
        assertForm(screen, shownOf(spaced), PRESS_F5);
        screen.fillIn("FNAME", "SPACED");
        screen.pressFunctionKey("F5");
        assertForm(screen, shownOf(spaced).withFirstName("SPACED"), "User A has been updated ...");
        assertRecordIs(spaced.withFirstName("SPACED"));
        assertNoRecord("A");

        fetch(screen, " LEADING");
        assertForm(screen, shownOf(leading), PRESS_F5);
        screen.fillIn("FNAME", "LED");
        screen.pressFunctionKey("F5");
        assertForm(screen, shownOf(leading).withFirstName("LED"), "User  has been updated ...");
        assertRecordIs(leading.withFirstName("LED"));
        assertRecordIs(USER0002);
    }

    /**
     * A save does not clear the form: the saved values stay on the page for the next change.
     * After ARJUN is saved the page keeps USER0002, ARJUN, KUMAR and U; KUMARAN typed and F5 at
     * once are answered 'User USER0002 has been updated ...' again, and the record holds both
     * changes.
     */
    @TestTemplate
    void aSaveKeepsTheFormForTheNextChange(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        screen.fillIn("FNAME", "ARJUN");
        screen.pressFunctionKey("F5");
        assertForm(screen, ARJUN_KUMAR, USER0002_UPDATED);

        screen.fillIn("LNAME", "KUMARAN");
        screen.pressFunctionKey("F5");

        assertForm(screen, new Shown("USER0002", "ARJUN", "KUMARAN", "U"), USER0002_UPDATED);
        assertSampleUsersExcept(new Person("USER0002", "ARJUN", "KUMARAN", "PASSWORD", "U"));
    }

    /**
     * An invalid key leaves the page as it was sent wherever the typing was: with USER0002
     * fetched and X typed in the last name, F1 shows the invalid-key message beside USER0002,
     * AJITH, X and U.
     */
    @TestTemplate
    void anInvalidKeyAfterTypingInTheLastNameKeepsThePage(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        screen.fillIn("LNAME", "X");

        screen.pressFunctionKey("F1");

        assertForm(screen, AJITH_KUMAR.withLastName("X"), INVALID_KEY);
        assertNothingWritten();
    }

    /**
     * The answers after which two fields are marked for the cursor show the same page as any
     * other: 'Unable to Update User...' for an id that is not on file keeps the five fields as
     * sent and open for typing, and Enter afterward is answered 'User ID NOT found...'.
     */
    @TestTemplate
    void unableToUpdateForAnIdNotOnFileKeepsThePageAsSent(ScreenTestContext screen) {
        openFormWithUser0002(screen);
        type(screen, "NOUSER01", "ARJUN", null, null, null);

        screen.pressFunctionKey("F5");
        assertForm(screen, ARJUN_KUMAR.withId("NOUSER01"), UNABLE_TO_UPDATE);
        assertNothingWritten();

        screen.pressEnter();
        assertForm(screen, idOnly("NOUSER01"), NOT_FOUND);
        assertNothingWritten();
    }
}
