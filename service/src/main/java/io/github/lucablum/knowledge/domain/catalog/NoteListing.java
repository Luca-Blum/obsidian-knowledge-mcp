package io.github.lucablum.knowledge.domain.catalog;

import org.jmolecules.ddd.annotation.ValueObject;

/** A Note as listed for its Topic, before the AI Agent decides whether to search or read it. */
@ValueObject
public sealed interface NoteListing permits SourceNoteListing, OwnNoteListing {

    String notePath();

    String title();
}
