package com.messenger.server;

import com.fasterxml.jackson.databind.ObjectMapper;
import com.messenger.server.config.ApplicationProperties;
import com.messenger.server.config.DataSourceFactory;
import com.messenger.server.persistence.MigrationRunner;
import com.messenger.server.protocol.MessageDispatcher;
import com.messenger.server.protocol.MessageHandler;
import com.messenger.server.protocol.handlers.LoginHandler;
import com.messenger.server.protocol.handlers.SendMessageHandler;
import com.messenger.server.repository.JdbcUserRepository;
import com.messenger.server.repository.UserRepository;
import com.messenger.server.security.BCryptPasswordHasher;
import com.messenger.server.security.PasswordHasher;
import com.messenger.server.service.AuthService;
import com.messenger.server.service.SessionRegistry;
import com.messenger.server.transport.TcpMessengerServer;
import com.zaxxer.hikari.HikariDataSource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.time.Clock;
import java.util.List;

/**
 * Application entry point. Performs the wiring that a DI container would
 * normally do: load configuration, build the data source, run migrations,
 * instantiate services and protocol handlers, hand control to the TCP
 * transport.
 */
public final class ServerApplication {

    private static final Logger log = LoggerFactory.getLogger(ServerApplication.class);

    public static void main(String[] args) {
        ApplicationProperties props = ApplicationProperties.load();

        log.info("Starting Messenger server");
        log.info("  server.port        = {}", props.serverPort());
        log.info("  datasource.url     = {}", props.jdbcUrl());
        log.info("  datasource.user    = {}", props.datasourceUsername());
        log.info("  liquibase.changelog= {}", props.liquibaseChangelog());

        HikariDataSource dataSource = DataSourceFactory.create(props);
        try {
            new MigrationRunner(
                    dataSource,
                    props.liquibaseChangelog(),
                    props.datasourceStartupRetries(),
                    props.datasourceStartupRetryDelayMs()
            ).migrate();

            UserRepository userRepository = new JdbcUserRepository(dataSource);
            long userCount = userRepository.countUsers();
            log.info("Schema is ready, {} user(s) loaded from 'users' table: {}",
                    userCount, userRepository.findAllUsernames());
            if (userCount == 0) {
                log.warn("No users in database — login will be impossible. Check the seed migration.");
            }

            PasswordHasher hasher = new BCryptPasswordHasher();
            AuthService authService = new AuthService(userRepository, hasher);
            SessionRegistry registry = new SessionRegistry(userRepository);
            ObjectMapper mapper = new ObjectMapper();

            List<MessageHandler> handlers = List.of(
                    new LoginHandler(authService, registry),
                    new SendMessageHandler(registry, Clock.systemUTC())
            );
            MessageDispatcher dispatcher = new MessageDispatcher(handlers);

            TcpMessengerServer server = new TcpMessengerServer(
                    props.serverPort(), dispatcher, registry, mapper);

            Runtime.getRuntime().addShutdownHook(new Thread(() -> {
                log.info("Shutdown signal received");
                server.close();
                dataSource.close();
            }, "shutdown"));

            server.start();
        } catch (Exception e) {
            log.error("Fatal startup error", e);
            dataSource.close();
            System.exit(1);
        }
    }
}
