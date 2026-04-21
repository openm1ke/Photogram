package ru.school21.photogram.frontend.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;
import org.springframework.web.client.support.RestClientAdapter;
import org.springframework.web.service.invoker.HttpServiceProxyFactory;
import ru.school21.photogram.frontend.gateway.GatewayApi;

/** Creates typed HTTP client for gateway integration in frontend. */
@Configuration
public class GatewayApiConfig {
  /** Object mapper bean for frontend error decoding. */
  @Bean
  public ObjectMapper objectMapper() {
    return new ObjectMapper();
  }

  /** Builds proxy client bound to configured gateway base URL. */
  @Bean
  public GatewayApi gatewayApi(
      @Value("${frontend.gateway.base-url:http://localhost:8080}") String gatewayBaseUrl) {
    RestClient restClient = RestClient.builder().baseUrl(gatewayBaseUrl).build();
    HttpServiceProxyFactory factory =
        HttpServiceProxyFactory.builderFor(RestClientAdapter.create(restClient)).build();
    return factory.createClient(GatewayApi.class);
  }
}
