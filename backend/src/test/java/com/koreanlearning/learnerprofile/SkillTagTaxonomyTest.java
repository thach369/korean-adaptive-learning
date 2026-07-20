package com.koreanlearning.learnerprofile;

import static org.assertj.core.api.Assertions.assertThat;

import java.util.List;
import org.junit.jupiter.api.Test;

class SkillTagTaxonomyTest {

    @Test
    void particleIsNormalizedAsGrammarInsteadOfVocabulary() {
        assertThat(SkillTagTaxonomy.normalize("particle_e_eseo"))
                .containsExactly(CompetencySkill.GRAMMAR)
                .doesNotContain(CompetencySkill.VOCABULARY);
    }

    @Test
    void normalizesObjectAndPlainJsonTagsWithoutDuplicates() {
        String raw = "[{\"skill\":\"reading\",\"weight\":0.7},{\"skill\":\"grammar\"}]";

        assertThat(SkillTagTaxonomy.normalize(raw, "READING"))
                .containsExactly(CompetencySkill.READING, CompetencySkill.GRAMMAR);
        assertThat(SkillTagTaxonomy.toJson(List.of(CompetencySkill.READING, CompetencySkill.GRAMMAR)))
                .isEqualTo("[\"READING\",\"GRAMMAR\"]");
    }
}
