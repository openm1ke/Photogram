package ru.school21.photogram.frontend.gateway.dto;

import java.util.List;
import java.util.UUID;

/** User collection payload. */
public record UserCollectionResponse(UUID userId, UUID collectionId, List<String> imageIds) {}
