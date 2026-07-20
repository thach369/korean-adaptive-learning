package com.koreanlearning.learnerprofile;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

public final class SkillTagTaxonomy {

    private static final Pattern JSON_STRING = Pattern.compile("\\\"([^\\\"]+)\\\"");

    private SkillTagTaxonomy() {
    }

    public static List<CompetencySkill> normalize(String... values) {
        Set<CompetencySkill> result = new LinkedHashSet<>();
        if (values == null) {
            return List.of();
        }
        for (String value : values) {
            if (value == null || value.isBlank()) {
                continue;
            }
            String normalized = value.toUpperCase(Locale.ROOT);
            if (normalized.contains("PARTICLE") || normalized.contains("TRỢ TỪ")
                    || normalized.contains("E_ESEO") || normalized.contains("EUN_NEUN")
                    || normalized.contains("I_GA")) {
                result.add(CompetencySkill.GRAMMAR);
            }
            for (CompetencySkill skill : CompetencySkill.values()) {
                if (normalized.contains(skill.name())) {
                    result.add(skill);
                }
            }
        }
        return List.copyOf(result);
    }

    public static String toJson(List<CompetencySkill> skills) {
        return skills.stream()
                .distinct()
                .map(skill -> "\"" + skill.name() + "\"")
                .collect(java.util.stream.Collectors.joining(",", "[", "]"));
    }

    public static String topicsToJson(String... topics) {
        if (topics == null) {
            return "[]";
        }
        return java.util.Arrays.stream(topics)
                .filter(value -> value != null && !value.isBlank())
                .map(String::trim)
                .distinct()
                .map(value -> "\"" + escape(value) + "\"")
                .collect(java.util.stream.Collectors.joining(",", "[", "]"));
    }

    public static List<String> readJsonStrings(String json) {
        if (json == null || json.isBlank()) {
            return List.of();
        }
        List<String> values = new ArrayList<>();
        Matcher matcher = JSON_STRING.matcher(json);
        while (matcher.find()) {
            String value = matcher.group(1);
            if (!"skill".equalsIgnoreCase(value) && !"weight".equalsIgnoreCase(value)) {
                values.add(value);
            }
        }
        return values;
    }

    private static String escape(String value) {
        return value.replace("\\", "\\\\").replace("\"", "\\\"");
    }
}
