package dev.nexora.accounts;

import static org.assertj.core.api.Assertions.assertThat;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.context.annotation.Import;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.assertj.MockMvcTester;
import org.springframework.test.web.servlet.assertj.MvcTestResult;

@Import(TestcontainersConfiguration.class)
@SpringBootTest
@AutoConfigureMockMvc
class ApiDocumentationTests {

    @Autowired
    private MockMvcTester mvc;

    @Test
    void servesOpenApiDocumentWithConfiguredTitleVersionAndDescription() {
        MvcTestResult response = mvc.get().uri("/v3/api-docs").exchange();

        assertThat(response).hasStatusOk().hasContentTypeCompatibleWith(MediaType.APPLICATION_JSON);
        assertThat(response).bodyJson().extractingPath("$.info.title").isEqualTo("NexoraBanking Accounts API");
        assertThat(response).bodyJson().extractingPath("$.info.version").isEqualTo("v1");
        assertThat(response).bodyJson().extractingPath("$.info.description")
                .isEqualTo("Contas do NexoraBanking: abertura de conta, ledger em partida dobrada e saldo.");
    }

    @Test
    void swaggerUiShortcutRedirectsToTheInterface() {
        MvcTestResult response = mvc.get().uri("/swagger-ui.html").exchange();

        assertThat(response).hasStatus(HttpStatus.FOUND).hasRedirectedUrl("/swagger-ui/index.html");
    }

    @Test
    void servesSwaggerUiPage() {
        MvcTestResult response = mvc.get().uri("/swagger-ui/index.html").exchange();

        assertThat(response).hasStatusOk().hasContentTypeCompatibleWith(MediaType.TEXT_HTML);
    }
}
