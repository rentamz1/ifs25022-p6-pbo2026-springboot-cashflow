package org.delcom.ifs25022springbootcashflow.config;

import org.delcom.ifs25022springbootcashflow.adapter.ai.InMemoryFinanceAiService;
import org.delcom.ifs25022springbootcashflow.adapter.ai.OpenAiFinanceService;
import org.delcom.ifs25022springbootcashflow.adapter.repository.SchemaInitializer;
import org.delcom.ifs25022springbootcashflow.domain.repository.IFinanceAiService;
import org.h2.jdbcx.JdbcDataSource;
import org.junit.jupiter.api.Test;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.test.context.ConfigDataApplicationContextInitializer;
import org.springframework.boot.test.context.runner.ApplicationContextRunner;
import org.springframework.core.env.StandardEnvironment;
import org.springframework.mock.env.MockEnvironment;

import java.nio.file.Files;
import java.nio.file.Path;
import javax.sql.DataSource;
import static org.junit.jupiter.api.Assertions.*;

class AppConfigTest {
    @Test
    void importsExtensionlessEnvironmentFile() throws Exception {
        Path environmentFile = Files.createTempFile(Path.of("target"), "cashflow-test-", ".env");
        try {
            Files.writeString(environmentFile, "CASHFLOW_DOTENV_IMPORT_TEST=test-value\n");
            String importLocation = "optional:" + environmentFile.toUri() + "[.properties]";

            new ApplicationContextRunner()
                    .withInitializer(new ConfigDataApplicationContextInitializer())
                    .withPropertyValues("spring.config.import=" + importLocation)
                    .run(context -> assertEquals("test-value",
                            context.getEnvironment().getProperty("CASHFLOW_DOTENV_IMPORT_TEST")));
        } finally {
            Files.deleteIfExists(environmentFile);
        }
    }

    @Test
    void inMemoryConnectionSelectsEmbeddedDatabase() {
        new ApplicationContextRunner()
                .withUserConfiguration(AppConfig.class)
                .withPropertyValues("DB_CONNECTION=inmemory")
                .run(context -> {
                    assertTrue(context.containsBean("inMemoryDataSource"));
                    SchemaInitializer schemaInitializer = context.getBean(SchemaInitializer.class);
                    assertDoesNotThrow(schemaInitializer::initialize);
                    assertDoesNotThrow(() -> {
                        try (var connection = context.getBean(DataSource.class).getConnection();
                             var statement = connection.createStatement();
                             var resultSet = statement.executeQuery("SELECT COUNT(*) FROM users")) {
                            assertTrue(resultSet.next());
                        }
                    });
                });
    }

    @Test
    void configCreatesAllBeansAndRunner() throws Exception {
        JdbcDataSource dataSource = new JdbcDataSource();
        dataSource.setURL("jdbc:h2:mem:config-test-" + System.nanoTime()
                + ";DB_CLOSE_DELAY=-1;MODE=PostgreSQL");
        dataSource.setUser("sa");

        AppConfig config = new AppConfig();
        assertNotNull(config.schemaInitializer(dataSource));
        assertNotNull(config.userRepository(dataSource));
        assertNotNull(config.transactionRepository(dataSource));
        assertNotNull(config.fileStorage(new StandardEnvironment()));
        assertNotNull(config.authUseCase(config.userRepository(dataSource)));
        assertNotNull(config.financeUseCase(config.transactionRepository(dataSource)));
        assertNotNull(config.userUseCase(config.userRepository(dataSource)));

        MockEnvironment environment = new MockEnvironment();
        environment.setProperty("DB_CONNECTION", "inmemory");
        IFinanceAiService ai = config.financeAiService(environment);
        assertInstanceOf(InMemoryFinanceAiService.class, ai);
        MockEnvironment openAiEnvironment = new MockEnvironment();
        openAiEnvironment.setProperty("OPENAI_ENDPOINT", "https://example.invalid");
        openAiEnvironment.setProperty("OPENAI_API_KEY", "test-key");
        openAiEnvironment.setProperty("OPENAI_MODEL", "model");
        assertInstanceOf(OpenAiFinanceService.class, config.financeAiService(openAiEnvironment));
        assertInstanceOf(InMemoryFinanceAiService.class,
                config.financeAiService(new MockEnvironment()));
        MockEnvironment noKeyOnlineEnvironment = new MockEnvironment();
        noKeyOnlineEnvironment.setProperty("AI_PROVIDER", "openai");
        assertThrows(IllegalStateException.class,
                () -> config.financeAiService(noKeyOnlineEnvironment));
        assertNotNull(config.financeAiUseCase(ai, config.transactionRepository(dataSource)));

        var runner = config.applicationRunner(config.schemaInitializer(dataSource),
                config.authUseCase(config.userRepository(dataSource)), environment);
        runner.run(new ApplicationArguments() {
            @Override public String[] getSourceArgs() { return new String[0]; }
            @Override public java.util.Set<String> getOptionNames() { return java.util.Set.of(); }
            @Override public java.util.List<String> getOptionValues(String name) {
                return java.util.List.of();
            }
            @Override public boolean containsOption(String name) { return false; }
            @Override public java.util.List<String> getNonOptionArgs() {
                return java.util.List.of();
            }
        });

        MockEnvironment webEnvironment = new MockEnvironment();
        webEnvironment.setProperty("UPLOAD_DIR", "target/config-uploads");
        assertDoesNotThrow(() -> config.fileStorage(webEnvironment).getUploadDirectory());
    }

    @Test
    void aiProviderAliasesAndLegacyKeyAreSupported() {
        AppConfig config = new AppConfig();
        MockEnvironment local = new MockEnvironment();
        local.setProperty("AI_PROVIDER", "local");
        local.setProperty("OPENAI_API_KEY", "configured-key");
        assertInstanceOf(InMemoryFinanceAiService.class, config.financeAiService(local));

        MockEnvironment inMemory = new MockEnvironment();
        inMemory.setProperty("AI_PROVIDER", "inmemory");
        assertInstanceOf(InMemoryFinanceAiService.class, config.financeAiService(inMemory));

        MockEnvironment legacyKey = new MockEnvironment();
        legacyKey.setProperty("AI_PROVIDER", "online");
        legacyKey.setProperty("OPENAI_KEY", "legacy-key");
        assertInstanceOf(OpenAiFinanceService.class, config.financeAiService(legacyKey));

        MockEnvironment blankPrimaryKey = new MockEnvironment();
        blankPrimaryKey.setProperty("AI_PROVIDER", "openai");
        blankPrimaryKey.setProperty("OPENAI_API_KEY", " ");
        blankPrimaryKey.setProperty("OPENAI_KEY", "legacy-key");
        assertInstanceOf(OpenAiFinanceService.class, config.financeAiService(blankPrimaryKey));

        MockEnvironment bothKeys = new MockEnvironment();
        bothKeys.setProperty("OPENAI_API_KEY", "primary-key");
        bothKeys.setProperty("OPENAI_KEY", "legacy-key");
        assertInstanceOf(OpenAiFinanceService.class, config.financeAiService(bothKeys));

        MockEnvironment unsupported = new MockEnvironment();
        unsupported.setProperty("AI_PROVIDER", "unsupported");
        unsupported.setProperty("OPENAI_API_KEY", "configured-key");
        assertThrows(IllegalArgumentException.class, () -> config.financeAiService(unsupported));
    }
}
