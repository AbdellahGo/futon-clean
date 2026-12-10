package io.github.landwarderer.futon.core.content

import io.github.landwarderer.futon.core.content.ContentPolicy.AgeRating
import io.github.landwarderer.futon.core.content.ContentPolicy.Metadata
import io.github.landwarderer.futon.core.content.ContentPolicy.SourceApproval
import org.junit.Assert.assertFalse
import org.junit.Assert.assertTrue
import org.junit.Test

class ContentPolicyTest {

    private val policy = ContentPolicy(
        mapOf(
            "REVIEWED_FR" to SourceApproval("fr", reliableClassification = true),
            "UNCLASSIFIED_MIXED_FR" to SourceApproval("fr", reliableClassification = false),
            "NON_FRENCH" to SourceApproval("en", reliableClassification = true),
        ),
    )

    private val safe = Metadata(
        sourceId = "REVIEWED_FR",
        ageRating = AgeRating.ALL_AGES,
        trustedClassification = true,
        nsfw = false,
        title = "Les Veilleurs de Jade",
        alternateTitles = listOf("The Jade Guardians"),
        tagsAndGenres = listOf("Action", "Fantaisie", "Arts martiaux", "Murim", "Cultivation"),
        description = "Une équipe protège sa vallée et apprend les arts martiaux.",
        classifications = listOf("Tous publics"),
    )

    @Test
    fun acceptsOrdinaryGenresFromAnApprovedFrenchAdapter() {
        assertTrue(policy.allowsSource(safe.sourceId))
        assertTrue(policy.allows(safe))
        for (genre in safe.tagsAndGenres) {
            assertTrue(policy.allows(safe.copy(tagsAndGenres = listOf(genre))))
        }
    }

    @Test
    fun rejectsUnknownMixedAndNonFrenchSources() {
        for (source in listOf("UNKNOWN", "UNCLASSIFIED_MIXED_FR", "NON_FRENCH", "mihon:101")) {
            assertFalse(policy.allowsSource(source))
            assertFalse(policy.allows(safe.copy(sourceId = source)))
        }
    }

    @Test
    fun rejectsMissingOrUntrustedClassification() {
        val incomplete = listOf(
            safe.copy(trustedClassification = false),
            safe.copy(ageRating = null),
            safe.copy(nsfw = null),
            safe.copy(title = " "),
            safe.copy(description = null),
            safe.copy(tagsAndGenres = emptyList()),
            safe.copy(classifications = emptyList()),
        )
        incomplete.forEach { assertFalse(policy.allows(it)) }
    }

    @Test
    fun rejectsAgeRatingsAndContradictoryFlags() {
        assertFalse(policy.allows(safe.copy(nsfw = true)))
        assertFalse(policy.allows(safe.copy(ageRating = AgeRating.TEEN)))
        assertFalse(policy.allows(safe.copy(ageRating = AgeRating.MATURE)))
        assertFalse(policy.allows(safe.copy(nsfw = false, tagsAndGenres = listOf("ecchi"))))
    }

    @Test
    fun matchesClassificationVariantsAcrossLanguages() {
        val labels = listOf("ＥＣＣＨＩ", "É-R18+", "ÉROTIQUE", "Interdit-aux-mineurs", "成人向け", "限制級", "성인 만화")
        for (label in labels) {
            assertFalse(policy.allows(safe.copy(tagsAndGenres = listOf(label))))
        }
    }

    @Test
    fun appliesTheBaselineToAllTextFields() {
        assertFalse(policy.allows(safe.copy(title = "Fixture [18+]")))
        assertFalse(policy.allows(safe.copy(alternateTitles = listOf("Fixture NSFW"))))
        assertFalse(policy.allows(safe.copy(description = "Classification de test : nudité.")))
        assertFalse(policy.allows(safe.copy(classifications = listOf("Mature content"))))
    }
}
