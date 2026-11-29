package cz.fit.mit.Animal_Habitat_Sightings;

import cz.fit.mit.Animal_Habitat_Sightings.config.DatabaseConfig;
import cz.fit.mit.Animal_Habitat_Sightings.service.DatabaseService;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

import static org.assertj.core.api.Assertions.assertThat;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;

/**
* The connection state machine.
*
* <p>UNKNOWN probes once and remembers the answer. UP is trusted, because
* every query opens its own connection anyway. DOWN is not probed again, so
* the user has to retry from the connection form.
*/
class ConnectionStateMachineTest {

    private DatabaseService service;

    @BeforeEach
    void setUp() {
        DatabaseConfig.initialise(null, null, null);
        service = spy(new DatabaseService());
    }

    @AfterEach
    void tearDown() {
        DatabaseConfig.initialise(null, null, null);
    }

    @Test
    void anUnknownStateProbesOnceAndThenTrustsTheAnswer() {
        doReturn(null).when(service).probeCurrentConnection();

        assertThat(service.ensureConnected()).isTrue();
        assertThat(DatabaseConfig.state()).isEqualTo(DatabaseConfig.State.UP);

        // The second call must not open another connection.
        assertThat(service.ensureConnected()).isTrue();
        verify(service, times(1)).probeCurrentConnection();
    }

    @Test
    void aFailedProbeRecordsTheErrorAndStopsProbing() {
        doReturn("ORA-12170: TNS connect timeout")
        .when(service).probeCurrentConnection();

        assertThat(service.ensureConnected()).isFalse();
        assertThat(DatabaseConfig.state()).isEqualTo(DatabaseConfig.State.DOWN);
        assertThat(DatabaseConfig.lastError()).isEqualTo("ORA-12170: TNS connect timeout");

        // DOWN is not probed again: the user has to retry from the form.
        assertThat(service.ensureConnected()).isFalse();
        verify(service, times(1)).probeCurrentConnection();
    }

    @Test
    void anUpStateIsTrustedWithoutAnyConnection() {
        DatabaseConfig.markUp();

        assertThat(service.ensureConnected()).isTrue();

        verify(service, never()).probeCurrentConnection();
    }
}
