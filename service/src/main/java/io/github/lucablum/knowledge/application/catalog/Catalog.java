package io.github.lucablum.knowledge.application.catalog;

import io.github.lucablum.knowledge.domain.catalog.NoteListing;
import io.github.lucablum.knowledge.domain.catalog.TopicCount;
import io.github.lucablum.knowledge.domain.note.NoteKind;
import io.github.lucablum.knowledge.domain.note.Topic;
import java.util.List;
import org.jmolecules.architecture.hexagonal.SecondaryPort;

/** What the Collection's index holds, by Topic. */
@SecondaryPort
public interface Catalog {

    /** Every Topic with its number of Notes, ordered by name. */
    List<TopicCount> topics();

    /** Every Note within {@code topic}, ordered by Title and then path. */
    List<NoteListing> notes(Topic topic);

    /** The Notes within {@code topic} that are of {@code kind}, in the same order. */
    List<NoteListing> notes(Topic topic, NoteKind kind);
}
