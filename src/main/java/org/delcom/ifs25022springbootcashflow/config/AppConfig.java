package org.delcom.ifs25022springbootcashflow.config;

import org.delcom.ifs25022springbootcashflow.adapter.ai.InMemoryFinanceAiService;
import org.delcom.ifs25022springbootcashflow.adapter.ai.OpenAiFinanceService;
import org.delcom.ifs25022springbootcashflow.adapter.repository.JdbcTransactionRepository;
import org.delcom.ifs25022springbootcashflow.adapter.repository.JdbcUserRepository;
import org.delcom.ifs25022springbootcashflow.adapter.repository.SchemaInitializer;
import org.delcom.ifs25022springbootcashflow.adapter.storage.FileStorage;
import org.delcom.ifs25022springbootcashflow.domain.repository.IFinanceAiService;
import org.delcom.ifs25022springbootcashflow.domain.repository.ITransactionRepository;
import org.delcom.ifs25022springbootcashflow.domain.repository.IUserRepository;
import org.delcom.ifs25022springbootcashflow.usecase.AuthUseCase;
import org.delcom.ifs25022springbootcashflow.usecase.FinanceAiUseCase;
import org.delcom.ifs25022springbootcashflow.usecase.FinanceUseCase;
import org.delcom.ifs25022springbootcashflow.usecase.UserUseCase;
import org.springframework.boot.ApplicationArguments;
import org.springframework.boot.ApplicationRunner;
import org.springframework.boot.autoconfigure.condition.ConditionalOnProperty;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.core.env.Environment;
import org.springframework.jdbc.datasource.DriverManagerDataSource;
import org.springframework.web.servlet.config.annotation.ResourceHandlerRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import javax.sql.DataSource;
import java.nio.file.Path;

@Configuration
public class AppConfig implements WebMvcConfigurer {
    @Bean
    @ConditionalOnProperty(name = "DB_CONNECTION", havingValue = "inmemory")
    public DataSource inMemoryDataSource() {
        DriverManagerDataSource dataSource = new DriverManagerDataSource();
        dataSource.setUrl("jdbc:h2:mem:cashflow;DB_CLOSE_DELAY=-1;MODE=PostgreSQL");
        dataSource.setUsername("sa");
        dataSource.setPassword("");
        return dataSource;
    }

    @Bean
    public SchemaInitializer schemaInitializer(DataSource dataSource) {
        return new SchemaInitializer(dataSource);
    }

    @Bean
    public IUserRepository userRepository(DataSource dataSource) {
        return new JdbcUserRepository(dataSource);
    }

    @Bean
    public ITransactionRepository transactionRepository(DataSource dataSource) {
        return new JdbcTransactionRepository(dataSource);
    }

    @Bean
    public IFinanceAiService financeAiService(Environment environment) {
        String provider = environment.getProperty("AI_PROVIDER", "auto").trim();
        String apiKey = firstConfigured(environment.getProperty("OPENAI_API_KEY"),
                environment.getProperty("OPENAI_KEY"));
        if ("local".equalsIgnoreCase(provider) || "inmemory".equalsIgnoreCase(provider)
                || ("auto".equalsIgnoreCase(provider) && apiKey.isBlank())) {
            return new InMemoryFinanceAiService();
        }
        if (!"auto".equalsIgnoreCase(provider) && !"openai".equalsIgnoreCase(provider)
                && !"online".equalsIgnoreCase(provider)) {
            throw new IllegalArgumentException("AI_PROVIDER harus auto, local, atau openai");
        }
        if (apiKey.isBlank()) {
            throw new IllegalStateException("OPENAI_API_KEY wajib diatur untuk layanan AI online");
        }
        return new OpenAiFinanceService(
                environment.getProperty("OPENAI_ENDPOINT", "https://delcom.org/api/v1"),
                apiKey,
                environment.getProperty("OPENAI_MODEL", "gpt-4o-mini"));
    }

    private String firstConfigured(String primary, String fallback) {
        if (primary != null && !primary.isBlank()) {
            return primary.trim();
        }
        return fallback == null ? "" : fallback.trim();
    }

    @Bean
    public FileStorage fileStorage(Environment environment) {
        return new FileStorage(environment.getProperty("UPLOAD_DIR", "uploads"));
    }

    @Bean
    public AuthUseCase authUseCase(IUserRepository userRepository) {
        return new AuthUseCase(userRepository);
    }

    @Bean
    public FinanceUseCase financeUseCase(ITransactionRepository transactionRepository) {
        return new FinanceUseCase(transactionRepository);
    }

    @Bean
    public FinanceAiUseCase financeAiUseCase(IFinanceAiService financeAiService,
                                             ITransactionRepository transactionRepository) {
        return new FinanceAiUseCase(financeAiService, transactionRepository);
    }

    @Bean
    public UserUseCase userUseCase(IUserRepository userRepository) {
        return new UserUseCase(userRepository);
    }

    @Bean
    public ApplicationRunner applicationRunner(SchemaInitializer schemaInitializer,
                                               AuthUseCase authUseCase,
                                               Environment environment) {
        return (ApplicationArguments arguments) -> {
            schemaInitializer.initialize();
            authUseCase.ensureRootAdmin(
                    environment.getProperty("ROOT_USERNAME", "admin"),
                    environment.getProperty("ROOT_PASSWORD", "admin"));
        };
    }

    @Override
    public void addResourceHandlers(ResourceHandlerRegistry registry) {
        registry.addResourceHandler("/uploads/**")
                .addResourceLocations("file:" + Path.of(
                        System.getProperty("UPLOAD_DIR",
                                System.getenv().getOrDefault("UPLOAD_DIR", "uploads"))).toAbsolutePath() + "/");
    }
}
