package edu.sst.homerepairservicehub.service;

import java.util.HashSet;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import org.springframework.http.HttpStatus;
import org.springframework.web.server.ResponseStatusException;

final class InputNormalizer {

    private static final int MAX_TAG_LENGTH = 64;

    private InputNormalizer() {
    }

    static String requireNonBlank(String value, String fieldName) {
        if (value == null || value.isBlank()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, fieldName + " must not be blank");
        }
        return value.trim();
    }

    static Set<String> normalizeTags(List<String> rawTags) {
        if (rawTags == null || rawTags.isEmpty()) {
            throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "tags must contain at least one tag");
        }

        Set<String> normalized = new LinkedHashSet<>();
        Set<String> seenLower = new HashSet<>();
        for (String rawTag : rawTags) {
            if (rawTag == null || rawTag.isBlank()) {
                throw new ResponseStatusException(HttpStatus.BAD_REQUEST, "tags must not contain blank values");
            }
            String trimmed = rawTag.trim();
            if (trimmed.length() > MAX_TAG_LENGTH) {
                throw new ResponseStatusException(
                        HttpStatus.BAD_REQUEST,
                        "each tag must be at most " + MAX_TAG_LENGTH + " characters"
                );
            }
            if (seenLower.add(trimmed.toLowerCase(Locale.ROOT))) {
                normalized.add(trimmed);
            }
        }
        return normalized;
    }
}
