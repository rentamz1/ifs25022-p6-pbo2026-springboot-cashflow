package org.delcom.ifs25022springbootcashflow.adapter.repository;

import org.springframework.beans.factory.config.YamlPropertiesFactoryBean;
import org.springframework.core.io.ClassPathResource;
import org.springframework.jdbc.core.JdbcTemplate;
import org.springframework.jdbc.datasource.DriverManagerDataSource;

import java.util.Properties;

final class TestDatabase {
    private TestDatabase() {
    }

    static JdbcTemplate freshJdbcTemplate() {
        YamlPropertiesFactoryBean yaml = new YamlPropertiesFactoryBean();
        yaml.setResources(new ClassPathResource("application-test.yaml"));
        Properties properties = yaml.getObject();
        DriverManagerDataSource dataSource = new DriverManagerDataSource(
                properties.getProperty("spring.datasource.url"),
                properties.getProperty("spring.datasource.username"),
                properties.getProperty("spring.datasource.password", ""));
        dataSource.setDriverClassName(properties.getProperty("spring.datasource.driver-class-name"));
        JdbcTemplate jdbcTemplate = new JdbcTemplate(dataSource);
        jdbcTemplate.execute("DROP ALL OBJECTS");
        return jdbcTemplate;
    }
}
