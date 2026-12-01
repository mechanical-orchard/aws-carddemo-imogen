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

## Starting a run

**INTCALC-A1** If the category-balance, card cross-reference, rate or account file cannot be opened, then the interest job shall print a line starting `ERROR OPENING` and cancel the run before the interest job reads any category balance.

<details>
<summary>Tests that show this</summary>

- `CBACT04CVerifyTest`: missingCategoryBalanceFileCancelsTheRun, missingCrossReferenceFileCancelsTheRun, missingRateFileIsReportedAsTheDailyRejectsFile, missingAccountFileCancelsTheRun, missingAccountFileStopsTheRunBeforeAnyBalanceIsRead, missingCrossReferenceFileStopsTheRunBeforeAnyBalanceIsRead, missingRateFileStopsTheRunBeforeAnyBalanceIsRead

</details>

**INTCALC-A2** If the rate file cannot be opened, then the interest job shall print `ERROR OPENING DALY REJECTS FILE`, the name of a file the job does not use, spelled as the original spells it. *Kept as the original behaves.*

<details>
<summary>Tests that show this</summary>

- `CBACT04CVerifyTest`: missingRateFileIsReportedAsTheDailyRejectsFile, missingRateFileStopsTheRunBeforeAnyBalanceIsRead

</details>

**INTCALC-A3** When the interest job is launched without a run date, the interest job shall use `2022071800` as the run date.

<details>
<summary>Tests that show this</summary>

- `IntcalcJobIntegrationTest`: runWithTheDefaultRunDateCompletes, launchArgumentsReachTheProgram

</details>

**INTCALC-A4** When the interest job is launched with a run date, the interest job shall use that run date.

<details>
<summary>Tests that show this</summary>

- `CBACT04CVerifyTest`: runDateDifferentFromTheClockStartsTheIds
- `IntcalcJobIntegrationTest`: runDateGivenAtLaunchStartsTheIds, launchArgumentsReachTheProgram

</details>

**INTCALC-A5** When the category-balance file holds no category balances, the interest job shall write no interest transaction and change no account.

<details>
<summary>Tests that show this</summary>

- `CBACT04CVerifyTest`: accountWithoutBalancesIsLeftAsItWas

</details>

## Choosing the rate

**INTCALC-B1** The interest job shall take each category balance's rate from the rate file entry that matches the account's rate group, the balance's transaction type and the balance's category, all three together.

<details>
<summary>Tests that show this</summary>

- `CBACT04CVerifyTest`: eachBalanceOfAnAccountGetsItsOwnInterestTransaction, partOfACentIsDroppedFromTheMonthlyInterest, ratesForOneCategoryDifferByTransactionType

</details>

**INTCALC-B2** When the account's rate group has no rate for a category balance's transaction type and category, the interest job shall use the `DEFAULT` rate group's rate for that transaction type and category.

<details>
<summary>Tests that show this</summary>

- `CBACT04CVerifyTest`: accountWhoseGroupHasNoRateIsChargedTheDefaultRate, lastAccountKeepsItsBalanceWhileTheOneBeforeIsUpdated, eachBalanceThatFallsBackPrintsTheDefaultRateLines, eachBalanceThatFallsBackTakesTheDefaultRateOfItsOwnTypeAndCategory

</details>

**INTCALC-B3** When a category balance's rate is zero, the interest job shall write no interest transaction for that category balance.

<details>
<summary>Tests that show this</summary>

- `CBACT04CVerifyTest`: zeroRateWritesNoInterestTransaction, accountWithOnlyZeroRatesStillHasItsCycleAmountsCleared

</details>

## Calculating the interest

**INTCALC-C1** The interest job shall calculate a category balance's monthly interest as the balance times its rate, divided by 1200 (the rate is a yearly percentage: 100 for the percentage, 12 for the month).

<details>
<summary>Tests that show this</summary>

- `CBACT04CVerifyTest`: interestTransactionIsWrittenWithItsFixedTypeCategoryAndSource, partOfACentIsDroppedFromTheMonthlyInterest, twoBalancesAddTheirInterestEachAlreadyCutToTheCent, runDateDifferentFromTheClockStartsTheIds, ratesForOneCategoryDifferByTransactionType, timestampsCarryTheTimeOfDayOfTheRun, finishedAccountHasItsInterestAddedToItsBalance

</details>

**INTCALC-C2** The interest job shall drop any part of a cent from the monthly interest, cutting toward zero for a negative amount as for a positive one.

<details>
<summary>Tests that show this</summary>

- `CBACT04CVerifyTest`: partOfACentIsDroppedFromTheMonthlyInterest, creditBalancesInterestIsCutTowardZero, twoBalancesAddTheirInterestEachAlreadyCutToTheCent, negativeRatesInterestIsCutTowardZero

</details>

**INTCALC-C3** While a category balance or its rate is negative, the interest job shall calculate the monthly interest in the same way, so the interest is negative when exactly one of the two is negative. *Kept as the original behaves.*

<details>
<summary>Tests that show this</summary>

- `CBACT04CVerifyTest`: creditBalanceIsCreditedInterestAtItsRate, creditBalancesInterestIsCutTowardZero, negativeRateIsAppliedLikeAnyRateThatIsNotZero, negativeBalanceAtANegativeRateEarnsPositiveInterest, negativeRatesInterestIsCutTowardZero

</details>

**INTCALC-C4** The interest job shall total an account's interest as the sum of the monthly interest of that account's category balances only, each already cut to the cent.

<details>
<summary>Tests that show this</summary>

- `CBACT04CVerifyTest`: partOfACentIsDroppedFromTheMonthlyInterest, twoBalancesAddTheirInterestEachAlreadyCutToTheCent, ratesForOneCategoryDifferByTransactionType

</details>

**INTCALC-C5** While an account is not active, the interest job shall charge interest on it and update it exactly as for an active account. *Kept as the original behaves.*

<details>
<summary>Tests that show this</summary>

- `CBACT04CVerifyTest`: inactiveAccountIsChargedAndUpdatedLikeAnActiveOne

</details>

## The interest transaction

**INTCALC-D1** The interest job shall write one interest transaction, for the category balance's monthly interest, for each category balance whose rate is not zero.

<details>
<summary>Tests that show this</summary>

- `CBACT04CVerifyTest`: eachBalanceOfAnAccountGetsItsOwnInterestTransaction, lastAccountKeepsItsBalanceWhileTheOneBeforeIsUpdated, partOfACentIsDroppedFromTheMonthlyInterest, eachBalanceThatFallsBackPrintsTheDefaultRateLines, creditBalancesInterestIsCutTowardZero, twoBalancesAddTheirInterestEachAlreadyCutToTheCent, runDateLongerThanTenCharactersGivesIdsFromItsFirstTen, runDateDifferentFromTheClockStartsTheIds, ratesForOneCategoryDifferByTransactionType, accountWithoutBalancesBetweenTwoOthersIsLeftAsItWas, negativeBalanceAtANegativeRateEarnsPositiveInterest, negativeRatesInterestIsCutTowardZero, lastAccountWithBalancesIsNotUpdatedEvenWhenAnotherAccountFollowsItOnFile
- `IntcalcJobIntegrationTest`: runWithTheDefaultRunDateCompletes, runDateGivenAtLaunchStartsTheIds

</details>

**INTCALC-D2** The interest job shall give each interest transaction an id made of the first ten characters of the run date and a six-digit number that counts the run's interest transactions from `000001`, in the order they are written.

<details>
<summary>Tests that show this</summary>

- `CBACT04CVerifyTest`: secondAccountsTransactionContinuesTheRunsNumbering, partOfACentIsDroppedFromTheMonthlyInterest, accountWithOnlyZeroRatesStillHasItsCycleAmountsCleared, runDateLongerThanTenCharactersGivesIdsFromItsFirstTen, runDateDifferentFromTheClockStartsTheIds, timestampsCarryTheTimeOfDayOfTheRun
- `IntcalcJobIntegrationTest`: runWithTheDefaultRunDateCompletes, runDateGivenAtLaunchStartsTheIds, launchArgumentsReachTheProgram

</details>

**INTCALC-D3** The interest job shall write every interest transaction with type `01`, category `5`, source `System`, description `Int. for a/c ` followed by the eleven-digit account number, merchant id `0`, and blank merchant name, city and zip code.

<details>
<summary>Tests that show this</summary>

- `CBACT04CVerifyTest`: interestTransactionIsWrittenWithItsFixedTypeCategoryAndSource, eachBalanceOfAnAccountGetsItsOwnInterestTransaction, eachAccountsInterestCarriesItsOwnCard, lastAccountWithBalancesIsNotUpdatedEvenWhenAnotherAccountFollowsItOnFile

</details>

**INTCALC-D4** The interest job shall set both timestamps of an interest transaction to the current date and time, written as `YYYY-MM-DD-HH.MM.SS.hh0000`, where `hh` is hundredths of a second.

<details>
<summary>Tests that show this</summary>

- `CBACT04CVerifyTest`: interestTransactionIsWrittenWithItsFixedTypeCategoryAndSource, timestampsCarryTheTimeOfDayOfTheRun
- `IntcalcJobIntegrationTest`: timestampsComeFromTheClockWhenNoDateAndTimeIsGiven

</details>

**INTCALC-D5** When a category balance's rate is not zero and its monthly interest comes to $0.00, the interest job shall write an interest transaction for $0.00. *Kept as the original behaves.*

<details>
<summary>Tests that show this</summary>

- `CBACT04CVerifyTest`: zeroBalanceStillWritesAnInterestTransactionForNothing, eachBalanceThatFallsBackPrintsTheDefaultRateLines

</details>

**INTCALC-D6** The interest job shall put on each interest transaction the card number the card cross-reference holds for the account.

<details>
<summary>Tests that show this</summary>

- `CBACT04CVerifyTest`: secondAccountsTransactionContinuesTheRunsNumbering, lastAccountKeepsItsBalanceWhileTheOneBeforeIsUpdated, partOfACentIsDroppedFromTheMonthlyInterest, eachAccountsInterestCarriesItsOwnCard

</details>

**INTCALC-D7** When a date and time is supplied at launch, the interest job shall set both timestamps of every interest transaction to that date and time, with hundredths `00`, in place of the current date and time.

<details>
<summary>Tests that show this</summary>

- `IntcalcJobIntegrationTest`: runWithTheDefaultRunDateCompletes, launchArgumentsReachTheProgram

</details>

## Updating the account

**INTCALC-E1** When the interest job reads a category balance for a different account than the one before, the interest job shall add the earlier account's interest total to that account's current balance.

<details>
<summary>Tests that show this</summary>

- `CBACT04CVerifyTest`: secondAccountsTransactionContinuesTheRunsNumbering, lastAccountKeepsItsBalanceWhileTheOneBeforeIsUpdated, partOfACentIsDroppedFromTheMonthlyInterest, creditBalancesInterestIsCutTowardZero, accountWithOnlyZeroRatesStillHasItsCycleAmountsCleared, inactiveAccountIsChargedAndUpdatedLikeAnActiveOne, negativeRateIsAppliedLikeAnyRateThatIsNotZero, twoBalancesAddTheirInterestEachAlreadyCutToTheCent, ratesForOneCategoryDifferByTransactionType, accountWithoutBalancesBetweenTwoOthersIsLeftAsItWas, finishedAccountHasItsInterestAddedToItsBalance, eachAccountsInterestCarriesItsOwnCard, negativeBalanceAtANegativeRateEarnsPositiveInterest, negativeRatesInterestIsCutTowardZero, lastAccountWithBalancesIsNotUpdatedEvenWhenAnotherAccountFollowsItOnFile

</details>

**INTCALC-E2** When the interest job has read the last category balance, the interest job shall update the account that balance belongs to: the interest total of that account is added to its current balance, and its cycle credit and cycle debit are set to zero. *Changed from the original.*

<details>
<summary>Tests that show this</summary>

- `CBACT04CVerifyTest`: interestTransactionIsWrittenWithItsFixedTypeCategoryAndSource, secondAccountsTransactionContinuesTheRunsNumbering, accountWhoseGroupHasNoRateIsChargedTheDefaultRate, eachBalanceOfAnAccountGetsItsOwnInterestTransaction, creditBalanceIsCreditedInterestAtItsRate, lastAccountKeepsItsBalanceWhileTheOneBeforeIsUpdated, partOfACentIsDroppedFromTheMonthlyInterest, eachBalanceThatFallsBackPrintsTheDefaultRateLines, creditBalancesInterestIsCutTowardZero, accountWithOnlyZeroRatesStillHasItsCycleAmountsCleared, inactiveAccountIsChargedAndUpdatedLikeAnActiveOne, negativeRateIsAppliedLikeAnyRateThatIsNotZero, twoBalancesAddTheirInterestEachAlreadyCutToTheCent, runDateLongerThanTenCharactersGivesIdsFromItsFirstTen, runDateDifferentFromTheClockStartsTheIds, ratesForOneCategoryDifferByTransactionType, timestampsCarryTheTimeOfDayOfTheRun, accountWithoutBalancesBetweenTwoOthersIsLeftAsItWas, finishedAccountHasItsInterestAddedToItsBalance, negativeBalanceAtANegativeRateEarnsPositiveInterest, negativeRatesInterestIsCutTowardZero, eachBalanceThatFallsBackTakesTheDefaultRateOfItsOwnTypeAndCategory, lastAccountWithBalancesIsNotUpdatedEvenWhenAnotherAccountFollowsItOnFile

</details>

**INTCALC-E3** When the interest job adds an account's interest total to its current balance, the interest job shall set that account's cycle credit and cycle debit to zero, even when the interest total is zero.

<details>
<summary>Tests that show this</summary>

- `CBACT04CVerifyTest`: partOfACentIsDroppedFromTheMonthlyInterest, creditBalancesInterestIsCutTowardZero, accountWithOnlyZeroRatesStillHasItsCycleAmountsCleared, inactiveAccountIsChargedAndUpdatedLikeAnActiveOne, negativeRateIsAppliedLikeAnyRateThatIsNotZero, twoBalancesAddTheirInterestEachAlreadyCutToTheCent, ratesForOneCategoryDifferByTransactionType, accountWithoutBalancesBetweenTwoOthersIsLeftAsItWas, finishedAccountHasItsInterestAddedToItsBalance, eachAccountsInterestCarriesItsOwnCard, negativeBalanceAtANegativeRateEarnsPositiveInterest, negativeRatesInterestIsCutTowardZero, lastAccountWithBalancesIsNotUpdatedEvenWhenAnotherAccountFollowsItOnFile

</details>

**INTCALC-E4** The interest job shall not change an account that has no category balance.

<details>
<summary>Tests that show this</summary>

- `CBACT04CVerifyTest`: accountWithoutBalancesBetweenTwoOthersIsLeftAsItWas, lastAccountWithBalancesIsNotUpdatedEvenWhenAnotherAccountFollowsItOnFile

</details>

## Canceling a run

**INTCALC-F1** If a category balance names an account the account file does not hold, then the interest job shall print `ACCOUNT NOT FOUND: ` followed by the account number, then `ERROR READING ACCOUNT FILE`, and cancel the run.

<details>
<summary>Tests that show this</summary>

- `CBACT04CVerifyTest`: balanceForAnUnknownAccountCancelsTheRun

</details>

**INTCALC-F2** If the card cross-reference holds no card for an account that has category balances, then the interest job shall print `ACCOUNT NOT FOUND: ` followed by the account number, then `ERROR READING XREF FILE`, and cancel the run.

<details>
<summary>Tests that show this</summary>

- `CBACT04CVerifyTest`: accountWithNoCardCancelsTheRun

</details>

**INTCALC-F3** If the card cross-reference holds more than one card for an account that has category balances, then the interest job shall print `ERROR READING XREF FILE`, without an `ACCOUNT NOT FOUND` line, and cancel the run. *Kept as the original behaves.*

<details>
<summary>Tests that show this</summary>

- `CBACT04CVerifyTest`: accountWithTwoCardsCancelsTheRun

</details>

**INTCALC-F4** If neither the account's rate group nor the `DEFAULT` rate group has a rate for a category balance's transaction type and category, then the interest job shall print `ERROR READING DEFAULT DISCLOSURE GROUP` and cancel the run.

<details>
<summary>Tests that show this</summary>

- `CBACT04CVerifyTest`: balanceWithNoRateInItsGroupOrDefaultCancelsTheRun, thirdBalanceWithNoRateAnywhereCancelsTheRun

</details>

**INTCALC-F5** When the interest job cancels a run, the interest job shall print `ABENDING PROGRAM` as its last line, without printing the `END OF EXECUTION` line, and end with return code 231.

<details>
<summary>Tests that show this</summary>

- `CBACT04CVerifyTest`: balanceForAnUnknownAccountCancelsTheRun, balanceWithNoRateInItsGroupOrDefaultCancelsTheRun, missingCategoryBalanceFileCancelsTheRun, missingCrossReferenceFileCancelsTheRun, missingRateFileIsReportedAsTheDailyRejectsFile, missingAccountFileCancelsTheRun, accountWithNoCardCancelsTheRun, accountWithTwoCardsCancelsTheRun, thirdBalanceWithNoRateAnywhereCancelsTheRun, missingAccountFileStopsTheRunBeforeAnyBalanceIsRead, missingCrossReferenceFileStopsTheRunBeforeAnyBalanceIsRead, missingRateFileStopsTheRunBeforeAnyBalanceIsRead
- `IntcalcJobIntegrationTest`: missingCategoryBalanceFileFailsTheJob, accountWithTwoCardsFailsTheJob

</details>

**INTCALC-F6** When the interest job cancels a run, the interest job shall leave every account as it was before the run and produce no interest transaction file. *Differs from the original.*

<details>
<summary>Tests that show this</summary>

- `IntcalcJobIntegrationTest`: missingCategoryBalanceFileFailsTheJob, accountWithTwoCardsFailsTheJob

</details>

## What a run prints

**INTCALC-G1** When a run starts, the interest job shall print `START OF EXECUTION OF PROGRAM CBACT04C`.

<details>
<summary>Tests that show this</summary>

- `CBACT04CVerifyTest`: noBalancesAndNoAccountsPrintOnlyTheStartAndEndLines, interestTransactionIsWrittenWithItsFixedTypeCategoryAndSource, zeroRateWritesNoInterestTransaction, accountWithoutBalancesIsLeftAsItWas

</details>

**INTCALC-G2** When the interest job reads a category balance, the interest job shall print that category balance's record on a line of its own.

<details>
<summary>Tests that show this</summary>

- `CBACT04CVerifyTest`: interestTransactionIsWrittenWithItsFixedTypeCategoryAndSource, zeroRateWritesNoInterestTransaction, accountWithTwoCardsCancelsTheRun, thirdBalanceWithNoRateAnywhereCancelsTheRun, eachBalanceThatFallsBackTakesTheDefaultRateOfItsOwnTypeAndCategory

</details>

**INTCALC-G3** When the interest job has processed every category balance without canceling the run, the interest job shall print `END OF EXECUTION OF PROGRAM CBACT04C` and end with return code 0.

<details>
<summary>Tests that show this</summary>

- `CBACT04CVerifyTest`: noBalancesAndNoAccountsPrintOnlyTheStartAndEndLines, interestTransactionIsWrittenWithItsFixedTypeCategoryAndSource, secondAccountsTransactionContinuesTheRunsNumbering, accountWhoseGroupHasNoRateIsChargedTheDefaultRate, zeroRateWritesNoInterestTransaction, eachBalanceOfAnAccountGetsItsOwnInterestTransaction, zeroBalanceStillWritesAnInterestTransactionForNothing, creditBalanceIsCreditedInterestAtItsRate, lastAccountKeepsItsBalanceWhileTheOneBeforeIsUpdated, partOfACentIsDroppedFromTheMonthlyInterest, eachBalanceThatFallsBackPrintsTheDefaultRateLines, creditBalancesInterestIsCutTowardZero, accountWithOnlyZeroRatesStillHasItsCycleAmountsCleared, inactiveAccountIsChargedAndUpdatedLikeAnActiveOne, accountWithoutBalancesIsLeftAsItWas, negativeRateIsAppliedLikeAnyRateThatIsNotZero, twoBalancesAddTheirInterestEachAlreadyCutToTheCent, runDateLongerThanTenCharactersGivesIdsFromItsFirstTen, runDateDifferentFromTheClockStartsTheIds, ratesForOneCategoryDifferByTransactionType, timestampsCarryTheTimeOfDayOfTheRun, accountWithoutBalancesBetweenTwoOthersIsLeftAsItWas, finishedAccountHasItsInterestAddedToItsBalance, eachAccountsInterestCarriesItsOwnCard, negativeBalanceAtANegativeRateEarnsPositiveInterest, negativeRatesInterestIsCutTowardZero, eachBalanceThatFallsBackTakesTheDefaultRateOfItsOwnTypeAndCategory, lastAccountWithBalancesIsNotUpdatedEvenWhenAnotherAccountFollowsItOnFile

</details>

**INTCALC-G4** When the account's rate group has no rate for a category balance's transaction type and category, the interest job shall print `DISCLOSURE GROUP RECORD MISSING`, then `TRY WITH DEFAULT GROUP CODE`.

<details>
<summary>Tests that show this</summary>

- `CBACT04CVerifyTest`: accountWhoseGroupHasNoRateIsChargedTheDefaultRate, balanceWithNoRateInItsGroupOrDefaultCancelsTheRun, lastAccountKeepsItsBalanceWhileTheOneBeforeIsUpdated, eachBalanceThatFallsBackPrintsTheDefaultRateLines, thirdBalanceWithNoRateAnywhereCancelsTheRun, eachBalanceThatFallsBackTakesTheDefaultRateOfItsOwnTypeAndCategory

</details>

## What the job reports

**INTCALC-H1** When the interest program ends with return code 0, the interest job shall report the run as completed.

<details>
<summary>Tests that show this</summary>

- `IntcalcJobIntegrationTest`: runWithTheDefaultRunDateCompletes, runDateGivenAtLaunchStartsTheIds, timestampsComeFromTheClockWhenNoDateAndTimeIsGiven, returnCodeOtherThanZeroFailsTheJobWhateverItIs

</details>

**INTCALC-H2** If the interest program ends with a return code other than 0, then the interest job shall report the run as failed.

<details>
<summary>Tests that show this</summary>

- `IntcalcJobIntegrationTest`: missingCategoryBalanceFileFailsTheJob, accountWithTwoCardsFailsTheJob, returnCodeOtherThanZeroFailsTheJobWhateverItIs

</details>

**INTCALC-H3** If the interest program stops with an error it does not handle, then the interest job shall report the run as failed.

<details>
<summary>Tests that show this</summary>

- `IntcalcJobIntegrationTest`: unexpectedErrorFailsJob

</details>

---

This page is written by a test and is not edited by hand. The requirements are the
constants in
[`Cbact04cRules`](../../aws-carddemo-batch/src/test/java/carddemo/interest/Cbact04cRules.java);
the tests are in the same folder. After changing a requirement or a test, write the page
again from the repository's top folder:

    ./mvnw test -pl aws-carddemo-batch -Dtest=InterestRequirementsPageTest -Drequirements.update=true
