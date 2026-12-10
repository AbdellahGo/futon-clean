package io.github.landwarderer.futon.core.content

import java.text.Normalizer
import java.util.Locale

internal class ContentPolicy(private val sources: Map<String, SourceApproval>) {

    data class SourceApproval(val language: String, val reliableClassification: Boolean)

    data class Metadata(
        val sourceId: String,
        val ageRating: AgeRating?,
        val trustedClassification: Boolean,
        val nsfw: Boolean?,
        val title: String,
        val alternateTitles: Collection<String>,
        val tagsAndGenres: Collection<String>,
        val description: String?,
        val classifications: Collection<String>,
    )

    enum class AgeRating {
        ALL_AGES,
        TEEN,
        MATURE,
    }

    fun allowsSource(sourceId: String): Boolean {
        val source = sources[sourceId] ?: return false
        return source.language == "fr" && source.reliableClassification
    }

    fun allows(metadata: Metadata): Boolean {
        if (!allowsSource(metadata.sourceId) ||
            !metadata.trustedClassification ||
            metadata.ageRating != AgeRating.ALL_AGES ||
            metadata.nsfw != false ||
            metadata.title.isBlank() ||
            metadata.description.isNullOrBlank() ||
            metadata.tagsAndGenres.none(String::isNotBlank) ||
            metadata.classifications.none(String::isNotBlank)
        ) {
            return false
        }
        return sequenceOf(metadata.title, metadata.description)
            .plus(metadata.alternateTitles)
            .plus(metadata.tagsAndGenres)
            .plus(metadata.classifications)
            .none(::isBlockedLabel)
    }

    companion object {
        private val formatChars = Regex("""\p{Cf}+""")
        private val latinMarks = Regex("""([A-Za-z])\p{M}+""")
        private val punctuation = Regex("""[^\p{L}\p{N}]+""")
        private val cjk = Regex("""[\u3040-\u30ff\u3400-\u9fff\uac00-\ud7af]""")

        private val blocked = listOf(
            "nsfw", "adult only", "adults only", "adult content", "mature content", "18 plus", "18+",
            "r18", "r18g", "r 18", "porn", "porno", "pornography", "pornographic", "hentai", "ecchi",
            "erotica", "erotic", "smut", "sexually explicit", "explicit sex", "sexual content", "nudity",
            "sexual violence", "sexual assault", "sexual abuse", "fan service", "fanservice",
            "adulte", "contenu adulte", "contenu mature", "réservé aux adultes", "interdit aux mineurs",
            "pornographie", "pornographique", "érotisme", "érotique", "nudité", "contenu sexuel",
            "sexuellement explicite", "sexe explicite", "violence sexuelle", "agression sexuelle",
            "成人向け", "アダルト", "ポルノ", "エロ漫画", "エロマンガ", "エッチ", "お色気", "性的描写",
            "性暴力", "全裸", "成人向", "成人漫画", "色情", "情色", "露骨", "裸露", "性描写",
            "成人漫畫", "性描寫", "限制級", "限制级",
            "성인물", "성인용", "성인만화", "성인 만화", "음란", "포르노", "야한", "성적 묘사", "성폭력",
        ).map(::normalize).distinct()

        fun isBlockedLabel(value: String): Boolean {
            val normalized = normalize(value)
            val compact = normalized.replace(" ", "")
            val words = " $normalized "
            return blocked.any { label ->
                if (cjk.containsMatchIn(label)) {
                    compact.contains(label.replace(" ", ""))
                } else {
                    words.contains(" $label ")
                }
            }
        }

        private fun normalize(value: String): String {
            // NFC restores kana voicing and Hangul syllables after compatibility folding.
            val folded = Normalizer.normalize(value, Normalizer.Form.NFKC)
                .lowercase(Locale.ROOT)
                .replace(formatChars, "")
                .replace("+", " plus ")
            val latinFolded = Normalizer.normalize(folded, Normalizer.Form.NFD)
                .replace(latinMarks, "$1")
            return Normalizer.normalize(latinFolded, Normalizer.Form.NFC)
                .replace(punctuation, " ")
                .trim()
        }
    }
}
