package carddemo.web.access;

import java.io.Serializable;

/**
 * The type of a user: the one character the user file stores for it, carried as it is stored,
 * whatever it is. Two questions are asked of it: {@link #isAdmin()} and {@link #isUser()}.
 *
 * @param code the one character stored in the user file
 */
public record UserType(char code) implements Serializable {

    /** An administrator, who works from the administration menu. */
    public static final UserType ADMIN = new UserType('A');

    /** A regular user, who works from the main menu. */
    public static final UserType USER = new UserType('U');

    /**
     * The type for the code read from the user file: its character, unchanged. A code that is
     * missing is a space.
     */
    public static UserType of(String code) {
        return new UserType(code == null || code.isEmpty() ? ' ' : code.charAt(0));
    }

    /** True when the code is {@code A}. */
    public boolean isAdmin() {
        return code == ADMIN.code;
    }

    /** True when the code is {@code U}. A code that is neither {@code A} nor {@code U} is neither type. */
    public boolean isUser() {
        return code == USER.code;
    }

    /**
     * The program name of the menu a user of this type starts from: the administration menu for an
     * administrator, the main menu for every other code.
     */
    public String menuScreen() {
        return isAdmin() ? "COADM01C" : "COMEN01C";
    }
}
