package io.github.lucablum.knowledge.domain.catalog;

import org.jmolecules.ddd.annotation.ValueObject;

/** An Own Note as listed for its Topic; dates and an author describe the work behind a Source Note, so it has none. */
@ValueObject
public record OwnNoteListing(String notePath, String title) implements NoteListing {}
