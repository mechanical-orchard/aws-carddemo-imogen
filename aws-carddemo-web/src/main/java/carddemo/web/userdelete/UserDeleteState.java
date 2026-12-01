package carddemo.web.userdelete;

import carddemo.web.records.UserRecord;

/**
 * What a page of the screen carries until it comes back: the caller, and the three display
 * fields as the page showed them. On a terminal the display fields come back with every key,
 * so they are shown again unchanged unless the screen changes them. A web page sends back
 * only what can be typed into, so the three values travel here instead.
 *
 * <p>A page that carries this was shown by this screen, so the key pressed on it is a key of
 * the screen. The screen does not remember whether a user was looked up or which one: the user
 * a key works on is the one whose id comes back in the user id field.
 *
 * @param caller the program name of the screen the user came from, where F3 returns to; blank
 *     when none is named
 * @param firstName what the first name field shows, as stored in the user file; empty when the
 *     field shows nothing
 * @param lastName what the last name field shows
 * @param userType what the user type field shows
 */
public record UserDeleteState(String caller, String firstName, String lastName, String userType) {

    /** The state on arrival from another screen: nothing in the three display fields. */
    static UserDeleteState handedOver(String caller) {
        return new UserDeleteState(caller, "", "", "");
    }

    /** The same caller, with nothing in the three display fields. */
    UserDeleteState withoutUser() {
        return handedOver(caller);
    }

    /**
     * The same caller, with the three display fields filled from the user as stored. Nothing
     * else of the user is taken: the password is shown nowhere.
     */
    UserDeleteState withUser(UserRecord user) {
        return new UserDeleteState(caller, user.getFirstName(), user.getLastName(), user.getType());
    }
}
