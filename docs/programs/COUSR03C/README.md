# COUSR03C: delete a user

The Delete User screen removes a user of the application. An administrator types a user id, presses
Enter to see the first name, last name and type stored for it, and presses F5 to delete the record.
It replaces the CICS program `COUSR03C` (transaction `CU03`) and its map `COUSR3A` of mapset
`COUSR03`.

## URL and access

`/admin/users/delete`, for administrators only: a signed-on user whose stored type is `A`. Asked
for with nobody signed on, it redirects to the sign-on screen, which answers the key of the
request, as the original transfers to `COSGN00C` when started without a communication area. It is
reached:

- from the admin menu (`COADM01C`), option 4: the empty form, no message;
- from the user list (`COUSR00C`), `D` or `d` typed beside a row: the form with that user already
  read and `Press PF5 key to delete this user ...`; nothing is deleted on the way;
- by opening the address: the empty form, as from the admin menu.

## Keys

| Key | What it does |
|---|---|
| Enter | Reads the user whose id is in the field and shows first name, last name and type. |
| F3 | Back to the screen the user came from, the user list or the admin menu. Deletes nothing. |
| F4 | Empties the four fields and the message. Reads and deletes nothing. |
| F5 | Deletes the user whose id is in the field, at once: no confirmation is asked, and no Enter is needed before. |
| F12 | To the admin menu, wherever the user came from. The key legend of the map does not name it. |
| Any other | The page again with `Invalid key pressed. Please see below...`. |

F3 and F12 hand over nothing of the form. A function key pressed without a modifier posts the form.

## Fields and validation

`User ID` (`USRIDIN`, eight characters) is the only field that can be typed into, on every page.
First name, last name and user type are protected and only show the user that was read. No field
is ever marked in error, and the cursor is always in the user id.

| Field | Rule | Message |
|---|---|---|
| User ID | Enter or F5: not empty and not all spaces. It is the only check. The names stay as shown. | `User ID can NOT be empty...` (error) |
| User ID | Enter: on file, by the exact key as typed. No trimming, no upper-casing; a short id is no prefix, a space in front is part of the key. Not found: the names are blanked. | `User ID NOT found...` (error) |
| User ID | Enter: found. | `Press PF5 key to delete this user ...` (information) |
| User ID | Enter: the user file cannot be read. The names are blanked. | `Unable to lookup User...` (error) |
| User ID | F5: read and deleted. The four fields are emptied; the message names the id up to its first space. | `User USER0002 has been deleted ...` (success) |
| User ID | F5: not on file, or the file cannot be read or changed. The page stays as it was sent. | `Unable to Update User...` (error) |

What F5 deletes is the id in the field when the key is pressed, not the user shown. An id typed
over a fetched one deletes that other user while the page still shows the first one's names, as in
the original (`DELETE-USER-INFO` reads by `USRIDINI`). Nothing is compared with what the page
showed, and no rule protects the signed-on administrator's own record or the last administrator.
An answer that does not store into the three names shows them as the page before it did: after an
invalid key or an empty id, the names of the user read earlier are still there.

## Reads and writes

The user file `USRSEC` (record layout `CSUSR01Y`, 80 bytes, key: the user id), and nothing else.
Enter reads one record by its full key. F5 reads the record for update and deletes it in one unit
of work. The password is read with the record and appears on no page. Deleting the record of the
signed-on administrator ends no session; that user is unknown from the next sign-on.

## Known differences from the original

Below, "the original" is the COBOL program and "the source" is its COBOL text.

- **Who may open it.** The original program asks nothing about the user: others are kept out only
  because the screens that lead here are for administrators. An address can be opened by anyone,
  so the Java checks the session: a signed-on user who is not an administrator is redirected to
  the main menu (`/menu`), and nothing is read or deleted.
- **What a page carries.** The original keeps the calling program in the communication area of one
  terminal, and the terminal sends the protected names back with every key. The page carries both
  in its sealed state, so two tabs are independent. A request that brings back no intact page of
  this screen (the address opened or reloaded, a hand-written request) is an arrival: the empty
  form, nothing deleted, whatever key and id it names. Only F5 on a page of the form deletes.
- **Clear, PA1 and PA2.** On a terminal these keys send no field, and the original answers with the
  invalid-key message and an empty form. A browser has no such keys; a request that names one gets
  the same answer. A request that names no key, or one the application does not know, gets the
  same message with the page as it was sent.
- **What a browser can send.** An id longer than eight characters is cut to its first eight; a
  character outside Latin-1 is taken as `?`. A terminal can send neither.
- **File errors.** The original writes `RESP:` and `REAS:` with the two response numbers to the
  job log; the Java writes the same line to the application log. Neither shows them on the page.
- **The alarm.** The map sounds the terminal's alarm with every screen (`CTRL=ALARM`); the page
  makes no sound.
