# COMEN01C: main menu

The main menu is where a regular user lands after signing on. It lists eleven numbered options; the
user types a number and presses Enter, and the program transfers to the screen of that option. It
replaces the CICS program `COMEN01C` (transaction `CM00`) and its map `COMEN1A` of mapset `COMEN01`.

## URL and access

`/menu`, for a signed-on user of any type; an administrator who opens the address gets the menu
too. Asked for with nobody signed on, it redirects to the sign-on screen with nothing handed over,
as the original transfers to `COSGN00C` when started without a communication area. It is reached:

- from the sign-on screen (`COSGN00C`), by a user whose stored type is not `A`;
- from F3 (in the account and card screens also F15) of the screens the menu opens;
- by a regular user who asks for an administration screen: the redirect ends here, with no message;
- by opening the address.

Every arrival shows the fresh menu: no message, the option field empty, the cursor in it. Whatever
the request carries is ignored, and the key that brought the user is not a key of the menu. The
menu does not read who is signed on or which screen called it, and never returns to a caller.

Account View, Account Update, the card list, Card View and Card Update run with nobody signed on,
and their exit hands control to the menu as a regular user without a user id. The menu is then
shown and every option works, as in the original.

## Keys

| Key | What it does |
|---|---|
| Enter | Checks the option and transfers to its screen, or shows the menu again with a message. |
| F3 | Transfers to the sign-on screen with nothing handed over and ends the session: the sign-on screen's first page, not the sign-off text. |
| F1, F2, F4 to F24 | The menu again with `Invalid key pressed. Please see below...`; the option field shows what was received (`6` comes back as `06`). |

The page has buttons for Enter and F3. A function key pressed without a modifier posts the form.

## Fields and validation

`OPTION` is the only field that can be typed into: two characters, never protected, never marked
in error. A value of one character arrives moved to the right with a zero before it; a longer one
is cut to two. Enter then reads the field up to its last character that is not a space, moves that
to the right, turns spaces into zeros, and puts the result back in the field before checking it.
Every message is an error on the message line (`ERRMSG`); a redisplayed option left untouched gets
the same answer again.

| Field | Rule | Message |
|---|---|---|
| Option | Two digits. Empty, letters, signs and marks (`A`, `1A`, `-1`, `1.`) are refused and shown as received. | `Please enter a valid option number...` |
| Option | From 1 to 11. `0`, `00` and spaces are refused and shown as `00`; `12` to `99` as typed. | `Please enter a valid option number...` |
| Option | 11 (Pending Authorization View) is offered only where its program `COPAUS0C` is installed. It belongs to an optional extension that is not part of this application. | `This option Pending Authorization View is not installed...` |

Options 1 to 10 transfer to Account View (`COACTVWC`), Account Update (`COACTUPC`), Credit Card
List (`COCRDLIC`), Credit Card View (`COCRDSLC`), Credit Card Update (`COCRDUPC`), Transaction List
(`COTRN00C`), Transaction View (`COTRN01C`), Transaction Add (`COTRN02C`), Transaction Reports
(`CORPT00C`) and Bill Payment (`COBIL00C`). The target is handed the menu as the calling program
and nothing else; the user stays the session's.

The program also holds two answers its option table (`COMEN02Y`) never produces, and the Java
keeps them: `No access - Admin Only option... ` for a regular user choosing an option marked for
administrators (all eleven are for regular users), and, in green, `This option <name>is coming
soon ...` for an option whose program name begins with `DUMMY` (none does).

The other fields are protected: the header (transaction, program, two title lines, date
`MM/DD/YY`, time `HH:MM:SS`), twelve option lines of the form `01. Account View`, of which the
twelfth is always empty, and the message line.

## Reads and writes

Nothing. The menu reads no file and writes no record; the options come from the table in
`COMEN02Y`.

## Known differences from the original

Below, "the original" is the COBOL program and "the source" is its COBOL text.

- **Sessions.** The original keeps the signed-on user in the communication area of one terminal.
  The Java keeps it in the HTTP session, which F3 ends. Between two keys the original remembers
  only that the menu has been sent; the page carries the same in its sealed state, so two tabs are
  independent, and a page that does not come back intact is answered with the fresh menu.
- **Clear, PA1 and PA2.** On a terminal these keys send no field, and the original answers
  `Invalid key pressed. Please see below...` with the option field empty. A browser has no such
  keys; a request that names one gets the same answer. A request that names no key, or one the
  application does not know, gets the same message with the option field as received.
- **The alarm.** The map sounds the terminal's alarm with every screen (`CTRL=ALARM`); the page
  makes no sound.
