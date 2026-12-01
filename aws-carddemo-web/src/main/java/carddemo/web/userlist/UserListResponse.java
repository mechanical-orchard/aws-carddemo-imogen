package carddemo.web.userlist;

import carddemo.web.userlist.UserList.NextScreen;

/**
 * How one key press on the user list ended.
 *
 * @param nextScreen the screen to go to, or null when the list is shown
 * @param endedAbnormally true when the request ended abnormally after it showed the page: the
 *     page stays, and carries nothing for a next key
 */
record UserListResponse(NextScreen nextScreen, boolean endedAbnormally) {

    /** The list is shown, and its page carries what the next key needs. */
    static final UserListResponse PAGE_SHOWN = new UserListResponse(null, false);

    static final UserListResponse ENDED_ABNORMALLY = new UserListResponse(null, true);
}
