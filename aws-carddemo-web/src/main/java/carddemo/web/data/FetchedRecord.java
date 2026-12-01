package carddemo.web.data;

/**
 * The record a page edits, as it was when the page was made: its key and its bytes. A screen that
 * shows a record for editing keeps this in what the page carries ({@link RecordFile#fetched}) and
 * hands it back with the save ({@link RecordFile#save}), which rejects another key and notices a
 * change made in between.
 *
 * @param key the key of the record that was read
 * @param image the record as it was read, one character per byte
 */
public record FetchedRecord(String key, String image) {
}
