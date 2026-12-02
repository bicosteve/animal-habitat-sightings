package cz.fit.mit.Animal_Habitat_Sightings;

import cz.fit.mit.Animal_Habitat_Sightings.config.DatabaseConfig;
import cz.fit.mit.Animal_Habitat_Sightings.model.forms.DatabaseForm;
import cz.fit.mit.Animal_Habitat_Sightings.service.DatabaseService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.test.context.bean.override.mockito.MockitoBean;
import org.springframework.test.web.servlet.MockMvc;

import static org.assertj.core.api.Assertions.assertThat;
import static org.hamcrest.Matchers.containsString;
import static org.hamcrest.Matchers.not;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.content;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.redirectedUrl;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

@SpringBootTest
@AutoConfigureMockMvc
class DatabaseFormControllerTest {

    @MockitoBean
    private DatabaseService databaseService;

    @Autowired
    private MockMvc mockMvc;

    @BeforeEach
    void resetState() {
        DatabaseConfig.initialise(null, null, null);
    }

    @Test
    void blankFieldsAreRejectedWithoutTouchingTheDatabase() throws Exception {
        when(databaseService.testConnection(any(), any(), any())).thenReturn(null);

        mockMvc.perform(post("/database")
                .param("jdbcUrl", "")
                .param("username", "")
                .param("password", ""))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("The database URL is required.")))
        .andExpect(content().string(containsString("The database user is required.")))
        .andExpect(content().string(containsString("The database password is required.")));

        verify(databaseService, never()).testConnection(any(), any(), any());
    }

    @Test
    void aFailedConnectionLeavesTheStoredCredentialsAlone() throws Exception {
        when(databaseService.testConnection(any(), any(), any()))
        .thenReturn("ORA-01017: invalid username/password; logon denied");

        DatabaseConfig.initialise("jdbc:oracle:thin:@//old:1521/orclpdb", "olduser", "oldpass");

        mockMvc.perform(post("/database")
                .param("jdbcUrl", "jdbc:oracle:thin:@//new:1521/orclpdb")
                .param("username", "newuser")
                .param("password", "newpass"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("ORA-01017")));

        assertThat(DatabaseConfig.url()).isEqualTo("jdbc:oracle:thin:@//old:1521/orclpdb");
        assertThat(DatabaseConfig.username()).isEqualTo("olduser");
        assertThat(DatabaseConfig.password()).isEqualTo("oldpass");
    }

    @Test
    void aSuccessfulConnectionStoresTheCredentialsAndRedirectsToTheDashboard() throws Exception {
        when(databaseService.testConnection(any(), any(), any())).thenReturn(null);

        mockMvc.perform(post("/database")
                .param("jdbcUrl", "jdbc:oracle:thin:@//gort.fit.vutbr.cz:1521/orclpdb")
                .param("username", "xvychor00")
                .param("password", "secret"))
        .andExpect(status().isFound())
        .andExpect(redirectedUrl("/"));

        assertThat(DatabaseConfig.url()).isEqualTo("jdbc:oracle:thin:@//gort.fit.vutbr.cz:1521/orclpdb");
        assertThat(DatabaseConfig.username()).isEqualTo("xvychor00");
        assertThat(DatabaseConfig.password()).isEqualTo("secret");
    }

    @Test
    void theSubmittedPasswordIsNeverRenderedBack() throws Exception {
        when(databaseService.testConnection(any(), any(), any()))
        .thenReturn("ORA-01017: invalid username/password; logon denied");

        mockMvc.perform(post("/database")
                .param("jdbcUrl", "jdbc:oracle:thin:@//gort.fit.vutbr.cz:1521/orclpdb")
                .param("username", "xvychor00")
                .param("password", "sup3rs3cret"))
        .andExpect(content().string(not(containsString("sup3rs3cret"))));
    }

    @Test
    void theStandalonePageShowsTheCurrentUrlAndUserButNeverThePassword() throws Exception {
        // The form deliberately carries a password here: the page must not
        // render it, whatever the model contains.
        DatabaseForm form = new DatabaseForm();
        form.setJdbcUrl("jdbc:oracle:thin:@//old:1521/orclpdb");
        form.setUsername("olduser");
        form.setPassword("oldpass");
        when(databaseService.currentForm()).thenReturn(form);

        mockMvc.perform(get("/database"))
        .andExpect(status().isOk())
        .andExpect(content().string(containsString("olduser")))
        .andExpect(content().string(not(containsString("oldpass"))));
    }

    @Test
    void theSharedBuilderNeverCarriesThePassword() {
        DatabaseConfig.initialise("jdbc:oracle:thin:@//old:1521/orclpdb", "olduser", "oldpass");

        // A fresh instance, so the real implementation is under test rather
        // than the mocked bean above.
        DatabaseForm form = new DatabaseService().currentForm();

        assertThat(form.getJdbcUrl()).isEqualTo("jdbc:oracle:thin:@//old:1521/orclpdb");
        assertThat(form.getUsername()).isEqualTo("olduser");
        assertThat(form.getPassword()).isNull();
    }
}
