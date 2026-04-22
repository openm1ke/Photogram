package ru.school21.photogram.users.controller;

import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Min;
import java.util.List;
import java.util.UUID;
import lombok.RequiredArgsConstructor;
import org.springframework.validation.annotation.Validated;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;
import ru.school21.photogram.users.dto.ImageMutationRequest;
import ru.school21.photogram.users.dto.UserCollectionResponse;
import ru.school21.photogram.users.dto.UserSummaryResponse;
import ru.school21.photogram.users.error.ForbiddenException;
import ru.school21.photogram.users.error.UnauthorizedException;
import ru.school21.photogram.users.service.AuthService;
import ru.school21.photogram.users.service.UsersService;
import ru.school21.photogram.users.util.TokenResolver;

/** User endpoints. */
@Validated
@RequiredArgsConstructor
@RestController
public class UsersController {
  private final UsersService usersService;
  private final AuthService authService;
  private final TokenResolver tokenResolver;

  /** Adds image to user collection. */
  @PostMapping("/users/{user_id}/collections")
  public UserCollectionResponse addImage(
      @PathVariable("user_id") UUID userId,
      @RequestBody @Valid ImageMutationRequest request,
      HttpServletRequest httpServletRequest) {
    ensureOwnership(userId, httpServletRequest);
    return usersService.addImageToCollection(userId, request.imageId());
  }

  /** Removes image from user collection. */
  @DeleteMapping("/users/{user_id}/collections")
  public UserCollectionResponse removeImage(
      @PathVariable("user_id") UUID userId,
      @RequestBody @Valid ImageMutationRequest request,
      HttpServletRequest httpServletRequest) {
    ensureOwnership(userId, httpServletRequest);
    return usersService.removeImageFromCollection(userId, request.imageId());
  }

  /** Returns user collection. */
  @GetMapping("/users/{user_id}/collections")
  public UserCollectionResponse getCollection(@PathVariable("user_id") UUID userId) {
    return usersService.getUserCollection(userId);
  }

  /** Returns users page with limit and skip(offset). */
  @GetMapping("/users")
  public List<UserSummaryResponse> getUsers(
      @RequestParam(defaultValue = "10") @Min(1) int limit,
      @RequestParam(defaultValue = "0") @Min(0) int skip) {
    return usersService.getUsers(limit, skip);
  }

  private void ensureOwnership(UUID requestedUserId, HttpServletRequest request) {
    String token =
        tokenResolver.resolve(request).orElseThrow(() -> new UnauthorizedException("Unauthorized"));
    UUID authorizedUserId = authService.getAuthorizedUserId(token);
    if (!requestedUserId.equals(authorizedUserId)) {
      throw new ForbiddenException("Cannot modify another user's collection");
    }
  }
}
