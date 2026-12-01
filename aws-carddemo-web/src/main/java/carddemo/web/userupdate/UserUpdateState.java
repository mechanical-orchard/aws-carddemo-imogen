package carddemo.web.userupdate;

/**
 * What a page of the screen carries until it comes back. A page that carries this was shown by
 * this screen, so the key pressed on it is a key of the screen.
 *
 * <p>The screen remembers nothing else between two key presses. It does not know whether a user
 * was looked up, which one, or what it showed last: the user a key works on is the one whose
 * id comes back in the user id field, and the values a save writes are the ones that come back
 * in the four other fields. So there is no looked-up user here to compare a save with, and a
 * save is not rejected for naming a different user from the one the page showed.
 *
 * @param caller the program name of the screen the user came from, where F3 returns to; blank
 *     when none is named
 */
public record UserUpdateState(String caller) {
}
