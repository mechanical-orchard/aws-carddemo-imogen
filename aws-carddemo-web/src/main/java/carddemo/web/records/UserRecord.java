package carddemo.web.records;

/**
 * One user of the application: the sign-on id, name, password and type.
 * A record of the USRSEC file, 80 bytes; it follows the record layout CSUSR01Y of the original.
 *
 * <p>A new record holds spaces in character fields and zeros in numeric ones. Every field is
 * kept as the characters stored, at its full length, so a record that is read and written back
 * is unchanged byte for byte, the unused bytes at its end included.
 */
public final class UserRecord {

    /** The length of the record in bytes. */
    public static final int LENGTH = 80;

    private String id = RecordCodec.text("", 8);
    private String firstName = RecordCodec.text("", 20);
    private String lastName = RecordCodec.text("", 20);
    private String password = RecordCodec.text("", 8);
    private String type = RecordCodec.text("", 1);
    private String unusedEnd = RecordCodec.text("", 23);

    /** Reads a record as the file holds it. */
    public static UserRecord decode(byte[] bytes) {
        RecordCodec.Reader in = RecordCodec.reader(bytes, LENGTH);
        UserRecord r = new UserRecord();
        r.id = in.text(8);
        r.firstName = in.text(20);
        r.lastName = in.text(20);
        r.password = in.text(8);
        r.type = in.text(1);
        r.unusedEnd = in.text(23);
        return r;
    }

    /** The record as the file holds it. */
    public byte[] encode() {
        return RecordCodec.writer(LENGTH)
                .text(id, 8)
                .text(firstName, 20)
                .text(lastName, 20)
                .text(password, 8)
                .text(type, 1)
                .text(unusedEnd, 23)
                .bytes();
    }

    /** The user id, the key of the file. Eight characters. */
    public String getId() {
        return id;
    }

    public void setId(String id) {
        this.id = RecordCodec.text(id, 8);
    }

    /** 20 characters. */
    public String getFirstName() {
        return firstName;
    }

    public void setFirstName(String firstName) {
        this.firstName = RecordCodec.text(firstName, 20);
    }

    /** 20 characters. */
    public String getLastName() {
        return lastName;
    }

    public void setLastName(String lastName) {
        this.lastName = RecordCodec.text(lastName, 20);
    }

    /** Eight characters. */
    public String getPassword() {
        return password;
    }

    public void setPassword(String password) {
        this.password = RecordCodec.text(password, 8);
    }

    /** {@code A} for an administrator, {@code U} for a regular user. One character. */
    public String getType() {
        return type;
    }

    public void setType(String type) {
        this.type = RecordCodec.text(type, 1);
    }
}
