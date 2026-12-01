package carddemo.web.data;

import java.util.List;

/**
 * One page of a list, read from a {@link Browse}.
 *
 * @param rows the records of the page in ascending key order, whichever way they were read; a
 *     page read backward that ran into the top of the file holds the rows nearest the top
 * @param end how the read that ended the page ended: normally when the page is full; with the
 *     end of the file when the file ran out first (the bottom of the list reading forward, the
 *     top reading backward), with the rows read until then; any other status is the failed read
 *     that ended the page
 * @param beyond for a full page, the record that follows it in the reading direction, or null
 *     when the page ends exactly at the end of the file
 */
public record Page<R>(List<R> rows, FileResult end, R beyond) {

    /** The answer of the read that ended the page. */
    public FileStatus status() {
        return end.status();
    }

    /** True when the page is full and at least one more record follows in the reading direction. */
    public boolean hasMore() {
        return beyond != null;
    }

    /**
     * True when the page is full and the read after it went past the end of the file: no record lies beyond
     * the page in the reading direction. {@link #end()} then still says how the fill ended, which
     * is normally.
     */
    public boolean ranOffTheFile() {
        return end.isNormal() && !hasMore();
    }
}
