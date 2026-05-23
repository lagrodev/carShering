package org.example.carshering.adapter.identity.configuration;

import org.example.carshering.adapter.identity.integration.UserServiceClient;
import org.example.carshering.adapter.identity.integration.UserServiceProperties;
import org.springframework.boot.context.properties.EnableConfigurationProperties;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;

@Configuration
@EnableConfigurationProperties(UserServiceProperties.class)
public class UserServiceClientConfig {

    @Bean
    public UserServiceClient userServiceClient(UserServiceProperties props) {
        RestClient restClient = RestClient.builder()
                .baseUrl(props.baseUrl())
                .build();
        HttpServiceProxyFactory factory = HttpServiceProxyFactory
                .builderFor(RestClientAdapter.create(restClient))
                .build();
        return factory.createClient(UserServiceClient.class);
    }
}
