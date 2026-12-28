package app.wardrobequest.outfit;

import app.wardrobequest.openrouter.OpenRouterException;
import app.wardrobequest.weather.DayConditions;
import java.util.List;
import java.util.UUID;
import org.springframework.stereotype.Service;

@Service
final class SuggestionService {

    private static final int ATTEMPTS = 2;

    private final CandidateRepository candidates;
    private final OutfitStylist stylist;

    SuggestionService(final CandidateRepository candidates, final OutfitStylist stylist) {
        this.candidates = candidates;
        this.stylist = stylist;
    }

    Suggestions suggest(final UUID ownerId, final DayConditions day) {
        final var suitable = CandidateFilter.suitable(candidates.findAll(ownerId), day.season(), day.temperature());
        final var missing = OutfitRules.missing(suitable.stream().map(Candidate::category).toList());
        final var options = suitable.stream().map(item -> new Outfit.Piece(item.id(), item.category())).toList();
        if (!missing.isEmpty()) {
            return new Suggestions(day, List.of(), missing, options);
        }
        return new Suggestions(day, outfits(day, suitable), List.of(), options);
    }

    /** Asks once more when nothing in the answer holds up. */
    private List<Outfit> outfits(final DayConditions day, final List<Candidate> suitable) {
        for (var attempt = 0; attempt < ATTEMPTS; attempt++) {
            final var outfits = OutfitValidator.valid(stylist.propose(day, suitable), suitable);
            if (!outfits.isEmpty()) {
                return outfits;
            }
        }
        throw new OpenRouterException("The stylist model proposed no valid outfit");
    }
}
