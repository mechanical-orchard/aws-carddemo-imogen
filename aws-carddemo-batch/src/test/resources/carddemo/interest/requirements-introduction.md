# Requirements of the monthly interest job (INTCALC)

Once a month the interest job charges interest on card accounts. For each of an account's
category balances it looks up a rate, works out one month's interest and writes an interest
transaction. It then adds the account's total interest to the account's balance.

`INTCALC` is the job's name in the original mainframe application and `CBACT04C` is the name of
the COBOL program the job runs. The requirements below say what the Java version does. They were
written from its tests, which run the Java and the original program on the same input and
compare the results.

## What the job reads and writes

| File | Use | Holds |
|---|---|---|
| Category-balance file | read, in account order | each account's category balances |
| Card cross-reference | read | which card belongs to which account |
| Rate file | read | the yearly interest rate for each rate group, transaction type and category |
| Account file | read and updated | each account's current balance, cycle credit and cycle debit |
| Interest transaction file | written, new on each run | one interest transaction per category balance charged |

The job also prints lines for the operator and ends with a return code.

## Words the requirements use

- **Category balance**: an account's running balance for one transaction type and one category,
  such as purchases. An account has several.
- **Rate group**: the pricing plan an account belongs to. The rate file holds a rate for each
  rate group, transaction type and category. `DEFAULT` is the name of the rate group whose rates
  are used when an account's own rate group has none. The original calls a rate group a
  disclosure group, which is why that word appears in printed lines.
- **Rate**: a yearly percentage, such as 18.00.
- **Run date**: a ten-character value given to the job when it is launched, such as
  `2022071800`. It is used only to start interest transaction ids. `2022071800` is the value
  the original job is set up with.
- **Cycle credit and cycle debit**: an account's totals of credits and of debits in the current
  billing cycle.
- **Update an account**: add its interest total to its current balance and set its cycle credit
  and cycle debit to zero.
- **Cancel the run**: stop before the work is finished because of an error. The original's word
  for this is abend, which is why a canceled run prints `ABENDING PROGRAM`.
- **Interest program and interest job**: the job runs one program. The program does the work and
  ends with a return code, 0 when all went well. The job reports the run as completed or failed,
  which is what a scheduler sees.

## How to read a requirement

The requirements are written in EARS (the Easy Approach to Requirements Syntax). Each one names
the job and what it shall do, and starts with *when*, *while* or *if* where the behavior
depends on an event, a state or something going wrong.

Each requirement has an id: `INTCALC`, a letter for its section and a number. Under each
requirement, "Tests that show this" opens the list of the tests that show it. Every check in those
tests is labeled with the requirement it shows, so a failing check names the requirement that no
longer holds.

A requirement marked *kept as the original behaves* describes something the original program
does that looks unintended. The Java does the same on purpose: the original is the specification
here, and correcting it is a change in behavior for the business to decide. A requirement
marked *differs from the original* describes something the Java does differently on purpose;
[known differences](../known-differences.md) gives the reason.

A requirement marked *changed from the original* is one the business decided to change after
the Java replaced the original. From then on the requirement, not the original, says what is
right: its tests check the Java against the figures written in them, and compare the Java with
the original on everything else.
