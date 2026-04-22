package ru.school21.photogram.frontend.config;

import static org.junit.jupiter.api.Assertions.assertNotNull;

import org.junit.jupiter.api.Test;
import ru.school21.photogram.frontend.gateway.GatewayApi;

class GatewayApiConfigTest {
  @Test
  void gatewayApiShouldCreateTypedClient() {
    GatewayApiConfig config = new GatewayApiConfig();
    GatewayApi gatewayApi = config.gatewayApi("http://localhost:8080");
    assertNotNull(gatewayApi, "GatewayApi proxy must be created");
  }
}
