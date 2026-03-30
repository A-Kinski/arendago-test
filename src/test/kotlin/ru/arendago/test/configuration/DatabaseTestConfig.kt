package ru.arendago.test.configuration

import org.springframework.boot.test.context.TestConfiguration
import org.springframework.context.annotation.Bean
import org.springframework.jdbc.core.simple.JdbcClient
import javax.sql.DataSource

@TestConfiguration
class DatabaseTestConfig {

    @Bean
    fun jdbcClient(dataSource: DataSource): JdbcClient {
        return JdbcClient.create(dataSource)
    }
}