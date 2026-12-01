package carddemo.web.access;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpSession;
import java.io.Serializable;
import java.util.Optional;

/**
 * The user a session belongs to. The sign-on screen puts it in the session and every later screen
 * finds it there.
 *
 * @param id the user id as the sign-on screen stores it: upper case, eight characters; empty for
 *     {@link #WITHOUT_USER_ID}
 * @param type the user's type
 */
public record SignedOnUser(String id, UserType type) implements Serializable {

    /**
     * The user of a session nobody signed on to. The account and card screens (Account View, Account
     * Update, the card list, Card View, Card Update) work with nobody signed on, and when one of them
     * goes to a screen that needs a sign-on, the user arrives there as a regular user without a user
     * id. {@link carddemo.web.navigation.Navigation#transfer} starts the session of this user; no
     * screen does. As in the original.
     */
    public static final SignedOnUser WITHOUT_USER_ID = new SignedOnUser("", UserType.USER);

    private static final String ATTRIBUTE = "carddemo.user";

    /** The user signed on in the session of the request, if any. */
    public static Optional<SignedOnUser> of(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        return session != null && session.getAttribute(ATTRIBUTE) instanceof SignedOnUser user
                ? Optional.of(user) : Optional.empty();
    }

    /**
     * Signs the user on. Whatever session the browser had is ended and a new one, with a new
     * session id, is started for the user.
     */
    public static void signOn(HttpServletRequest request, SignedOnUser user) {
        signOff(request);
        request.getSession(true).setAttribute(ATTRIBUTE, user);
    }

    /**
     * Makes the user of the session a regular user, keeping the user id and the session. The account
     * and card screens call this before they go to another screen, whoever signed on, so an
     * administrator who passes through one of them continues as a regular user. The original does
     * this, and the screens are compared with it. A regular user stays as is; with nobody signed on
     * there is nothing to change.
     */
    public static void becomeRegularUser(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        of(request).filter(user -> !user.type().isUser())
                .ifPresent(user -> session.setAttribute(ATTRIBUTE, new SignedOnUser(user.id(), UserType.USER)));
    }

    /** Ends the session of the request: its cookie no longer opens anything. */
    public static void signOff(HttpServletRequest request) {
        HttpSession session = request.getSession(false);
        if (session != null) {
            session.invalidate();
        }
    }
}
