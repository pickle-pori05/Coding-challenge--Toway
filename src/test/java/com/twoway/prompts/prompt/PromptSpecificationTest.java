package com.twoway.prompts.prompt;

import static org.hamcrest.Matchers.containsString;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.put;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.jsonPath;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.status;

import com.jayway.jsonpath.JsonPath;
import java.time.Instant;
import java.util.List;
import java.util.UUID;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.ResultActions;
import org.springframework.test.web.servlet.setup.MockMvcBuilders;
import org.springframework.web.context.WebApplicationContext;

/** Runs every row of the test specification (T01–T15) against the real API. */
@SpringBootTest
class PromptSpecificationTest {

  @Autowired private WebApplicationContext context;

  private MockMvc mvc;

  /** A new user for every test, so tests never see each other's prompts. */
  private String userId;

  @BeforeEach
  void setUp() {
    mvc = MockMvcBuilders.webAppContextSetup(context).build();
    userId = UUID.randomUUID().toString();
  }

  // =====================================================================
  // NORMAL + VARIATIONS
  // =====================================================================

  @Test
  @DisplayName("T01 Normal: valid prompt is created")
  void t01_normal() throws Exception {
    create("Follow-up email", "Write a polite follow-up email", List.of("e-mail"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.id").exists())
        .andExpect(jsonPath("$.title").value("Follow-up email"))
        .andExpect(jsonPath("$.body").value("Write a polite follow-up email"))
        .andExpect(jsonPath("$.tags[0]").value("e-mail"))
        .andExpect(jsonPath("$.authorId").value(userId));
  }

  @Test
  @DisplayName("T02 Variation: a different prompt is created")
  void t02_differentPrompt() throws Exception {
    create("Summarize article", "Summarize this text in 3 bullet points", List.of("study"))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.title").value("Summarize article"));
  }

  @ParameterizedTest(name = "T03-T05 Variation: tag \"{0}\" is saved and can be filtered")
  @ValueSource(strings = {"e-mail", "study", "project"})
  void t03_t05_eachTag(String tag) throws Exception {
    create("Prompt with " + tag, "Some prompt text", List.of(tag))
        .andExpect(status().isCreated())
        .andExpect(jsonPath("$.tags[0]").value(tag));

    mvc.perform(get("/api/prompts").param("tag", tag).header("X-User-Id", userId))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.totalItems").value(1));
  }

  @Test
  @DisplayName("T06 Variation SAVE: saved prompt can be read back")
  void t06_save() throws Exception {
    String id = createAndGetId("Saved prompt", "Remember this prompt", List.of("project"));

    mvc.perform(get("/api/prompts/" + id).header("X-User-Id", userId))
        .andExpect(status().isOk())
        .andExpect(jsonPath("$.title").value("Saved prompt"))
        .andExpect(jsonPath("$.body").value("Remember this prompt"))
        .andExpect(jsonPath("$.tags[0]").value("project"));
  }

  @Test
  @DisplayName("T07 Variation UPDATE: title, body and tags are changed")
  void t07_update() throws Exception {
    String id = createAndGetId("Old title", "Old body", List.of("study"));

    String response =
        mvc.perform(
                put("/api/prompts/" + id)
                    .header("X-User-Id", userId)
                    .contentType(MediaType.APPLICATION_JSON)
                    .content(json("New title", "New body", List.of("e-mail", "project"))))
            .andExpect(status().isOk())
            .andExpect(jsonPath("$.title").value("New title"))
            .andExpect(jsonPath("$.body").value("New body"))
            .andExpect(jsonPath("$.tags.length()").value(2))
            .andReturn()
            .getResponse()
            .getContentAsString();

    Instant createdAt = Instant.parse(JsonPath.read(response, "$.createdAt"));
    Instant updatedAt = Instant.parse(JsonPath.read(response, "$.updatedAt"));
    org.assertj.core.api.Assertions.assertThat(updatedAt).isAfterOrEqualTo(createdAt);
  }

  // =====================================================================
  // ERRORS
  // =====================================================================

  @Test
  @DisplayName("T08 Error: missing user ID header → 400")
  void t08_missingId() throws Exception {
    mvc.perform(
            post("/api/prompts") // no X-User-Id header
                .contentType(MediaType.APPLICATION_JSON)
                .content(json("Title", "Body", List.of("study"))))
        .andExpect(status().isBadRequest());
  }

  @Test
  @DisplayName("T09 Error: missing tag → 400")
  void t09_missingTag() throws Exception {
    create("Title", "Body", List.of())
        .andExpect(status().isBadRequest())
        .andExpect(status().reason(containsString("At least one tag is required")));
  }

  @Test
  @DisplayName("T10 Error: missing prompt body → 400")
  void t10_missingPrompt() throws Exception {
    create("Title", "", List.of("study"))
        .andExpect(status().isBadRequest())
        .andExpect(status().reason(containsString("Prompt body is required")));
  }

  @Test
  @DisplayName("T11 Error: missing everything → 400")
  void t11_missingEverything() throws Exception {
    mvc.perform(
            post("/api/prompts")
                .header("X-User-Id", userId)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{}"))
        .andExpect(status().isBadRequest())
        .andExpect(status().reason(containsString("Title is required")));
  }

  // =====================================================================
  // BOUNDARIES (test just inside and just outside each limit)
  // =====================================================================

  @ParameterizedTest(name = "T12 Boundary: body length {0} → HTTP {1}")
  @CsvSource({"0, 400", "1, 201", "20000, 201", "20001, 400"})
  void t12_bodyLength(int length, int expectedStatus) throws Exception {
    create("Title", "a".repeat(length), List.of("study"))
        .andExpect(status().is(expectedStatus));
  }

  @ParameterizedTest(name = "T13 Boundary: title length {0} → HTTP {1}")
  @CsvSource({"0, 400", "1, 201", "200, 201", "201, 400"})
  void t13_titleLength(int length, int expectedStatus) throws Exception {
    create("t".repeat(length), "Some prompt text", List.of("study"))
        .andExpect(status().is(expectedStatus));
  }

  @ParameterizedTest(name = "T14 Boundary: {0} tags → HTTP {1}")
  @CsvSource({"0, 400", "1, 201", "10, 201", "11, 400"})
  void t14_numberOfTags(int count, int expectedStatus) throws Exception {
    List<String> tags = IntStream.rangeClosed(1, count).mapToObj(i -> "tag" + i).toList();

    create("Title", "Some prompt text", tags).andExpect(status().is(expectedStatus));
  }

  @ParameterizedTest(name = "T15 Boundary: tag with {0} characters → HTTP {1}")
  @CsvSource({"0, 400", "1, 201", "30, 201", "31, 400"})
  void t15_tagLength(int length, int expectedStatus) throws Exception {
    create("Title", "Some prompt text", List.of("x".repeat(length)))
        .andExpect(status().is(expectedStatus));
  }

  // =====================================================================
  // HELPERS
  // =====================================================================

  /** Sends POST /api/prompts as the current test user. */
  private ResultActions create(String title, String body, List<String> tags) throws Exception {
    return mvc.perform(
        post("/api/prompts")
            .header("X-User-Id", userId)
            .contentType(MediaType.APPLICATION_JSON)
            .content(json(title, body, tags)));
  }

  /** Creates a prompt and returns its id. */
  private String createAndGetId(String title, String body, List<String> tags) throws Exception {
    String response =
        create(title, body, tags)
            .andExpect(status().isCreated())
            .andReturn()
            .getResponse()
            .getContentAsString();
    return JsonPath.read(response, "$.id");
  }

  /** Builds the JSON request body. (Test values are simple text, so no escaping is needed.) */
  private static String json(String title, String body, List<String> tags) {
    String tagArray =
        tags.stream().map(t -> "\"" + t + "\"").collect(Collectors.joining(", ", "[", "]"));
    return """
        {"title": "%s", "body": "%s", "tags": %s}
        """
        .formatted(title, body, tagArray);
  }
}