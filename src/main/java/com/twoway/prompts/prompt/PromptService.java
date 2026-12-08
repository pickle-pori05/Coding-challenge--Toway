package com.twoway.prompts.prompt;

import java.util.LinkedHashSet;
import java.util.List;
import java.util.Set;
import java.util.UUID;
import java.util.regex.Pattern;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.HttpStatus;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.web.server.ResponseStatusException;

/** Main logic: validation, create, read, update, delete, search, tags. */
@Service
@Transactional
public class PromptService {

  static final int MAX_TITLE_LENGTH = 200;
  static final int MAX_BODY_LENGTH = 20_000;
  static final int MAX_TAGS = 10;
  static final int MAX_PAGE_SIZE = 50;

  /** Allowed tag format: lowercase letters, numbers and "-". Example: "e-mail", "study". */
  private static final Pattern TAG_PATTERN = Pattern.compile("[a-z0-9-]{1,30}");

  private final PromptRepository repository;

  public PromptService(PromptRepository repository) {
    this.repository = repository;
  }

  // ---------- CREATE ----------

  public Prompt create(UUID authorId, String title, String body, List<String> tags) {
    Set<String> cleanTags = validate(title, body, tags);
    Prompt prompt = new Prompt(title.trim(), body.strip(), cleanTags, authorId);
    return repository.save(prompt);
  }

  // ---------- READ ONE ----------

  @Transactional(readOnly = true)
  public Prompt get(UUID authorId, UUID promptId) {
    // We search by id AND author, so a user can never see another user's prompt.
    return repository
        .findByIdAndAuthorId(promptId, authorId)
        .orElseThrow(() -> new ResponseStatusException(HttpStatus.NOT_FOUND, "Prompt not found"));
  }

  // ---------- READ LIST (search + tag filter + pages) ----------

  @Transactional(readOnly = true)
  public Page<Prompt> list(UUID authorId, String query, String tag, int page, int size) {
    int safePage = Math.max(page, 0);
    int safeSize = Math.min(Math.max(size, 1), MAX_PAGE_SIZE);
    Pageable pageable =
        PageRequest.of(safePage, safeSize, Sort.by(Sort.Direction.DESC, "updatedAt"));

    // Lowercase the search text here, so the search is case-insensitive.
    String cleanQuery = isBlank(query) ? null : query.trim().toLowerCase();
    String cleanTag = isBlank(tag) ? null : normalizeTag(tag);

    return repository.search(authorId, cleanQuery, cleanTag, pageable);
  }

  // ---------- UPDATE ----------

  public Prompt update(UUID authorId, UUID promptId, String title, String body, List<String> tags) {
    Set<String> cleanTags = validate(title, body, tags);
    Prompt prompt = get(authorId, promptId); // 404 if not found or not yours
    prompt.update(title.trim(), body.strip(), cleanTags);
    return repository.saveAndFlush(prompt); // flush so updatedAt is set now
  }

  // ---------- DELETE ----------

  public void delete(UUID authorId, UUID promptId) {
    Prompt prompt = get(authorId, promptId); // 404 if not found or not yours
    repository.delete(prompt);
  }

  // ---------- TAG LIST (for the filter on the list page) ----------

  @Transactional(readOnly = true)
  public List<String> listTags(UUID authorId) {
    return repository.findDistinctTagsByAuthorId(authorId);
  }

  // ---------- Validation (your rule: "if one is missing → invalid") ----------

  private Set<String> validate(String title, String body, List<String> tags) {
    if (isBlank(title)) {
      throw badRequest("Title is required");
    }
    if (title.trim().length() > MAX_TITLE_LENGTH) {
      throw badRequest("Title must be at most " + MAX_TITLE_LENGTH + " characters");
    }
    if (isBlank(body)) {
      throw badRequest("Prompt body is required");
    }
    if (body.length() > MAX_BODY_LENGTH) {
      throw badRequest("Prompt body must be at most " + MAX_BODY_LENGTH + " characters");
    }
    if (tags == null || tags.isEmpty()) {
      throw badRequest("At least one tag is required");
    }

    Set<String> cleanTags = new LinkedHashSet<>();
    for (String tag : tags) {
      if (!isBlank(tag)) {
        cleanTags.add(normalizeTag(tag));
      }
    }
    if (cleanTags.isEmpty()) {
      throw badRequest("At least one tag is required");
    }
    if (cleanTags.size() > MAX_TAGS) {
      throw badRequest("A prompt can have at most " + MAX_TAGS + " tags");
    }
    return cleanTags;
  }

  /** " E Mail " → "e-mail". Same tag always looks the same in the database. */
  static String normalizeTag(String raw) {
    String tag = raw.trim().toLowerCase().replaceAll("\\s+", "-");
    if (!TAG_PATTERN.matcher(tag).matches()) {
      throw badRequest("Invalid tag \"" + raw + "\": use letters, numbers and - (max 30)");
    }
    return tag;
  }

  private static boolean isBlank(String value) {
    return value == null || value.isBlank();
  }

  private static ResponseStatusException badRequest(String message) {
    return new ResponseStatusException(HttpStatus.BAD_REQUEST, message);
  }
}