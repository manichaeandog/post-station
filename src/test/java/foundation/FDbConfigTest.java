package foundation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class FDbConfigTest {
    @Test
    void placeholderDoesNotCountAsConfigured(@TempDir Path dir) throws Exception {
        FDbConfig config = FDbConfig.load(write(dir, "CHANGE_ME", "CHANGE_ME"));

        assertFalse(config.credentialsPresent());
        assertTrue(config.missingCredentialMessage().contains("尚未配置"));
        assertTrue(config.missingCredentialMessage().contains("campus_parcel"));
    }

    @Test
    void jdbcUrlOmitsThePassword(@TempDir Path dir) throws Exception {
        FDbConfig config = FDbConfig.load(write(dir, "station_user", "s3cret-value"));

        assertTrue(config.credentialsPresent());
        assertTrue(config.jdbcUrl().contains("campus_parcel"));
        assertFalse(config.jdbcUrl().contains("s3cret-value"));
        assertFalse(config.toString().contains("s3cret-value"));
        assertEquals("station_user", config.user());
    }

    @Test
    void missingKeyIsRejected(@TempDir Path dir) throws Exception {
        Path file = dir.resolve("database.properties");
        Files.writeString(file, "db.host=localhost\n");

        assertThrows(FDataAccessException.class, () -> FDbConfig.load(file));
    }

    private static Path write(Path dir, String user, String password) throws Exception {
        Path file = dir.resolve("database.properties");
        Files.writeString(file, String.join("\n", List.of(
                "db.host=localhost",
                "db.port=3306",
                "db.name=campus_parcel",
                "db.user=" + user,
                "db.password=" + password)));
        return file;
    }
}
