package ru.school21.photogram.users.dto;

import java.util.List;
import java.util.UUID;

/** User collection body. */
public record UserCollectionResponse(UUID userId, UUID collectionId, List<String> imageIds) {}
