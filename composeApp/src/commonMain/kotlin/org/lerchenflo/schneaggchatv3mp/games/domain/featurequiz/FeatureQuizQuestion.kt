package org.lerchenflo.schneaggchatv3mp.games.domain.featurequiz

/**
 * A scored quiz question about a feature the app has, without its texts.
 *
 * [id] finds the texts again. [answerCount] counts the answers about the feature, the right one first.
 * [seedKey] links the question to the feature's seeded entry on the feedback board
 * ([org.lerchenflo.schneaggchatv3mp.feedback.domain.FeedbackEntry.seedKey]), whose vote buttons the
 * player rates the feature with.
 */
data class FeatureQuizQuestion(
    val id: Int,
    val seedKey: String,
    val answerCount: Int,
)
