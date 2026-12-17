package com.dyts.lrcs.it;

import com.dyts.lrcs.infrastructure.database.postgres.entity.Users;
import com.dyts.lrcs.infrastructure.database.postgres.entity.UsersOldSchema;
import com.dyts.lrcs.infrastructure.database.postgres.entity.UsersSynchronization;
import com.dyts.lrcs.infrastructure.database.postgres.repository.UserOldSchemaRepository;
import com.dyts.lrcs.infrastructure.database.postgres.repository.UserRepository;
import com.dyts.lrcs.infrastructure.database.postgres.repository.UserSynchronizationRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.jdbc.core.JdbcTemplate;

import java.sql.Timestamp;
import java.util.Map;

import static com.dyts.lrcs.fixtures.UserFixtures.DNI;
import static com.dyts.lrcs.fixtures.UserFixtures.SYNCHRONIZED_STATE;
import static com.dyts.lrcs.fixtures.UserFixtures.synchronization;
import static com.dyts.lrcs.fixtures.UserFixtures.users;
import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.entry;

/**
 * The JPA entities map to the real tables and columns in the {@code results} and {@code public} schemas.
 */
class UserRepositoriesIT extends AbstractIntegrationTest {

    private static final String SELECT_USER =
            "SELECT dni, username, password, document_type, name, last_name, email, state, rol, source "
                    + "FROM results.users WHERE username = ?";
    private static final String SELECT_LEGACY_USER =
            "SELECT username, password, document_type, name, lastname, email, state, rol, create_time "
                    + "FROM public.users WHERE username = ?";
    private static final String SELECT_SYNCHRONIZATION =
            "SELECT dni, document_type, first_name, last_name, email, state "
                    + "FROM results.user_synchronization WHERE dni = ?";

    @Autowired
    private UserRepository userRepository;

    @Autowired
    private UserOldSchemaRepository userOldSchemaRepository;

    @Autowired
    private UserSynchronizationRepository userSynchronizationRepository;

    @Autowired
    private JdbcTemplate jdbcTemplate;

    @BeforeEach
    void cleanTables() {
        userRepository.deleteAll();
        userOldSchemaRepository.deleteAll();
        userSynchronizationRepository.deleteAll();
    }

    @Test
    void usersAreStoredInResultsUsers() {
        Users user = users();

        userRepository.save(user);

        Map<String, Object> row = jdbcTemplate.queryForMap(SELECT_USER, DNI);
        assertThat(row).containsOnly(
                entry("dni", user.getDni()),
                entry("username", user.getUsername()),
                entry("password", user.getPassword()),
                entry("document_type", user.getDocumentType()),
                entry("name", user.getName()),
                entry("last_name", user.getLastName()),
                entry("email", user.getEmail()),
                entry("state", user.getState()),
                entry("rol", user.getRol()),
                entry("source", user.getSource()));
        assertThat(userRepository.findById(DNI)).contains(user);
    }

    @Test
    void legacyUsersAreStoredInPublicUsers() {
        Users user = users();
        Timestamp createTime = new Timestamp(System.currentTimeMillis());
        UsersOldSchema legacy = UsersOldSchema.builder()
                .withUsername(user.getUsername())
                .withPassword(user.getPassword())
                .withDocumentType(user.getDocumentType())
                .withName(user.getName())
                .withLastName(user.getLastName())
                .withEmail(user.getEmail())
                .withState(user.getState())
                .withRol(user.getRol())
                .withCreateTime(createTime)
                .build();

        userOldSchemaRepository.save(legacy);

        Map<String, Object> row = jdbcTemplate.queryForMap(SELECT_LEGACY_USER, DNI);
        assertThat(row).containsOnly(
                entry("username", legacy.getUsername()),
                entry("password", legacy.getPassword()),
                entry("document_type", legacy.getDocumentType()),
                entry("name", legacy.getName()),
                entry("lastname", legacy.getLastName()),
                entry("email", legacy.getEmail()),
                entry("state", legacy.getState()),
                entry("rol", legacy.getRol()),
                entry("create_time", createTime));
    }

    @Test
    void synchronizationsAreStoredInResultsUserSynchronization() {
        UsersSynchronization synchronization = synchronization();
        synchronization.setState(SYNCHRONIZED_STATE);

        userSynchronizationRepository.save(synchronization);

        Map<String, Object> row = jdbcTemplate.queryForMap(SELECT_SYNCHRONIZATION, DNI);
        assertThat(row).containsOnly(
                entry("dni", synchronization.getDni()),
                entry("document_type", synchronization.getDocumentType()),
                entry("first_name", synchronization.getFirstName()),
                entry("last_name", synchronization.getLastName()),
                entry("email", synchronization.getEmail()),
                entry("state", SYNCHRONIZED_STATE));
    }
}
