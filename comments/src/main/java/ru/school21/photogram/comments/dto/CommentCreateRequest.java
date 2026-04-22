package ru.school21.photogram.comments.dto;

import com.fasterxml.jackson.annotation.JsonProperty;
import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.NotNull;
import java.util.UUID;

/** Request for adding comment to image. */
public record CommentCreateRequest(
    @JsonProperty(COMMENT_TEXT_JSON) @NotBlank(message = COMMENT_TEXT_REQUIRED) String commentText,
    @JsonProperty(USER_ID_JSON) @NotNull(message = USER_ID_REQUIRED) UUID userId) {
  private static final String COMMENT_TEXT_JSON = "comment_text";
  private static final String USER_ID_JSON = "user_id";
  private static final String COMMENT_TEXT_REQUIRED = "comment_text is required";
  private static final String USER_ID_REQUIRED = "user_id is required";
}
