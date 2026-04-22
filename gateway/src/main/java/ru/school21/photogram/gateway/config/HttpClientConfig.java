package ru.school21.photogram.gateway.config;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.springframework.beans.factory.annotation.Qualifier;
import org.springframework.beans.factory.annotation.Value;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;
import org.springframework.web.client.RestClient;

/** HTTP client configuration for downstream microservices. */
@Configuration
public class HttpClientConfig {
  /** Rest client builder. */
  @Bean
  public RestClient.Builder restClientBuilder() {
    return RestClient.builder();
  }

  /** Object mapper bean for downstream error decoding. */
  @Bean
  public ObjectMapper objectMapper() {
    return new ObjectMapper();
  }

  /** Rest client for users service. */
  @Bean
  @Qualifier("usersRestClient")
  public RestClient usersRestClient(
      RestClient.Builder builder, @Value("${gateway.users.base-url}") String baseUrl) {
    return builder.baseUrl(baseUrl).build();
  }

  /** Rest client for comments service. */
  @Bean
  @Qualifier("commentsRestClient")
  public RestClient commentsRestClient(
      RestClient.Builder builder, @Value("${gateway.comments.base-url}") String baseUrl) {
    return builder.baseUrl(baseUrl).build();
  }

  /** Rest client for images service. */
  @Bean
  @Qualifier("imagesRestClient")
  public RestClient imagesRestClient(
      RestClient.Builder builder, @Value("${gateway.images.base-url}") String baseUrl) {
    return builder.baseUrl(baseUrl).build();
  }
}
