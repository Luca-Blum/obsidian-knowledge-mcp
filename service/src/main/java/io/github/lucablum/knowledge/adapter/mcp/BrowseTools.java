package io.github.lucablum.knowledge.adapter.mcp;

import com.fasterxml.jackson.annotation.JsonInclude;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.github.lucablum.knowledge.application.catalog.BrowseCollection;
import io.github.lucablum.knowledge.domain.catalog.NoteListing;
import io.github.lucablum.knowledge.domain.catalog.OwnNoteListing;
import io.github.lucablum.knowledge.domain.catalog.SourceNoteListing;
import io.github.lucablum.knowledge.domain.catalog.TopicCount;
import io.github.lucablum.knowledge.domain.note.NoteKind;
import io.github.lucablum.knowledge.domain.note.Topic;
import io.quarkiverse.mcp.server.Tool;
import io.quarkiverse.mcp.server.ToolArg;
import io.quarkiverse.mcp.server.ToolResponse;
import jakarta.enterprise.context.ApplicationScoped;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import org.jmolecules.architecture.hexagonal.PrimaryAdapter;

/** The {@code list_topics} and {@code list_notes} tools, which show the AI Agent what the Collection holds. */
@ApplicationScoped
@PrimaryAdapter
public class BrowseTools {

    private final BrowseCollection browse;
    private final ObjectMapper json;

    public BrowseTools(BrowseCollection browse, ObjectMapper json) {
        this.browse = browse;
        this.json = json;
    }

    @Tool(name = "list_topics",
            description = "Lists the Topics of this Collection (first folders below the Vault root) with their number "
                    + "of Notes, so you can choose a 'topic' for search and list_notes. Notes directly in "
                    + "the Vault root have no Topic and are not counted.")
    ToolResponse listTopics() {
        List<TopicEntry> topics = browse.topics().stream().map(TopicEntry::of).toList();
        return success(Map.of("topics", topics));
    }

    @Tool(name = "list_notes",
            description = "Lists every Note of one Topic, including those in subfolders, by Title, with its noteKind "
                    + "('source' or 'own'). Source Notes also show their date (published, otherwise imported) and "
                    + "author where known. The list is complete, so use it to see what exists; use search to find "
                    + "Notes by content.")
    ToolResponse listNotes(
            @ToolArg(description = "The Topic, as list_topics names it.") String topic,
            @ToolArg(description = "Optional. 'source' lists only Source Notes, 'own' only Own Notes. Leave it out "
                    + "for both.", required = false) String kind) {
        if (topic == null || topic.isBlank()) {
            return ToolResponse.error("topic must not be blank");
        }
        Optional<NoteKind> onlyKind;
        try {
            onlyKind = noteKind(kind);
        } catch (IllegalArgumentException e) {
            return ToolResponse.error(e.getMessage());
        }
        List<NoteEntry> notes = notes(new Topic(topic), onlyKind).stream().map(NoteEntry::of).toList();
        return success(Map.of("notes", notes));
    }

    /** A blank kind counts as left out, because that is how the AI Agent leaves out an argument it fills in anyway. */
    private static Optional<NoteKind> noteKind(String kind) {
        return kind == null || kind.isBlank() ? Optional.empty() : Optional.of(NoteKind.ofLabel(kind));
    }

    private List<NoteListing> notes(Topic topic, Optional<NoteKind> onlyKind) {
        return onlyKind.map(kind -> browse.notes(topic, kind)).orElseGet(() -> browse.notes(topic));
    }

    private ToolResponse success(Map<String, ?> result) {
        try {
            return ToolResponse.success(json.writeValueAsString(result));
        } catch (JsonProcessingException e) {
            throw new IllegalStateException(e);
        }
    }

    private record TopicEntry(String topic, int notes) {

        static TopicEntry of(TopicCount count) {
            return new TopicEntry(count.topic().name(), count.notes());
        }
    }

    /** A Note as the AI Agent reads it; a date or author that is not known is left out rather than guessed. */
    @JsonInclude(JsonInclude.Include.NON_NULL)
    private record NoteEntry(String notePath, String title, String noteKind, String date, String author) {

        static NoteEntry of(NoteListing note) {
            return switch (note) {
                case SourceNoteListing source -> new NoteEntry(source.notePath(), source.title(),
                        NoteKind.SOURCE.label(), source.date().orElse(null), source.author().orElse(null));
                case OwnNoteListing own -> new NoteEntry(own.notePath(), own.title(), NoteKind.OWN.label(), null, null);
            };
        }
    }
}
