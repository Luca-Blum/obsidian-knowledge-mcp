package io.github.lucablum.knowledge.application.catalog;

import io.github.lucablum.knowledge.domain.catalog.NoteListing;
import io.github.lucablum.knowledge.domain.catalog.TopicCount;
import io.github.lucablum.knowledge.domain.note.NoteKind;
import io.github.lucablum.knowledge.domain.note.Topic;
import java.util.List;
import org.jmolecules.architecture.hexagonal.PrimaryPort;

/** What the Collection holds, so the AI Agent can choose where to search. */
@PrimaryPort
public interface BrowseCollection {

    /** Every Topic with its number of Notes, by name; Notes in the Vault root have no Topic and are not counted. */
    List<TopicCount> topics();

    /** Every Note of {@code topic}, including those in subfolders, by Title and then path. */
    List<NoteListing> notes(Topic topic);

    /** The Notes of {@code topic} that are of {@code kind}, in the same order. */
    List<NoteListing> notes(Topic topic, NoteKind kind);
}
