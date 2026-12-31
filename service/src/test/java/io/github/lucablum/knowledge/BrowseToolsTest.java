package io.github.lucablum.knowledge;

import static org.assertj.core.api.Assertions.assertThat;

import io.github.lucablum.knowledge.application.indexing.IndexVault;
import io.quarkiverse.mcp.server.TextContent;
import io.quarkiverse.mcp.server.ToolResponse;
import io.quarkiverse.mcp.server.test.McpAssured;
import io.quarkiverse.mcp.server.test.McpAssured.McpStreamableTestClient;
import io.quarkus.test.junit.QuarkusTest;
import io.vertx.core.json.JsonArray;
import io.vertx.core.json.JsonObject;
import jakarta.inject.Inject;
import java.util.List;
import java.util.Map;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@QuarkusTest
class BrowseToolsTest {

    @Inject
    TestVault vault;

    @Inject
    IndexVault indexVault;

    McpStreamableTestClient client;

    @BeforeEach
    void connect() {
        vault.clear();
        client = TestClients.connect();
    }

    @Test
    void whenCallListTopicsTool_givenNotesInTopics_thenReturnTopicsWithNoteCounts() {
        vault.write("Running/Intervals.md", "Interval training");
        vault.write("Running/Plans/Marathon.md", "Marathon plan");
        indexVault.run();

        client.when()
                .toolsCall("list_topics", Map.of(), response -> {
                    assertThat(response.isError()).isFalse();
                    JsonArray topics = json(response.firstContent()).getJsonArray("topics");
                    assertThat(topics).containsExactly(new JsonObject().put("topic", "Running").put("notes", 2));
                })
                .thenAssertResults();
    }

    @Test
    void whenCallListNotesTool_givenNotesOfBothKinds_thenReturnKindOfEachAndDateAndAuthorOnlyWhenKnown() {
        vault.write("Running/Source-Notes/Daniels.md", """
                ---
                type: source
                title: Daniels' Running Formula
                author: Jack Daniels
                imported: 2026-01-05
                published: 2021
                ---
                text""");
        vault.write("Running/Own.md", "Own thoughts on intervals");
        vault.write("Running/Source-Notes/Seiler.md", "---\ntype: source\n---\ntext");
        indexVault.run();

        client.when()
                .toolsCall("list_notes", Map.of("topic", "Running"), response -> {
                    assertThat(response.isError()).isFalse();
                    assertThat(json(response.firstContent()).getJsonArray("notes")).containsExactly(
                            new JsonObject()
                                    .put("notePath", "Running/Source-Notes/Daniels.md")
                                    .put("title", "Daniels' Running Formula")
                                    .put("noteKind", "source")
                                    .put("date", "2021")
                                    .put("author", "Jack Daniels"),
                            new JsonObject()
                                    .put("notePath", "Running/Own.md")
                                    .put("title", "Own")
                                    .put("noteKind", "own"),
                            new JsonObject()
                                    .put("notePath", "Running/Source-Notes/Seiler.md")
                                    .put("title", "Seiler")
                                    .put("noteKind", "source"));
                })
                .thenAssertResults();
    }

    @ParameterizedTest
    @CsvSource({
            "source, Running/Daniels.md",
            "Source, Running/Daniels.md",
            "own, Running/Own.md",
            "OWN, Running/Own.md"})
    void whenCallListNotesTool_givenKindInAnyCase_thenReturnOnlyNotesOfThatKind(String kind, String expectedPath) {
        writeOneNoteOfEachKind();

        client.when()
                .toolsCall("list_notes", Map.of("topic", "Running", "kind", kind),
                        response -> assertThat(notePaths(response)).containsExactly(expectedPath))
                .thenAssertResults();
    }

    @Test
    void whenCallListNotesTool_givenBlankKind_thenReturnNotesOfBothKinds() {
        writeOneNoteOfEachKind();

        client.when()
                .toolsCall("list_notes", Map.of("topic", "Running", "kind", " "),
                        response -> assertThat(notePaths(response))
                                .containsExactly("Running/Daniels.md", "Running/Own.md"))
                .thenAssertResults();
    }

    @Test
    void whenCallListNotesTool_givenTopicWithoutNotes_thenReturnEmptyList() {
        client.when()
                .toolsCall("list_notes", Map.of("topic", "Swimming"),
                        response -> assertThat(notePaths(response)).isEmpty())
                .thenAssertResults();
    }

    @Test
    void whenCallListNotesTool_givenBlankTopic_thenReturnErrorNamingTheTopic() {
        client.when()
                .toolsCall("list_notes", Map.of("topic", " "),
                        response -> assertThat(errorText(response)).isEqualTo("topic must not be blank"))
                .thenAssertResults();
    }

    @Test
    void whenCallListNotesTool_givenUnknownKind_thenReturnErrorNamingTheKnownKinds() {
        client.when()
                .toolsCall("list_notes", Map.of("topic", "Running", "kind", "book"),
                        response -> assertThat(errorText(response))
                                .isEqualTo("Unknown Note Kind: book (expected source or own)"))
                .thenAssertResults();
    }

    private void writeOneNoteOfEachKind() {
        vault.write("Running/Daniels.md", "---\ntype: source\n---\ntext");
        vault.write("Running/Own.md", "Own thoughts on intervals");
        indexVault.run();
    }

    private static List<String> notePaths(ToolResponse response) {
        assertThat(response.isError()).isFalse();
        return json(response.firstContent()).getJsonArray("notes").stream()
                .map(note -> ((JsonObject) note).getString("notePath"))
                .toList();
    }

    private static String errorText(ToolResponse response) {
        assertThat(response.isError()).isTrue();
        return ((TextContent) response.firstContent()).text();
    }

    private static JsonObject json(Object content) {
        return new JsonObject(((TextContent) content).text());
    }
}
