package ru.school21.photogram.gateway.controller;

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
import ru.school21.photogram.gateway.dto.ImageBase64Request;
import ru.school21.photogram.gateway.dto.ImageMutationRequest;
import ru.school21.photogram.gateway.dto.UserCollectionResponse;
import ru.school21.photogram.gateway.dto.UserSummaryResponse;
import ru.school21.photogram.gateway.service.GatewayService;

/** Gateway endpoints for user collections and users list. */
@Validated
@RequiredArgsConstructor
@RestController
public class UsersGatewayController {
  private final GatewayService gatewayService;

  /**
   * Adds uploaded image to collection of currently authorized user (id from cookie/token context).
   */
  @PostMapping("/users/me/collections")
  public UserCollectionResponse addToOwnCollection(
      @RequestBody @Valid ImageBase64Request request, HttpServletRequest httpServletRequest) {
    return gatewayService.addImageToMyCollection(request.imageBase64(), httpServletRequest);
  }

  /** Removes image from collection of currently authorized user (id from cookie/token context). */
  @DeleteMapping("/users/me/collections")
  public UserCollectionResponse removeFromOwnCollection(
      @RequestBody @Valid ImageMutationRequest request, HttpServletRequest httpServletRequest) {
    return gatewayService.removeImageFromMyCollection(request.imageId(), httpServletRequest);
  }

  /** Returns user collection by user id. */
  @GetMapping("/users/{user_id}/collections")
  public UserCollectionResponse getUserCollection(@PathVariable("user_id") UUID userId) {
    return gatewayService.getUserCollection(userId);
  }

  /** Returns users page with limit and skip(offset). */
  @GetMapping("/users")
  public List<UserSummaryResponse> getUsers(
      @RequestParam(defaultValue = "10") @Min(1) int limit,
      @RequestParam(defaultValue = "0") @Min(0) int skip) {
    return gatewayService.getUsers(limit, skip);
  }
}
