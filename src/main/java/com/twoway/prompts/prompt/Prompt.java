package com.twoway.prompts.prompt;

import jakarta.persistence.CollectionTable;
import jakarta.persistence.Column;
import jakarta.persistence.ElementCollection;
import jakarta.persistence.Entity;
import jakarta.persistence.FetchType;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.JoinColumn;
import jakarta.persistence.Table;
import java.time.Instant;
import java.util.LinkedHashSet;
import java.util.Set;
import java.util.UUID;
import org.hibernate.annotations.BatchSize;
import org.hibernate.annotations.CreationTimestamp;
import org.hibernate.annotations.UpdateTimestamp;

/** One saved AI prompt. Each prompt belongs to one user (authorId). */
@Entity
@Table(name = "prompts")
public class Prompt {

  @Id
  @GeneratedValue(strategy = GenerationType.UUID)
  private UUID id;

  @Column(nullable = false, length = 200)
  private String title;

  @Column(nullable = false, columnDefinition = "text")
  private String body;

  /** Stored in a separate table "prompt_tags" (prompt_id, tag). A Set means no duplicate tags. */
  @ElementCollection(fetch = FetchType.EAGER)
  @CollectionTable(name = "prompt_tags", joinColumns = @JoinColumn(name = "prompt_id"))
  @Column(name = "tag", nullable = false, length = 30)
  @BatchSize(size = 50)
  private Set<String> tags = new LinkedHashSet<>();

  @Column(name = "author_id", nullable = false, updatable = false)
  private UUID authorId;

  @CreationTimestamp
  @Column(name = "created_at", nullable = false, updatable = false)
  private Instant createdAt;

  @UpdateTimestamp
  @Column(name = "updated_at", nullable = false)
  private Instant updatedAt;

  /** Required by JPA. Do not use in your own code. */
  protected Prompt() {}

  public Prompt(String title, String body, Set<String> tags, UUID authorId) {
    this.title = title;
    this.body = body;
    this.tags = new LinkedHashSet<>(tags);
    this.authorId = authorId;
  }

  // ---------- Getters ----------

  public UUID getId() {
    return id;
  }

  public String getTitle() {
    return title;
  }

  public String getBody() {
    return body;
  }

  public Set<String> getTags() {
    return tags;
  }

  public UUID getAuthorId() {
    return authorId;
  }

  public Instant getCreatedAt() {
    return createdAt;
  }

  public Instant getUpdatedAt() {
    return updatedAt;
  }

  // ---------- Update (only the fields a user is allowed to change) ----------

  public void update(String title, String body, Set<String> tags) {
    this.title = title;
    this.body = body;
    this.tags.clear();
    this.tags.addAll(tags);
  }
}