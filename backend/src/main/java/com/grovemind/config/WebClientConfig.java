package com.grovemind.config;

import com.grovemind.integration.wcl.WclAuthService;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.http.HttpHeaders;
import org.springframework.web.reactive.function.client.ClientRequest;
import org.springframework.web.reactive.function.client.WebClient;

/**
 * Configures a WebClient bean for the WCL GraphQL API with
 * automatic Bearer token injection via WclAuthService.
 */
@Configuration
public class WebClientConfig {

    @Bean
    public WebClient wclWebClient(
            WclAuthService wclAuthService,
            @Value("${wcl.api-url:https://www.warcraftlogs.com/api/v2/client}") String apiUrl,
            WebClient.Builder builder) {
        return builder
                .baseUrl(apiUrl)
                .filter((request, next) -> {
                    String token = wclAuthService.getAccessToken();
                    ClientRequest newRequest = ClientRequest.from(request)
                            .header(HttpHeaders.AUTHORIZATION, "Bearer " + token)
                            .build();
                    return next.exchange(newRequest);
                })
                .build();
    }
}
