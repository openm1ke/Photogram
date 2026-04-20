package ru.school21.photogram.comments.error;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;

import jakarta.validation.ConstraintViolationException;
import jakarta.validation.Valid;
import jakarta.validation.constraints.NotBlank;
import java.util.Set;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.springframework.core.MethodParameter;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.MvcResult;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.validation.BeanPropertyBindingResult;
import org.springframework.validation.ObjectError;
import org.springframework.web.bind.MethodArgumentNotValidException;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RestController;

class GlobalExceptionHandlerTest {
  private MockMvc mockMvc;

  @BeforeEach
  void setUp() {
    mockMvc =
        MockMvcBuilders.standaloneSetup(new ExceptionThrowingController())
            .setControllerAdvice(new GlobalExceptionHandler())
            .build();
  }

  @Test
  void shouldHandleValidationError() throws Exception {
    MvcResult result =
        mockMvc
            .perform(
                post("/validation")
                    .contentType(MediaType.APPLICATION_JSON)
                    .content("{\"name\":\"\"}"))
            .andReturn();
    assertEquals(400, result.getResponse().getStatus(), "Validation should map to 400");
  }

  @Test
  void shouldHandleValidationErrorWithoutFieldErrors() throws Exception {
    BeanPropertyBindingResult bindingResult =
        new BeanPropertyBindingResult(new Object(), "testObject");
    bindingResult.addError(new ObjectError("testObject", "global invalid"));
    MethodArgumentNotValidException exception =
        new MethodArgumentNotValidException((MethodParameter) null, bindingResult);

    ResponseEntity<ApiErrorResponse> response =
        new GlobalExceptionHandler().handleValidation(exception);

    assertEquals(
        "Validation failed",
        response.getBody().message(),
        "Validation without field errors should use fallback message");
  }

  @Test
  void shouldHandleConstraintViolation() throws Exception {
    MvcResult result = mockMvc.perform(get("/constraint")).andReturn();
    assertEquals(400, result.getResponse().getStatus(), "Constraint violation should map to 400");
  }

  @Test
  void shouldHandleBadRequestException() throws Exception {
    MvcResult result = mockMvc.perform(get("/bad")).andReturn();
    assertEquals(400, result.getResponse().getStatus(), "BadRequestException should map to 400");
  }

  @Test
  void shouldHandleUnauthorizedException() throws Exception {
    MvcResult result = mockMvc.perform(get("/unauthorized")).andReturn();
    assertEquals(401, result.getResponse().getStatus(), "UnauthorizedException should map to 401");
  }

  @Test
  void shouldHandleForbiddenException() throws Exception {
    MvcResult result = mockMvc.perform(get("/forbidden")).andReturn();
    assertEquals(403, result.getResponse().getStatus(), "ForbiddenException should map to 403");
  }

  @Test
  void shouldHandleNotFoundException() throws Exception {
    MvcResult result = mockMvc.perform(get("/not-found")).andReturn();
    assertEquals(404, result.getResponse().getStatus(), "NotFoundException should map to 404");
  }

  @Test
  void shouldHandleConflictException() throws Exception {
    MvcResult result = mockMvc.perform(get("/conflict")).andReturn();
    assertEquals(409, result.getResponse().getStatus(), "ConflictException should map to 409");
  }

  @Test
  void shouldHandleGenericException() throws Exception {
    MvcResult result = mockMvc.perform(get("/generic")).andReturn();
    assertEquals(500, result.getResponse().getStatus(), "Unhandled exception should map to 500");
  }

  @RestController
  static class ExceptionThrowingController {
    @PostMapping("/validation")
    public void validation(@RequestBody @Valid ValidationBody body) {}

    @GetMapping("/constraint")
    public void constraint() {
      throw new ConstraintViolationException("constraint", Set.of());
    }

    @GetMapping("/bad")
    public void bad() {
      throw new BadRequestException("bad");
    }

    @GetMapping("/unauthorized")
    public void unauthorized() {
      throw new UnauthorizedException("unauthorized");
    }

    @GetMapping("/forbidden")
    public void forbidden() {
      throw new ForbiddenException("forbidden");
    }

    @GetMapping("/not-found")
    public void notFound() {
      throw new NotFoundException("not found");
    }

    @GetMapping("/conflict")
    public void conflict() {
      throw new ConflictException("conflict");
    }

    @GetMapping("/generic")
    public void generic() {
      throw new RuntimeException("unexpected");
    }
  }

  record ValidationBody(@NotBlank String name) {}
}
