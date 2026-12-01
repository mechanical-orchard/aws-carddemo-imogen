# COUSR01C: add a user

User Add is the form with which an administrator creates a user of the application: first name, last
name, user id, password and user type. Enter writes one new record to the user file; nothing
existing can be read or changed here. It replaces the CICS program `COUSR01C` (transaction `CU01`)
and its map `COUSR1A` of mapset `COUSR01`.

## URL and access

`/admin/users/add`, for administrators only: a signed-on user whose stored type is `A`. Asked for
with nobody signed on, it redirects to the sign-on screen, handing over this program as the caller
and the key of the request, as the original transfers to `COSGN00C` when started without a
communication area; the sign-on screen then answers that key. A signed-on user who is not an
administrator is redirected to the main menu and adds nobody. The program itself never asks who is
signed on. It is reached:

- from the admin menu (`COADM01C`), option 2;
- by opening the address.

Every arrival shows the empty form with no message and the cursor in the first name. Whatever the
request carries is ignored, and the key that brought the user is not a key of the form.

## Keys

| Key | What it does |
|---|---|
| Enter | Checks the five fields and, when none is blank, writes the user. |
| F3 | Transfers to the admin menu, whatever was typed; nothing is checked or written, and no field is handed over. |
| F4 | Blanks the five fields and shows the form with no message. Nothing written before is undone. |
| Every other key, F12 included | The form as it came in with `Invalid key pressed. Please see below...`. The key legend reads `F12=Exit`, but the program does not handle F12. |

The page has buttons for Enter, F3 and F4; the other keys are under "Other keys". A function key
pressed without a modifier posts the form.

## Fields and validation

All five fields can be typed into in every answer; the password is never shown. The only rule is
that a field is not blank (empty or all spaces). The fields are checked in the order of the table
and only the first blank one is reported, with the cursor in it. Everything else is accepted and
stored as typed: no upper-casing, no trimming, no check of length or characters, and any character
as user type, not only the `A` and `U` the caption names. A refused form is shown again as it came
in, the password kept.

| Field | Rule | Message |
|---|---|---|
| First name (`FNAME`, 20) | Not blank. | `First Name can NOT be empty...` |
| Last name (`LNAME`, 20) | Not blank. | `Last Name can NOT be empty...` |
| User id (`USERID`, 8) | Not blank. | `User ID can NOT be empty...` |
| Password (`PASSWD`, 8) | Not blank. | `Password can NOT be empty...` |
| User type (`USRTYPE`, 1) | Not blank. | `User Type can NOT be empty...` |
| User id | No user with this id exists. The form is kept, the cursor in the first name. | `User ID already exist...` |
| The write | The file answered anything else. The form is kept. | `Unable to Add User...` |
| The write | Done: the five fields are blanked, ready for the next user. | `User <id> has been added ...` (green, not an error; the id up to its first space) |

The sign-on screen puts what is typed in upper case before it looks the user up, so a user whose
id or password was stored here with lower-case letters cannot sign on.

## Reads and writes

Writes one 80-byte record to the user file `USRSEC` (copybook `CSUSR01Y`), keyed by the user id:
id, first name, last name, password in clear, type, each padded on the right with spaces. It reads
nothing before the write: an existing user is protected by the file's refusal of a second record
with the same key, and that record stays as it was. No other file is touched.

## Known differences from the original

Below, "the original" is the COBOL program and "the source" is its COBOL text.

- **The password in the page.** A terminal keeps a typed password in its dark field and sends it
  again with every key. The Java never puts a password into a page: the kept password travels in
  the page's sealed state and the input holds a mark of nine underscores, which sent back
  unchanged means "untouched"; the field takes eight characters, so nothing typed can equal the
  mark. A blank password is not kept and gets no mark.
- **Sessions.** The original keeps between two keys only that its form has been shown, with one
  terminal. The Java carries that in the page, so two tabs work on their own; a post that does
  not bring back a page of this form is an arrival, shows the empty form and adds nobody.
  Posting an add a second time answers `User ID already exist...`.
- **The unused end of the record.** The last 23 bytes of the user record (`SEC-USR-FILLER`) are
  never set by the original and hold whatever its storage held. The Java writes spaces there.
  The record is new, so there is nothing on file to keep, as there is when a record is
  rewritten; spaces are what the sample records hold in those bytes.
- **Clear, PA1 and PA2.** On a terminal these keys send no field and get the invalid-key message
  on an empty form. A browser has no such keys; a request that names one gets the same answer.
- **Longer values.** A terminal cannot type past a field's end. The page limits each input to
  the field's length, and a request that carries more is cut to that length.
