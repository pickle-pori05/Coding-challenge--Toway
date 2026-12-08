package com.twoway.prompts.prompt;

import java.net.URI;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.DeleteMapping;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestHeader;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.RestController;

/**
 * REST API for prompts.
 *
 * <p>TEMPORARY: the user id comes from the "X-User-Id" header. When we add login (next steps),
 * it will come from the logged-in user instead.
 */
@RestController
@RequestMapping("/api")
public class PromptController {

  private final PromptService service;

  public PromptController(PromptService service) {
    this.service = service;
  }

  // ---------- INPUT: what the client sends ----------
  public record PromptRequest(String title, String body, List<String> tags) {}

  // ---------- OUTPUT: what the client receives ----------
  public record PromptResponse(
      UUID id,
      String title,
      String body,
      List<String> tags,
      UUID authorId,
      Instant createdAt,
      Instant updatedAt) {

    static PromptResponse from(Prompt p) {
      return new PromptResponse(
          p.getId(),
          p.getTitle(),
          p.getBody(),
          List.copyOf(p.getTags()),
          p.getAuthorId(),
          p.getCreatedAt(),
          p.getUpdatedAt());
    }
  }

  public record PageResponse<T>(
      List<T> items, int page, int size, long totalItems, int totalPages) {

    static <T> PageResponse<T> from(Page<T> page) {
      return new PageResponse<>(
          page.getContent(),
          page.getNumber(),
          page.getSize(),
          page.getTotalElements(),
          page.getTotalPages());
    }
  }

  // GET /api/prompts?q=email&tag=study&page=0&size=20
  @GetMapping("/prompts")
  public PageResponse<PromptResponse> list(
      @RequestHeader("X-User-Id") UUID userId,
      @RequestParam(required = false) String q,
      @RequestParam(required = false) String tag,
      @RequestParam(defaultValue = "0") int page,
      @RequestParam(defaultValue = "20") int size) {
    Page<PromptResponse> result =
        service.list(userId, q, tag, page, size).map(PromptResponse::from);
    return PageResponse.from(result);
  }

  // GET /api/prompts/{id}
  @GetMapping("/prompts/{id}")
  public PromptResponse get(@RequestHeader("X-User-Id") UUID userId, @PathVariable UUID id) {
    return PromptResponse.from(service.get(userId, id));
  }

  // POST /api/prompts → 201 Created
  @PostMapping("/prompts")
  public ResponseEntity<PromptResponse> create(
      @RequestHeader("X-User-Id") UUID userId, @RequestBody PromptRequest request) {
    Prompt created = service.create(userId, request.title(), request.body(), request.tags());
    return ResponseEntity.created(URI.create("/api/prompts/" + created.getId()))
        .body(PromptResponse.from(created));
  }

  // PUT /api/prompts/{id}
  @PutMapping("/prompts/{id}")
  public PromptResponse update(
      @RequestHeader("X-User-Id") UUID userId,
      @PathVariable UUID id,
      @RequestBody PromptRequest request) {
    return PromptResponse.from(
        service.update(userId, id, request.title(), request.body(), request.tags()));
  }

  // DELETE /api/prompts/{id} → 204 No Content
  @DeleteMapping("/prompts/{id}")
  public ResponseEntity<Void> delete(
      @RequestHeader("X-User-Id") UUID userId, @PathVariable UUID id) {
    service.delete(userId, id);
    return ResponseEntity.noContent().build();
  }

  // GET /api/tags → ["e-mail", "project", "study"]
  @GetMapping("/tags")
  public List<String> tags(@RequestHeader("X-User-Id") UUID userId) {
    return service.listTags(userId);
  }
}