package bg.tues.echo12;

import java.io.IOException;
import java.lang.annotation.ElementType;
import java.lang.annotation.Retention;
import java.lang.annotation.RetentionPolicy;
import java.lang.annotation.Target;

import javax.sql.DataSource;

import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.test.context.TestConfiguration;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Import;
import org.springframework.test.context.ActiveProfiles;

import com.zaxxer.hikari.HikariDataSource;

import io.zonky.test.db.postgres.embedded.EmbeddedPostgres;

/** Starts the whole backend against a temporary PostgreSQL with the real schema and rooms. */
@Target(ElementType.TYPE)
@Retention(RetentionPolicy.RUNTIME)
@SpringBootTest(properties = "spring.main.banner-mode=off")
@ActiveProfiles("test")
@AutoConfigureMockMvc
@Import(DatabaseTest.TemporaryPostgres.class)
public @interface DatabaseTest {

    @TestConfiguration
    class TemporaryPostgres {

        @Bean(destroyMethod = "close")
        EmbeddedPostgres postgres() throws IOException {
            return EmbeddedPostgres.start();
        }

        @Bean
        DataSource dataSource(EmbeddedPostgres postgres) {
            HikariDataSource connections = new HikariDataSource();
            connections.setDataSource(postgres.getPostgresDatabase());
            connections.setMaximumPoolSize(2);
            connections.setConnectionTimeout(3000);
            return connections;
        }
    }
}
