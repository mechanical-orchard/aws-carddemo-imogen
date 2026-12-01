package carddemo.screens.cocrdupc;

import carddemo.harness.HarnessConfig;
import carddemo.harness.Keys;
import carddemo.harness.StartAt;
import com.mechanicalorchard.screentest.api.ScreenTest;
import com.mechanicalorchard.screentest.api.ScreenTestContext;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.TestTemplate;

/**
 * How Credit Card Update is left (COCRDUPC 0000-MAIN 435-476): F3 and its double F15 from every
 * state, to the main menu or to the card list that entered it; and the key after a save or a
 * failed save, which leaves for the caller when the card list was the last screen before this
 * one.
 */
@ScreenTest(config = HarnessConfig.class)
class CocrdupcExitScreenTest extends CocrdupcConversation {

    private static void press(ScreenTestContext screen, String key) {
        switch (key) {
            case "ENTER" -> screen.pressEnter();
            case "CLEAR" -> Keys.clear(screen);
            case "PA1" -> Keys.pa1(screen);
            case "PA2" -> Keys.pa2(screen);
            default -> screen.pressFunctionKey(key);
        }
    }

    /**
     * F3 on the prompt, entered from the menu, leads back to the main menu, with no message and
     * nothing typed; F15 does the same. Before anything is received: numbers typed on the prompt
     * are not looked up.
     */
    @TestTemplate
    void f3OnThePromptReturnsToTheMainMenu(ScreenTestContext screen) {
        openCardUpdate(screen);
        prompt().on(screen);

        screen.pressFunctionKey("F3");
        assertMainMenu(screen);

        choose(screen, "05");
        typeNumbers(screen, CARD_A.account(), CARD_A.number());
        screen.pressFunctionKey("F15");
        assertMainMenu(screen);
    }

    /**
     * F3 after a refused number and F3 on a shown card, entered from the menu, lead to the main
     * menu; the next arrival asks for both numbers again.
     */
    @TestTemplate
    void f3AfterARefusalAndOnAShownCardReturnsToTheMainMenu(ScreenTestContext screen) {
        openCardUpdate(screen);
        lookUp(screen, "ABC", CARD_A.number());
        asking("ABC", CARD_A.number()).message(ACCOUNT_REFUSED).on(screen);
        screen.pressFunctionKey("F3");
        assertMainMenu(screen);

        choose(screen, "05");
        prompt().on(screen);
        lookUp(screen, CARD_A);
        showing(CARD_A).on(screen);
        screen.pressFunctionKey("F3");
        assertMainMenu(screen);

        choose(screen, "05");
        prompt().on(screen);
    }

    /**
     * F3 on a refused page leaves at once for the main menu; so does F15 with a change typed on
     * a shown card. Nothing is edited and nothing written.
     */
    @TestTemplate
    void f3OnARefusedPageAndWithAChangeTypedLeavesWithoutEditing(ScreenTestContext screen) {
        Map<String, Map<String, String>> asSeeded = everyRecord();
        openCard(screen, CARD_A);
        screen.fillIn("EXPMON", "13");
        screen.pressEnter();
        refused(CARD_A).month("13").message(MONTH_REFUSED).on(screen);
        screen.pressFunctionKey("F3");
        assertMainMenu(screen);

        choose(screen, "05");
        lookUp(screen, CARD_A);
        showing(CARD_A).on(screen);
        screen.fillIn("CRDSTCD", "N");
        screen.pressFunctionKey("F15");
        assertMainMenu(screen);
        assertNothingWritten(asSeeded);
    }

    /**
     * F3 never saves: on the validated page, where F5 would have saved, it leaves for the main
     * menu and the record is as it was: still 'Y', CVV 045, 'Immanuel Kessler'. The card looked
     * up again shows 'Y'.
     */
    @TestTemplate
    void f3OnTheValidatedPageLeavesWithoutSaving(ScreenTestContext screen) {
        openCard(screen, CARD_A);
        screen.fillIn("CRDSTCD", "N");
        screen.pressEnter();
        validated(CARD_A).status("N").on(screen);

        screen.pressFunctionKey("F3");
        assertMainMenu(screen);
        assertOnFile(CARD_A);

        choose(screen, "05");
        prompt().on(screen);
        lookUp(screen, CARD_A);
        showing(CARD_A).on(screen);
        screen.assertField("CRDSTCD", "Y");
    }

    /**
     * F3 on the page of a save, entered from the menu, leads to the main menu, and the save
     * stays: the record holds the new status. The menu goes on working for the user who signed
     * on.
     */
    @TestTemplate
    void f3AfterASaveReturnsToTheMainMenu(ScreenTestContext screen) {
        openCard(screen, CARD_A);
        screen.fillIn("CRDSTCD", "N");
        screen.pressEnter();
        screen.pressFunctionKey("F5");
        saved(CARD_A).status("N").on(screen);

        screen.pressFunctionKey("F3");
        assertMainMenu(screen);
        assertSaved(screen, "9680294154603697", "00000000001", "IMMANUEL KESSLER", "2025-05-20", "N");

        choose(screen, "03");
        assertFirstPageOfTheCardList(screen);
    }

    /** F3 on the page of a failed save, entered from the menu, leads to the main menu. */
    @TestTemplate
    void f3AfterAFailedSaveReturnsToTheMainMenu(ScreenTestContext screen) throws Exception {
        openCard(screen, CARD_A);
        screen.fillIn("CRDSTCD", "N");
        screen.pressEnter();
        deleteCard(CARD_A.number());
        screen.pressFunctionKey("F5");
        failed(CARD_A).status("N").message(NOT_LOCKED).on(screen);

        screen.pressFunctionKey("F15");
        assertMainMenu(screen);
    }

    /**
     * F3 in a conversation that was started with nothing carried over leads to the main menu as
     * well: from the prompt, and after a card was looked up. Option 05 of that menu enters the
     * screen again.
     */
    @StartAt("CCUP")
    @TestTemplate
    void f3InAConversationStartedWithNothingLeadsToTheMainMenu(ScreenTestContext screen) {
        prompt().on(screen);
        screen.pressFunctionKey("F3");
        assertMainMenu(screen);

        choose(screen, "05");
        prompt().on(screen);
        lookUp(screen, CARD_B);
        showing(CARD_B).on(screen);
        screen.pressFunctionKey("F15");
        assertMainMenu(screen);
    }

    /**
     * Started with F3 and nothing carried over, the program shows no map of its own: the main
     * menu, with no message.
     */
    @StartAt(value = "CCUP", key = "F3")
    @TestTemplate
    void startedWithF3TheMainMenuIsShown(ScreenTestContext screen) {
        assertMainMenu(screen);
    }

    /** Started with F15, which is F3, and nothing carried over: the main menu. */
    @StartAt(value = "CCUP", key = "F15")
    @TestTemplate
    void startedWithF15TheMainMenuIsShown(ScreenTestContext screen) {
        assertMainMenu(screen);
    }

    /**
     * F3 on a card entered from the card list returns to the list: its first page, no filter, no
     * selection, no message; F15 does the same.
     */
    @TestTemplate
    void f3EnteredFromTheListReturnsToTheList(ScreenTestContext screen) {
        openFromTheList(screen, 2);
        showing(ROW_2).on(screen);
        screen.pressFunctionKey("F3");
        assertFirstPageOfTheCardList(screen);

        selectForUpdate(screen, 1);
        showing(ROW_1).on(screen);
        screen.pressFunctionKey("F15");
        assertFirstPageOfTheCardList(screen);
    }

    /**
     * The list forgets its page on the return: a card selected on the second page of the list,
     * then F3: the first page.
     */
    @TestTemplate
    void f3EnteredFromTheSecondPageOfTheListReturnsToItsFirstPage(ScreenTestContext screen) {
        openCardList(screen);
        screen.pressFunctionKey("F8");
        screen.assertScreenId("COCRDLIC");
        screen.assertField("PAGENO", "2");
        selectForUpdate(screen, 3);
        showing(CARDS.get(9)).on(screen);

        screen.pressFunctionKey("F3");
        assertFirstPageOfTheCardList(screen);
    }

    /**
     * F3 on a refused page and on the validated page of a card entered from the list returns to
     * the list without saving.
     */
    @TestTemplate
    void f3EnteredFromTheListOnARefusedOrValidatedPageReturnsWithoutSaving(ScreenTestContext screen) {
        openFromTheList(screen, 2);
        screen.fillIn("EXPMON", "13");
        screen.pressEnter();
        refused(ROW_2).month("13").message(MONTH_REFUSED).on(screen);
        screen.pressFunctionKey("F3");
        assertFirstPageOfTheCardList(screen);

        selectForUpdate(screen, 2);
        screen.fillIn("EXPMON", "08");
        screen.pressEnter();
        validated(ROW_2).month("08").on(screen);
        screen.pressFunctionKey("F3");
        assertFirstPageOfTheCardList(screen);
        assertOnFile(ROW_2);
    }

    /**
     * After a save in a conversation entered from the card list, Enter returns to the list
     * instead of asking for another card; the record holds the change.
     */
    @TestTemplate
    void afterASaveEnteredFromTheListEnterReturnsToTheList(ScreenTestContext screen) {
        openFromTheList(screen, 2);
        screen.fillIn("EXPMON", "08");
        screen.pressEnter();
        validated(ROW_2).month("08").on(screen);
        screen.pressFunctionKey("F5");
        saved(ROW_2).month("08").on(screen);

        screen.pressEnter();
        assertFirstPageOfTheCardList(screen);
        assertSaved(screen, "0683586198171516", "00000000027", "WARD JONES", "2025-08-13", "Y");
    }

    /**
     * After a save entered from the list every key returns to the list, and the key pressed is
     * the list's key on arrival: F5, F12 and F2 are an Enter to the list, which shows its first
     * page with no message. No key saves a second time.
     */
    @TestTemplate
    void afterASaveEnteredFromTheListEveryKeyReturnsToTheList(ScreenTestContext screen) {
        openCardList(screen);
        String month = "07";
        for (String key : List.of("F5", "F12", "F2", "F3")) {
            selectForUpdate(screen, 2);
            month = String.format("%02d", Integer.parseInt(month) + 1);
            screen.fillIn("EXPMON", month);
            screen.pressEnter();
            screen.pressFunctionKey("F5");
            saved(ROW_2).month(month).on(screen);

            screen.pressFunctionKey(key);
            assertFirstPageOfTheCardList(screen);
        }
        assertSaved(screen, "0683586198171516", "00000000027", "WARD JONES", "2025-11-13", "Y");
    }

    /**
     * After a save entered from the list, F7 returns to the list too, and the list answers its
     * own F7 on a first page: 'NO PREVIOUS PAGES TO DISPLAY'.
     */
    @TestTemplate
    void afterASaveEnteredFromTheListF7IsTheListsOwnF7(ScreenTestContext screen) {
        openFromTheList(screen, 2);
        screen.fillIn("CRDSTCD", "N");
        screen.pressEnter();
        screen.pressFunctionKey("F5");
        saved(ROW_2).status("N").on(screen);

        screen.pressFunctionKey("F7");
        List<Card> rows = List.of(CARDS.get(0), ROW_2.withStatus("N"), CARDS.get(2), CARDS.get(3), CARDS.get(4),
                CARDS.get(5), CARDS.get(6));
        assertFirstPageOfTheCardList(screen, rows, "NO PREVIOUS PAGES TO DISPLAY");
    }

    /**
     * After a failed save in a conversation entered from the list every key returns to the
     * list; numbers typed into the two open fields of that page are not received. The deleted
     * card is no longer on the list.
     */
    @TestTemplate
    void afterAFailedSaveEnteredFromTheListEveryKeyReturnsToTheList(ScreenTestContext screen) throws Exception {
        openFromTheList(screen, 2);
        screen.fillIn("CRDSTCD", "N");
        screen.pressEnter();
        validated(ROW_2).status("N").on(screen);
        deleteCard(ROW_2.number());
        screen.pressFunctionKey("F5");
        failed(ROW_2).status("N").message(NOT_LOCKED).on(screen);

        typeNumbers(screen, CARD_B.account(), CARD_B.number());
        screen.pressEnter();
        List<Card> rows = List.of(CARDS.get(0), CARDS.get(2), CARDS.get(3), CARDS.get(4), CARDS.get(5), CARDS.get(6),
                CARDS.get(7));
        assertFirstPageOfTheCardList(screen, rows, NO_MESSAGE);

        selectForUpdate(screen, 1);
        screen.fillIn("CRDSTCD", "N");
        screen.pressEnter();
        deleteCard(ROW_1.number());
        screen.pressFunctionKey("F5");
        failed(ROW_1).status("N").message(NOT_LOCKED).on(screen);
        screen.pressFunctionKey("F5");
        assertFirstPageOfTheCardList(screen, CARDS.subList(2, 9), NO_MESSAGE);
    }

    /**
     * The same after a rewrite the file refused: 'Update of record failed' in a conversation
     * entered from the list, then any key: the card list, the card on it unchanged.
     */
    @TestTemplate
    void afterARefusedRewriteEnteredFromTheListAnyKeyReturnsToTheList(ScreenTestContext screen) {
        openFromTheList(screen, 2);
        screen.fillIn("CRDSTCD", "N");
        screen.pressEnter();
        validated(ROW_2).status("N").on(screen);

        letNobodyWriteTheCardFile();
        try {
            screen.pressFunctionKey("F5");
            failed(ROW_2).status("N").message(UPDATE_FAILED).on(screen);
            screen.pressFunctionKey("F12");
            assertFirstPageOfTheCardList(screen);
        } finally {
            letTheCardFileBeWrittenAgain();
        }
        assertOnFile(ROW_2);
    }

    /**
     * Entered from the menu after the card list was the last screen left, the key after a save
     * leaves for the main menu instead of asking for the next card. On the next visit, the last
     * screen left being this one, the key after a save asks for the next card.
     */
    @TestTemplate
    void afterASaveFollowingAVisitToTheListEnterLeavesForTheMainMenu(ScreenTestContext screen) {
        openCardList(screen);
        screen.pressFunctionKey("F3");
        assertMainMenu(screen);
        choose(screen, "05");
        prompt().on(screen);
        lookUp(screen, CARD_A);
        screen.fillIn("EXPMON", "06");
        screen.pressEnter();
        screen.pressFunctionKey("F5");
        saved(CARD_A).month("06").on(screen);

        screen.pressEnter();
        assertMainMenu(screen);
        assertSaved(screen, "9680294154603697", "00000000001", "IMMANUEL KESSLER", "2025-06-20", "Y");

        choose(screen, "05");
        prompt().on(screen);
        lookUp(screen, CARD_B);
        screen.fillIn("EXPMON", "09");
        screen.pressEnter();
        screen.pressFunctionKey("F5");
        saved(CARD_B).month("09").on(screen);
        screen.pressEnter();
        prompt().on(screen);
    }

    /**
     * The same after a failed save, and for a key the program does not use: following a visit
     * to the card list, F2 on the page of a failed save leaves for the main menu.
     */
    @TestTemplate
    void afterAFailedSaveFollowingAVisitToTheListAnyKeyLeavesForTheMainMenu(ScreenTestContext screen)
            throws Exception {
        openCardList(screen);
        screen.pressFunctionKey("F3");
        assertMainMenu(screen);
        choose(screen, "05");
        lookUp(screen, CARD_A);
        screen.fillIn("CRDSTCD", "N");
        screen.pressEnter();
        deleteCard(CARD_A.number());
        screen.pressFunctionKey("F5");
        failed(CARD_A).status("N").message(NOT_LOCKED).on(screen);

        screen.pressFunctionKey("F2");
        assertMainMenu(screen);
    }

    /**
     * With nobody signed on: the card list started with nothing carried over, F3 to the menu,
     * option 05, a save, then F2: the main menu.
     */
    @StartAt("CCLI")
    @TestTemplate
    void afterASaveFollowingACardListStartedWithNothingAnyKeyLeavesForTheMainMenu(ScreenTestContext screen) {
        assertFirstPageOfTheCardList(screen);
        screen.pressFunctionKey("F3");
        assertMainMenu(screen);
        choose(screen, "05");
        lookUp(screen, CARD_A);
        screen.fillIn("EXPMON", "06");
        screen.pressEnter();
        screen.pressFunctionKey("F5");
        saved(CARD_A).month("06").on(screen);

        screen.pressFunctionKey("F2");
        assertMainMenu(screen);
    }

    /**
     * Clear and PA1 after a save entered from the list return to the list like any other key.
     */
    @TestTemplate
    void afterASaveEnteredFromTheListClearAndPa1ReturnToTheList(ScreenTestContext screen) {
        openCardList(screen);
        String month = "07";
        for (String key : List.of("CLEAR", "PA1")) {
            selectForUpdate(screen, 2);
            month = String.format("%02d", Integer.parseInt(month) + 1);
            screen.fillIn("EXPMON", month);
            screen.pressEnter();
            screen.pressFunctionKey("F5");
            saved(ROW_2).month(month).on(screen);

            press(screen, key);
            assertFirstPageOfTheCardList(screen);
        }
        assertSaved(screen, "0683586198171516", "00000000027", "WARD JONES", "2025-09-13", "Y");
    }
}
