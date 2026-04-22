package ru.school21.photogram.gateway.error;

import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.nio.charset.StandardCharsets;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.http.HttpHeaders;
import org.springframework.http.HttpStatus;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.client.HttpClientErrorException;
import org.springframework.web.client.ResourceAccessException;
import org.springframework.web.server.ResponseStatusException;

@SuppressWarnings("PMD")
class GlobalExceptionHandlerTest {
  private MockMvc mockMvc;

  @BeforeEach
  void setUp() {
    mockMvc =
        MockMvcBuilders.standaloneSetup(new StubController())
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();
  }

  @Test
  void shouldHandleValidationError() throws Exception {
    mockMvc
        .perform(post("/test/validation").contentType(MediaType.APPLICATION_JSON).content("{}"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.message").value("value is required"));
  }

  @Test
  void shouldHandleResponseStatusException() throws Exception {
    mockMvc
        .perform(get("/test/status"))
        .andExpect(status().isForbidden())
        .andExpect(jsonPath("$.message").value("forbidden"));
  }

  @Test
  void shouldHandleRestClientResponseException() throws Exception {
    mockMvc
        .perform(get("/test/downstream-http"))
        .andExpect(status().isBadRequest())
        .andExpect(jsonPath("$.message").value("downstream bad request"));
  }

  @Test
  void shouldHandleResourceAccessException() throws Exception {
    mockMvc
        .perform(get("/test/downstream-connection"))
        .andExpect(status().isServiceUnavailable())
        .andExpect(jsonPath("$.message").value("Downstream service unavailable"));
  }

  @Validated
  @RestController
  static class StubController {
    @PostMapping("/test/validation")
    public void validation(@RequestBody @Valid TestRequest request) {}

    @GetMapping("/test/status")
    public void status() {
      throw new ResponseStatusException(HttpStatus.FORBIDDEN, "forbidden");
    }

    @GetMapping("/test/downstream-http")
    public void downstreamHttpError() {
      throw HttpClientErrorException.create(
          HttpStatus.BAD_REQUEST,
          "Bad Request",
          HttpHeaders.EMPTY,
          "downstream bad request".getBytes(StandardCharsets.UTF_8),
          StandardCharsets.UTF_8);
    }

    @GetMapping("/test/downstream-connection")
    public void downstreamConnectionError() {
      throw new ResourceAccessException("connection refused");
    }
  }

  record TestRequest(@NotBlank(message = "value is required") String value) {}
}
