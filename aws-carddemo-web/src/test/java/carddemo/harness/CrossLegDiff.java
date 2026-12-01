package carddemo.harness;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.HexFormat;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

/** Compares what the two sides showed and wrote in one test. */
final class CrossLegDiff {

    /** One difference; {@code allowedBy} names the allow-file entry that covers it, if any. */
    record Difference(String kind, int step, String action, String screen, String subject, String aspect,
            String legacy, String replica, String allowedBy) {

        String describe() {
            if (kind.equals("data")) {
                return "data file " + screen + " record " + subject + " " + aspect + ": COBOL side [" + legacy
                        + "] Java side [" + replica + "]";
            }
            return "step " + step + " (" + action + ") screen " + screen + " " + subject + " " + aspect
                    + ": COBOL side [" + legacy + "] Java side [" + replica + "]";
        }
    }

    private CrossLegDiff() {}

    static List<Difference> screens(String test, List<Snapshot> legacy, List<Snapshot> replica, AllowList allow) {
        List<Difference> out = new ArrayList<>();
        int n = Math.max(legacy.size(), replica.size());
        for (int i = 0; i < n; i++) {
            if (i >= legacy.size() || i >= replica.size()) {
                Snapshot only = i < legacy.size() ? legacy.get(i) : replica.get(i);
                out.add(new Difference("screen", i, only.action(), only.screen(), "(step)", "present",
                        i < legacy.size() ? "reached" : "not reached", i < replica.size() ? "reached" : "not reached",
                        null));
                continue;
            }
            Snapshot l = legacy.get(i);
            Snapshot r = replica.get(i);
            if (!l.screen().equals(r.screen())) {
                out.add(diff(test, i, l, "(screen)", "screen", l.screen(), r.screen(), allow));
                continue;
            }
            if (!l.text().equals(r.text())) {
                out.add(diff(test, i, l, "(text)", "value", l.text(), r.text(), allow));
            }
            Set<String> names = new LinkedHashSet<>(l.fields().keySet());
            names.addAll(r.fields().keySet());
            for (String name : names) {
                Snapshot.FieldState lf = l.fields().getOrDefault(name, Snapshot.FieldState.missing());
                Snapshot.FieldState rf = r.fields().getOrDefault(name, Snapshot.FieldState.missing());
                if (lf.present() != rf.present()) {
                    out.add(diff(test, i, l, name, "present", lf.present() ? "shown" : "absent",
                            rf.present() ? "shown" : "absent", allow));
                    continue;
                }
                // Content hidden on both sides is not visible to anyone, so it is not compared.
                if (!(lf.hidden() && rf.hidden()) && !lf.value().equals(rf.value())) {
                    out.add(diff(test, i, l, name, "value", lf.value(), rf.value(), allow));
                }
                if (lf.editable() != rf.editable()) {
                    out.add(diff(test, i, l, name, "editable", String.valueOf(lf.editable()),
                            String.valueOf(rf.editable()), allow));
                }
                if (lf.hidden() != rf.hidden()) {
                    out.add(diff(test, i, l, name, "hidden", String.valueOf(lf.hidden()),
                            String.valueOf(rf.hidden()), allow));
                }
            }
        }
        return out;
    }

    private static Difference diff(String test, int step, Snapshot at, String subject, String aspect, String legacy,
            String replica, AllowList allow) {
        AllowList.Entry e = allow.screenDifference(test, step, at.screen(), subject, aspect, legacy, replica);
        return new Difference("screen", step, at.action(), at.screen(), subject, aspect, legacy, replica,
                e == null ? null : e.source() + ": " + e.str("reason"));
    }

    static List<Difference> data(String test, Map<String, Map<String, String>> legacy,
            Map<String, Map<String, String>> replica, AllowList allow) {
        List<Difference> out = new ArrayList<>();
        Set<String> datasets = new TreeSet<>(legacy.keySet());
        datasets.addAll(replica.keySet());
        for (String ds : datasets) {
            Map<String, String> l = legacy.getOrDefault(ds, Map.of());
            Map<String, String> r = replica.getOrDefault(ds, Map.of());
            Set<String> keys = new TreeSet<>(l.keySet());
            keys.addAll(r.keySet());
            for (String key : keys) {
                String lk = l.get(key);
                String rk = r.get(key);
                String shownKey = printable(key);
                if (lk == null || rk == null) {
                    out.add(new Difference("data", -1, "", ds, shownKey, "record",
                            lk == null ? "absent" : "present", rk == null ? "absent" : "present", null));
                    continue;
                }
                if (lk.equals(rk)) {
                    continue;
                }
                byte[] lb = HexFormat.of().parseHex(lk);
                byte[] rb = HexFormat.of().parseHex(rk);
                if (lb.length != rb.length) {
                    out.add(new Difference("data", -1, "", ds, shownKey, "length", String.valueOf(lb.length),
                            String.valueOf(rb.length), null));
                    continue;
                }
                int i = 0;
                while (i < lb.length) {
                    if (lb[i] == rb[i]) {
                        i++;
                        continue;
                    }
                    int start = i;
                    AllowList.Entry mask = allow.maskedByte(test, ds, i);
                    while (i < lb.length && lb[i] != rb[i] && allow.maskedByte(test, ds, i) == mask) {
                        i++;
                    }
                    out.add(new Difference("data", -1, "", ds, shownKey, "bytes " + start + "-" + (i - 1),
                            show(lb, start, i), show(rb, start, i),
                            mask == null ? null : mask.source() + ": " + mask.str("reason")));
                }
            }
        }
        return out;
    }

    private static String printable(String hexKey) {
        byte[] b = HexFormat.of().parseHex(hexKey);
        for (byte x : b) {
            if (x < 0x20 || x > 0x7e) {
                return "x'" + hexKey + "'";
            }
        }
        return new String(b, StandardCharsets.ISO_8859_1);
    }

    private static String show(byte[] b, int from, int to) {
        int end = Math.min(to, from + 40);
        StringBuilder text = new StringBuilder();
        for (int i = from; i < end; i++) {
            text.append(b[i] >= 0x20 && b[i] <= 0x7e ? (char) b[i] : '.');
        }
        return "x'" + HexFormat.of().formatHex(b, from, end) + "' " + text + (end < to ? " ..." : "");
    }
}
