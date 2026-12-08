package com.twoway.prompts.prompt;

import java.util.List;
import java.util.Optional;
import java.util.UUID;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.data.jpa.repository.Query;
import org.springframework.data.repository.query.Param;

/** Database queries for prompts. Spring writes the code for us. */
public interface PromptRepository extends JpaRepository<Prompt, UUID> {

  /** One prompt, only if it belongs to this user. */
  Optional<Prompt> findByIdAndAuthorId(UUID id, UUID authorId);

  /**
   * Case-insensitive search in title and body + optional tag filter.
   * q and tag are "" (empty) when not used. q must already be lowercase.
   */
  @Query(
      """
      select p from Prompt p
      where p.authorId = :authorId
        and (lower(p.title) like concat('%', :q, '%')
             or lower(p.body) like concat('%', :q, '%'))
        and (:tag = '' or :tag member of p.tags)
      """)
  Page<Prompt> search(
      @Param("authorId") UUID authorId,
      @Param("q") String q,
      @Param("tag") String tag,
      Pageable pageable);

  /** All tags this user has used, A → Z. */
  @Query("select distinct t from Prompt p join p.tags t where p.authorId = :authorId order by t")
  List<String> findDistinctTagsByAuthorId(@Param("authorId") UUID authorId);
}