package carddemo.web.navigation;

/** Who may reach a route. */
public enum Access {
    /** Anyone, signed on or not. */
    OPEN,
    /** A signed-on user; anyone else is sent to the sign-on screen. */
    SIGNON,
    /** A signed-on administrator: the screen is offered on the administration menu only. */
    ADMIN
}
