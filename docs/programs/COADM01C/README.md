# COADM01C: admin menu

The admin menu is where an administrator lands after signing on. It lists six numbered options; the
administrator types a number and presses Enter, and the program transfers to the screen of that
option. It replaces the CICS program `COADM01C` (transaction `CA00`) and its map `COADM1A` of mapset
`COADM01`.

## URL and access

`/admin`, for administrators only: a signed-on user whose stored type is `A`. Asked for with
nobody signed on, it redirects to the sign-on screen with nothing handed over, as the original
transfers to `COSGN00C` when started without a communication area. It is reached:

- from the sign-on screen (`COSGN00C`), by a user whose stored type is `A`;
- from F3 of the user list (`COUSR00C`) and of User Add (`COUSR01C`); from F12 of User Update
  (`COUSR02C`) and User Delete (`COUSR03C`), and from their F3 when they were opened from this menu;
- by opening the address.

Every arrival shows the fresh menu: no message, the option field empty, the cursor in it. Whatever
the request carries is ignored, and the key that brought the user is not a key of the menu. The
menu never returns to a caller.

## Keys

| Key | What it does |
|---|---|
| Enter | Checks the option and transfers to its screen, or shows the menu again with a message. |
| F3 | Transfers to the sign-on screen with nothing handed over and ends the session: the sign-on screen's first page, not the sign-off text. |
| F1, F2, F4 to F24 | The menu again with `Invalid key pressed. Please see below...`; the option field shows what was received (`1` comes back as `01`). |

The page has a button for every key; Enter and F3 carry their names from the map. A function key
pressed without a modifier posts the form.

## Fields and validation

`OPTION` is the only field that can be typed into: two characters, never protected, never marked
in error. A value of one character arrives moved to the right with a zero before it; a longer one
is cut to two. Enter then reads the field up to its last character that is not a space, moves that
to the right, turns spaces into zeros, and puts the result back in the field before checking it
(`PROCESS-ENTER-KEY`). A redisplayed option left untouched gets the same answer again.

| Field | Rule | Message |
|---|---|---|
| Option | Two digits. Empty, letters, signs and marks (`A`, `1A`, `-1`, `4,`) are refused and shown as received. | `Please enter a valid option number...` (error) |
| Option | From 1 to 6. `0`, `00` and spaces are refused and shown as `00`; `07` to `99` as typed. | `Please enter a valid option number...` (error) |
| Option | 5 and 6 are offered only where their programs `COTRTLIC` and `COTRTUPC` are installed. They belong to an optional Db2 extension that is not part of this application. | `This option is not installed ...` (green, not an error) |

Options 1 to 4 transfer to User List (`COUSR00C`, `/admin/users`), User Add (`COUSR01C`,
`/admin/users/add`), User Update (`COUSR02C`, `/admin/users/update`) and User Delete (`COUSR03C`,
`/admin/users/delete`). The target is handed the menu as the calling program and nothing else; the
user stays the session's.

The page of `This option is not installed ...` is not one whose key the menu receives. The
original returns from `PGMIDERR-ERR-PARA` with the communication area it had prepared for the
transfer, which says the menu has not been sent, so the next key, whichever it is, shows the fresh
menu: an option typed there is not taken and F3 does not leave. The Java does the same.

The program holds a second source of the same message that its option table (`COADM02Y`) never
reaches, and the Java keeps it: an option whose program name begins with `DUMMY` (none does).

The other fields are protected: the header (transaction, program, two title lines, date
`MM/DD/YY`, time `HH:MM:SS`), twelve option lines of the form `01. User List (Security)`, of
which the seventh to twelfth are always empty, and the message line (`ERRMSG`).

## Reads and writes

Nothing. The menu reads no file and writes no record; the options come from the table in
`COADM02Y`. It does not read the user file either: who is signed on is the session's.

## Known differences from the original

Below, "the original" is the COBOL program and "the source" is its COBOL text.

- **Who may open it.** The original program asks nothing about the user: others are kept out only
  because the sign-on program sends nobody but administrators here. An address can be opened by
  anyone, so the Java checks the session: a signed-on user who is not an administrator is
  redirected to the main menu (`/menu`), shown fresh with no message, and nothing of this menu
  runs.
- **Sessions.** The original keeps the signed-on user in the communication area of one terminal.
  The Java keeps it in the HTTP session, which F3 ends. Between two keys the original remembers
  only whether the menu has been sent; the page carries the same in its sealed state, so two tabs
  are independent, and a page that does not come back intact is answered with the fresh menu.
- **Clear, PA1 and PA2.** On a terminal these keys send no field, and the original answers
  `Invalid key pressed. Please see below...` with the option field empty. A browser has no such
  keys; a request that names one gets the same answer. A request that names no key, or one the
  application does not know, gets the same message with the option field as received.
- **The alarm.** The map sounds the terminal's alarm with every screen (`CTRL=ALARM`); the page
  makes no sound.
