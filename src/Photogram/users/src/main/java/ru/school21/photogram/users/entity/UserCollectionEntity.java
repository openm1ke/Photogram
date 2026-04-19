package ru.school21.photogram.users.entity;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import lombok.Getter;
import lombok.NoArgsConstructor;
import lombok.Setter;

/** User collection model. */
@Entity
@Getter
@Setter
@NoArgsConstructor
@Table(name = "user_collections")
public class UserCollectionEntity {
  @Id private UUID id;

  @ElementCollection(fetch = FetchType.EAGER)
  @CollectionTable(
      name = "user_collection_images",
      joinColumns = @JoinColumn(name = "collection_id", nullable = false))
  @Column(name = "image_id", nullable = false)
  private Set<String> imageIds = new LinkedHashSet<>();
}
