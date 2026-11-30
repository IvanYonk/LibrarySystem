package bg.tuvarna.library.api;

import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import org.junit.jupiter.api.Test;
import org.springframework.http.MediaType;

/** Интеграционни тестове: вход, роли и CSRF защита. */
class SecurityIntegrationTest extends IntegrationTestBase {

    @Test
    void anonymousUserGets401ButPublicPagesAreOpen() throws Exception {
        mvc.perform(get("/api/books")).andExpect(status().isUnauthorized());
        mvc.perform(get("/index.html")).andExpect(status().isOk());
        mvc.perform(get("/v3/api-docs")).andExpect(status().isOk());
    }

    @Test
    void formLoginWithBcryptPassword() throws Exception {
        mvc.perform(post("/api/auth/login").with(csrf())
                .param("email", "op@library.bg").param("password", "Operator123!"))
            .andExpect(status().isNoContent());
        mvc.perform(post("/api/auth/login").with(csrf())
                .param("email", "op@library.bg").param("password", "wrong-password1"))
            .andExpect(status().isUnauthorized())
            .andExpect(jsonPath("$.detail").value("Невалиден имейл или парола."));
    }

    @Test
    void readerCannotUseStaffOperations() throws Exception {
        mvc.perform(get("/api/reports/inventory").with(as(reader))).andExpect(status().isForbidden());
        mvc.perform(post("/api/loans").with(as(reader)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"inventoryNumber\":\"INV-1\",\"readerId\":1,\"mode\":\"HOME\"}"))
            .andExpect(status().isForbidden());
    }

    @Test
    void onlyAdminCreatesOperators() throws Exception {
        String body = "{\"fullName\":\"Нов Оператор\",\"email\":\"new.op@library.bg\",\"password\":\"Operator123!\"}";

        mvc.perform(post("/api/accounts/operators").with(as(operator)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isForbidden());
        mvc.perform(post("/api/accounts/operators").with(as(admin)).with(csrf())
                .contentType(MediaType.APPLICATION_JSON).content(body))
            .andExpect(status().isCreated())
            .andExpect(jsonPath("$.role").value("OPERATOR"))
            .andExpect(jsonPath("$.passwordHash").doesNotExist());
    }

    @Test
    void changesWithoutCsrfTokenAreRejected() throws Exception {
        mvc.perform(post("/api/accounts/readers").with(as(operator))
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"fullName\":\"X\",\"email\":\"x@library.bg\",\"password\":\"Reader12345!\"}"))
            .andExpect(status().isForbidden());
    }

    @Test
    void deactivatedReaderLosesAccessImmediately() throws Exception {
        mvc.perform(get("/api/auth/me").with(as(reader))).andExpect(status().isOk());
        accountService.deactivateReader(actor(operator), reader.getId());

        mvc.perform(get("/api/auth/me").with(as(reader))).andExpect(status().isForbidden());
    }
}
