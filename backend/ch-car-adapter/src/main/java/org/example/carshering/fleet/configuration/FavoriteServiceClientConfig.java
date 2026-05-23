package org.example.carshering.fleet.configuration;

import org.example.carshering.fleet.integration.FavoriteServiceClient;
import org.example.carshering.fleet.integration.FavoriteServiceProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

@Configuration
@EnableConfigurationProperties(FavoriteServiceProperties.class)
public class FavoriteServiceClientConfig {

    @Bean
    public FavoriteServiceClient favoriteServiceClient(FavoriteServiceProperties props) {
        RestClient restClient = RestClient.builder()
                .baseUrl(props.baseUrl())
                .build();
        HttpServiceProxyFactory factory = HttpServiceProxyFactory
                .builderFor(RestClientAdapter.create(restClient))
                .build();
        return factory.createClient(FavoriteServiceClient.class);
    }
}
