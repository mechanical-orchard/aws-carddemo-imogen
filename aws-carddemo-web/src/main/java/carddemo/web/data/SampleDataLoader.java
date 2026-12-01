package carddemo.web.data;

import com.mechanicalorchard.data.representations.vsam.VsamClusterDefinition;
import com.mechanicalorchard.data.representations.vsam.VsamSqliteClusterAdmin;
import com.mechanicalorchard.data.representations.vsam.VsamSqliteFile;
import java.io.InputStream;
import java.nio.charset.Charset;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.core.io.ClassPathResource;
import org.springframework.stereotype.Component;

/**
 * Loads the sample data that ships with CardDemo. When the application is started with {@code
 * carddemo.sample-data.load=true}, each of the record files in the data directory is replaced at
 * start-up by the content of its sample file; otherwise they are left as they are. The sample
 * files are AWS's own ({@code app/data/EBCDIC} of the CardDemo source), kept under {@code
 * sample-data} among the application's resources.
 *
 * <p>Every field of these files is text or a number written as digit characters, so translating
 * the characters from EBCDIC (code page 037) translates the records, including the last digit of
 * a signed number, which carries the sign.
 */
@Component
public class SampleDataLoader implements ApplicationRunner {

    private static final Logger log = LoggerFactory.getLogger(SampleDataLoader.class);
    private static final Charset EBCDIC = Charset.forName("IBM037");

    private final DataFiles files;
    private final boolean load;

    public SampleDataLoader(DataFiles files, @Value("${carddemo.sample-data.load:false}") boolean load) {
        this.files = files;
        this.load = load;
    }

    @Override
    public void run(ApplicationArguments args) throws Exception {
        if (!load) {
            return;
        }
        Files.createDirectories(files.directory());
        for (Dataset dataset : Dataset.values()) {
            List<byte[]> records = records(dataset);
            replace(dataset, records);
            log.info("Loaded {} records into {}", records.size(), files.path(dataset));
        }
    }

    private static List<byte[]> records(Dataset dataset) throws Exception {
        byte[] all;
        try (InputStream in = new ClassPathResource("sample-data/" + dataset.sampleFile()).getInputStream()) {
            all = in.readAllBytes();
        }
        int length = dataset.recordLength();
        if (all.length % length != 0) {
            throw new IllegalStateException(dataset.sampleFile() + " is not a whole number of " + length + "-byte records");
        }
        List<byte[]> records = new ArrayList<>();
        for (int at = 0; at < all.length; at += length) {
            records.add(new String(all, at, length, EBCDIC).getBytes(StandardCharsets.ISO_8859_1));
        }
        records.sort((a, b) -> Arrays.compareUnsigned(a, 0, dataset.keyLength(), b, 0, dataset.keyLength()));
        return records;
    }

    private void replace(Dataset dataset, List<byte[]> records) throws Exception {
        String path = files.path(dataset).toString();
        try (VsamSqliteClusterAdmin admin = VsamSqliteClusterAdmin.open(path)) {
            if (admin.clusterExists(dataset.name())) {
                admin.deleteCluster(dataset.name());
            }
            admin.defineCluster(VsamClusterDefinition.builder(dataset.name())
                    .primaryKey("pk", 0, dataset.keyLength()).build());
        }
        try (VsamSqliteFile file = new VsamSqliteFile(path)) {
            file.openOutput(dataset.name());
            for (byte[] record : records) {
                file.write(record);
            }
        }
    }
}
