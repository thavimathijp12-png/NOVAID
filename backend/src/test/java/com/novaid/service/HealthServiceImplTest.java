package com.novaid.service;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import com.novaid.config.AppProperties;
import com.novaid.dto.HealthResponse;
import com.novaid.service.impl.HealthServiceImpl;
import java.sql.Connection;
import java.sql.SQLException;
import javax.sql.DataSource;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

class HealthServiceImplTest {

    private DataSource dataSource;
    private HealthServiceImpl healthService;

    @BeforeEach
    void setUp() {
        dataSource = mock(DataSource.class);
        AppProperties props = new AppProperties();
        props.setVersion("0.1.0");
        props.setEnvironment("test");
        healthService = new HealthServiceImpl(dataSource, props, "novaid-backend");
    }

    @Test
    void checkHealthReturnsUpWhenConnectionIsValid() throws Exception {
        Connection connection = mock(Connection.class);
        when(dataSource.getConnection()).thenReturn(connection);
        when(connection.isValid(2)).thenReturn(true);

        HealthResponse response = healthService.checkHealth();

        assertThat(response.status()).isEqualTo("UP");
        assertThat(response.database()).isEqualTo("UP");
        assertThat(response.application()).isEqualTo("novaid-backend");
        assertThat(response.databaseLatencyMs()).isGreaterThanOrEqualTo(0L);
    }

    @Test
    void checkHealthReturnsDegradedWhenDatabaseThrowsSqlException() throws Exception {
        when(dataSource.getConnection()).thenThrow(new SQLException("Connection refused"));

        HealthResponse response = healthService.checkHealth();

        assertThat(response.status()).isEqualTo("DEGRADED");
        assertThat(response.database()).isEqualTo("DOWN");
        assertThat(response.databaseLatencyMs()).isGreaterThanOrEqualTo(0L);
    }
}
