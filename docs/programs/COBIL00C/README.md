# COBIL00C: pay a bill

Bill Payment pays the balance of one account in full. The user types an account number, the screen
shows what the account owes and asks for a confirmation, and a `Y` writes a payment transaction and
takes the amount off the balance. It replaces the CICS program `COBIL00C` (transaction `CB00`) and
its map `COBIL0A` of mapset `COBIL00`.

## URL and access

`/bill-payment`, for any signed-on session; the program tests no user type and does not ask whose
account it is, so whoever is signed on may look up and pay any account. Asked for with nobody
signed on, it redirects to the sign-on screen, as the original transfers to `COSGN00C` when started
without a communication area. It is reached from the main menu (`COMEN01C`), option 10, or by
opening the address: the empty form, no message, cursor in the account number. The key that
brought the user is not a key of the form, and nothing the request carries is judged.

## Keys

| Key | What it does |
|---|---|
| Enter (`Continue`) | Looks up the account in the account number field; with `Y` in the confirmation it pays it. See the rules below. |
| F3 (`Back`) | Transfers to the program that opened the form, the main menu when none is named. No field is read. |
| F4 (`Clear`) | Blanks the three fields and the message. Nothing is read or written. |
| Every other key | The form as it was sent, with `Invalid key pressed. Please see below...`. Nothing is read or written. |

## Fields and validation

The account number (`ACTIDIN`, 11 characters) and the confirmation (`CONFIRM`, 1 character) can
be typed into in every answer; the balance (`CURBAL`) is protected. Enter judges in this order
and gives one answer:

| Field | Rule | Message |
|---|---|---|
| Account number | Not blank. Judged first, whatever the confirmation holds. | `Acct ID can NOT be empty...` |
| Confirmation | `N` or `n` clears the form as F4 does, before any file is read. | none |
| Confirmation | `Y`, `y`, `N`, `n` or blank. | `Invalid value. Valid values are (Y/N)...` |
| Account number | An account with exactly this number exists. No zero fill, no trimming, no numeric test: `1` is not account `00000000001`. | `Account ID NOT found...` |
| The read | The account file answered anything else. | `Unable to lookup Account...` |
| Balance | Above zero; the balance read is shown as `+9999999999.99`. | `You have nothing to pay...` |
| Confirmation | Blank: the balance is shown and the confirmation asked for. | `Confirm to make a bill payment...` |
| Confirmation | `Y` or `y`: the payment is made, the fields are blanked. | `Payment successful.  Your Transaction ID is <id>.` (green) |

The program remembers nothing between two keys. The account paid is the one whose number comes
back with the `Y`, so a `Y` typed with the number on the first Enter pays at once, and another
number typed over a looked-up one pays that other account. The amount is the balance on file at
that moment, not the one the page showed. As in the original, the number typed is moved to a
numeric key: the first ten characters stay and the eleventh is completed to a digit, so ten
digits alone are the account whose number ends in `0`, and a final `A` reads as `1`.

Once paying, the program does not look at how a step ended. An account with no card
cross-reference is paid all the same. A transaction write that is refused (`Tran ID already
exist...`, `Unable to Add Bill pay Transaction...`) still rewrites the account. A rewrite that is
refused (`Account ID NOT found...`, `Unable to Update Account...`) leaves the transaction
written. A highest transaction that cannot be read gives `Unable to lookup Transaction...` and
pays nothing.

## Reads and writes

- Account file `ACCTDAT` (copybook `CVACT01Y`): read for update at each Enter that passes the
  first rules; a payment rewrites it with the current balance less the amount, every other
  field as read.
- Card cross-reference by account, `CXACAIX` (`CVACT03Y`): read by a payment for the card number.
- Transaction file `TRANSACT` (`CVTRA05Y`): a payment reads the highest id backward and writes one
  350-byte record under that id plus one (`0000000000000001` on an empty file): type `02`,
  category `0002`, source `POS TERM`, description `BILL PAYMENT - ONLINE`, the amount, merchant id
  `999999999`, name `BILL PAYMENT`, city and ZIP `N/A`, the card number, both timestamps the
  moment of the payment. The amount field holds nine digits before the point; of a larger balance
  the first digit is dropped and that part stays owed.

## Known differences from the original

Below, "the original" is the COBOL program and "the source" is its COBOL text.

- **Sessions.** The original keeps the calling program in its communication area, and the terminal
  sends the protected balance back with every key. The Java carries both in the page, sealed, so
  two tabs do not disturb each other; a request that brings back no page of this form is an
  arrival and shows the empty form.
- **Two users paying at once.** The original reads the highest transaction id and writes the
  payment in separate file requests, so two terminals can work out the same id. One is then told
  `Tran ID already exist...`, and its account is rewritten with the balance paid all the same,
  with no transaction on file for it. The Java makes the payment as one unit of work, so each
  payment gets an id of its own and its transaction. Which terminal is refused in the original
  depends on timing alone, not on a rule of the program.
- **A highest transaction id that is no number.** The original adds one to whatever the id is,
  which the source leaves undefined when the id holds anything but digits after the move. The
  Java works out no id and pays nothing: `Unable to lookup Transaction...`.
- **A browse that does not start.** The original's task then ends abnormally after its last
  message and keeps no communication area. The Java shows that last page, pays nothing and ends
  the session; the next request leads to the sign-on screen.
- **Bytes the source gives no value.** The card number of a payment made without a
  cross-reference, and the unused last 20 bytes of the first transaction on an empty file, are
  whatever storage held in the original. The Java writes spaces. Both belong to a record being
  created, and no record was read into them, so there is nothing on file to keep, as there is
  when a record is rewritten; spaces are the empty value of a character field.
- **What a terminal cannot send.** Clear, PA1 and PA2 send no field and get the invalid-key message
  on an empty form; a request that names one gets the same. Input longer than a field is cut to its
  length, and a value sent for the balance is ignored.
