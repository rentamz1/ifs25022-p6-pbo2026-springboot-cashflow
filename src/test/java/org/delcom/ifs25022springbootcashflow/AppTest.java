package org.delcom.ifs25022springbootcashflow;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class AppTest {
    @TempDir
    Path tempDir;

    @Test
    void dotEnvLoadsExistingFile() throws Exception {
        Path env = tempDir.resolve(".env");
        Files.writeString(env, "APP_TEST_DOTENV=loaded\n\n# komentar\nBARIS_TANPA_NILAI\n"
                + "=tanpa-kunci\nAPP_TEST_EXISTING=replace\n");
        System.clearProperty("APP_TEST_DOTENV");
        System.setProperty("APP_TEST_EXISTING", "keep");
        try {
            DotEnv.load(env);
            assertEquals("loaded", System.getProperty("APP_TEST_DOTENV"));
            assertEquals("keep", System.getProperty("APP_TEST_EXISTING"));
            assertNull(System.getProperty("BARIS_TANPA_NILAI"));
        } finally {
            System.clearProperty("APP_TEST_DOTENV");
            System.clearProperty("APP_TEST_EXISTING");
        }
    }

    @Test
    void dotEnvIgnoresMissingFile() {
        Path missing = tempDir.resolve("tidak-ada.env");
        assertDoesNotThrow(() -> DotEnv.load(missing));
    }

    @Test
    void dotEnvDefaultLoadReadsWorkingDirectoryWithoutFailing() {
        assertDoesNotThrow(() -> DotEnv.load());
    }

    @Test
    void dotEnvRejectsUnreadableFile() throws Exception {
        Path directory = Files.createDirectory(tempDir.resolve("folder.env"));
        assertThrows(IllegalStateException.class, () -> DotEnv.load(directory));
    }

    @Test
    void appMainLoadsSpringContext() {
        System.setProperty("spring.main.web-application-type", "servlet");
        System.setProperty("server.port", "0");
        System.setProperty("vaadin.productionMode", "true");
        System.setProperty("spring.datasource.url",
                "jdbc:h2:mem:app-test;DB_CLOSE_DELAY=-1;MODE=PostgreSQL");
        System.setProperty("spring.datasource.username", "sa");
        System.setProperty("spring.datasource.password", "");
        System.setProperty("DB_CONNECTION", "inmemory");
        assertDoesNotThrow(() -> App.main(new String[]{}));
    }
}
