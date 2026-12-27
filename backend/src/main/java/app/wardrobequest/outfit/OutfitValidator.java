package app.wardrobequest.outfit;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.function.Function;
import java.util.stream.Collectors;

/** Keeps only the proposals made of the candidates themselves that form a complete outfit. */
final class OutfitValidator {

    private static final int MOST = 3;

    private OutfitValidator() {
    }

    static List<Outfit> valid(final List<Proposal> proposals, final List<Candidate> candidates) {
        final var known = candidates.stream()
                .collect(Collectors.toMap(candidate -> candidate.id().toString(), Function.identity()));
        final var seen = new HashSet<List<String>>();
        return proposals.stream()
                .filter(proposal -> isValid(proposal, known))
                .filter(proposal -> seen.add(proposal.itemIds().stream().sorted().toList()))
                .limit(MOST)
                .map(proposal -> outfit(proposal, known))
                .toList();
    }

    private static boolean isValid(final Proposal proposal, final Map<String, Candidate> known) {
        final var ids = proposal.itemIds();
        final var items = ids.stream().map(known::get).filter(Objects::nonNull).toList();
        return items.size() == ids.size()
                && ids.stream().distinct().count() == ids.size()
                && OutfitRules.isComplete(items.stream().map(Candidate::category).toList());
    }

    private static Outfit outfit(final Proposal proposal, final Map<String, Candidate> known) {
        final var pieces = proposal.itemIds().stream()
                .map(known::get)
                .map(item -> new Outfit.Piece(item.id(), item.category()))
                .toList();
        return new Outfit(pieces, proposal.reason());
    }
}
