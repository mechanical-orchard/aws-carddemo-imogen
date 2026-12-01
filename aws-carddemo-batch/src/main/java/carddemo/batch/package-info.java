/**
 * Mechanics that batch jobs share and that no one job owns: printing a line for the operator
 * ({@link carddemo.batch.Console}), stopping a run as each program does, with or without a
 * report, an abend code and a line on the error stream ({@link carddemo.batch.Stop},
 * {@link carddemo.batch.Abend}, {@link carddemo.batch.FileStatus}), reading an indexed file from
 * its first record to its last ({@link carddemo.batch.RecordsInKeyOrder}), the date and time as
 * the launcher or the clock gives them ({@link carddemo.batch.CurrentDate}), as records carry them
 * ({@link carddemo.batch.RecordTimestamp}) and as the operator sees them
 * ({@link carddemo.batch.RunDateAndTime}), and what every job definition is built from: the
 * datasets several jobs open ({@link carddemo.batch.SharedDataset}), how steps open datasets and
 * publish what they write ({@link carddemo.batch.DatasetOpeners}), where a run finds them
 * ({@link carddemo.batch.RunLocations}) and how a step is made from a program
 * ({@link carddemo.batch.ProgramSteps}). A type belongs here only when a second job plainly uses
 * it.
 *
 * <p>A step whose helper methods need several of its files keeps them in a small private holder,
 * {@code OpenFiles}, which only opens them in order; a step that uses its files in {@code run}
 * alone holds them as local variables.
 *
 * <p>No step closes a file. The runtime closes every dataset when a step ends, however it ends,
 * and keeps what the step wrote only if the step ends normally.
 */
package carddemo.batch;
