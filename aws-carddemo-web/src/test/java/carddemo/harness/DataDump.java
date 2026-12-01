package carddemo.harness;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.sql.Connection;
import java.sql.DriverManager;
import java.sql.ResultSet;
import java.sql.Statement;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.stream.Stream;

/**
 * Every record of every data file in a directory, as hex, keyed by file and record key. Files
 * that are not record files (for example the job queue the reports screen writes) are held as
 * one record with an empty key.
 */
public final class DataDump {

    private DataDump() {}

    public static Map<String, Map<String, String>> of(Path dir) {
        Map<String, Map<String, String>> dump = new TreeMap<>();
        if (dir == null || !Files.isDirectory(dir)) {
            return dump;
        }
        List<Path> files = new ArrayList<>();
        try (Stream<Path> s = Files.list(dir)) {
            s.filter(Files::isRegularFile).sorted().forEach(files::add);
        } catch (IOException e) {
            throw new UncheckedIOException(e);
        }
        for (Path file : files) {
            String name = file.getFileName().toString();
            if (name.endsWith(".sqlite")) {
                String dataset = name.substring(0, name.length() - ".sqlite".length()).toUpperCase(java.util.Locale.ROOT);
                if (isAlternateIndexFile(dataset)) {
                    continue;
                }
                dump.put(dataset, records(file));
            } else if (!name.contains(".sqlite-") && !name.startsWith(".")) {
                try {
                    Map<String, String> one = new LinkedHashMap<>();
                    one.put("", HexFormat.of().formatHex(Files.readAllBytes(file)));
                    dump.put(name, one);
                } catch (IOException e) {
                    throw new UncheckedIOException(e);
                }
            }
        }
        return dump;
    }

    private static boolean isAlternateIndexFile(String dataset) {
        for (ScreenData.AlternateIndex ix : ScreenData.AlternateIndex.values()) {
            if (ix.name().equals(dataset)) {
                return true;
            }
        }
        return false;
    }

    private static Map<String, String> records(Path file) {
        Map<String, String> out = new TreeMap<>();
        try (Connection c = DriverManager.getConnection("jdbc:sqlite:" + file);
                Statement st = c.createStatement()) {
            List<String> tables = new ArrayList<>();
            try (ResultSet rs = st.executeQuery(
                    "select name from sqlite_master where type='table' and name not like '\\_%' escape '\\'"
                            + " and name not like 'sqlite_%'")) {
                while (rs.next()) {
                    tables.add(rs.getString(1));
                }
            }
            for (String table : tables) {
                try (ResultSet rs = st.executeQuery("select * from \"" + table + "\"")) {
                    int recordColumn = rs.findColumn("record");
                    while (rs.next()) {
                        out.put(HexFormat.of().formatHex(rs.getBytes(1)), HexFormat.of().formatHex(rs.getBytes(recordColumn)));
                    }
                }
            }
        } catch (Exception e) {
            throw new IllegalStateException("could not read data file " + file, e);
        }
        return out;
    }
}
