package dev.nexora.accounts.infrastructure.config;

import io.swagger.v3.oas.models.OpenAPI;
import io.swagger.v3.oas.models.info.Info;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

@Configuration(proxyBeanMethods = false)
public class OpenApiConfiguration {

    private static final String TITLE = "NexoraBanking Accounts API";
    private static final String CONTRACT_VERSION = "v1";
    private static final String DESCRIPTION =
            "Contas do NexoraBanking: abertura de conta, ledger em partida dobrada e saldo.";

    @Bean
    OpenAPI accountsOpenApi() {
        return new OpenAPI()
                .info(new Info().title(TITLE).version(CONTRACT_VERSION).description(DESCRIPTION));
    }
}
