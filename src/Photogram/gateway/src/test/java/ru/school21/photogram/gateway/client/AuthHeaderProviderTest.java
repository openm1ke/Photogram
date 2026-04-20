package ru.school21.photogram.gateway.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.when;

import jakarta.servlet.http.HttpServletRequest;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.Mockito;
import org.springframework.http.HttpHeaders;

@SuppressWarnings("PMD")
class AuthHeaderProviderTest {
  private AuthHeaderProvider authHeaderProvider;
  private HttpServletRequest request;

  @BeforeEach
  void setUp() {
    authHeaderProvider = new AuthHeaderProvider();
    request = Mockito.mock(HttpServletRequest.class);
  }

  @Test
  void shouldCopyAuthHeaders() {
    when(request.getHeader("Authorization")).thenReturn("Bearer token");
    when(request.getHeader("Cookie")).thenReturn("auth-token=token");

    HttpHeaders headers = authHeaderProvider.fromRequest(request);

    assertEquals("Bearer token", headers.getFirst("Authorization"));
    assertEquals("auth-token=token", headers.getFirst("Cookie"));
  }

  @Test
  void shouldSkipBlankHeaders() {
    when(request.getHeader("Authorization")).thenReturn(" ");
    when(request.getHeader("Cookie")).thenReturn(null);

    HttpHeaders headers = authHeaderProvider.fromRequest(request);

    assertNull(headers.getFirst("Authorization"));
    assertNull(headers.getFirst("Cookie"));
  }
}
