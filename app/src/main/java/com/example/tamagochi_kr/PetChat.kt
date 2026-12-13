package com.example.tamagochi_kr

import androidx.annotation.StringRes

object PetChat {
    data class Reply(
        val id: String,
        @StringRes val text: Int,
        @StringRes val reaction: Int,
        val leisureBonus: Int
    )

    data class Turn(@StringRes val prompt: Int, val replies: List<Reply>)

    val turns = listOf(
        Turn(
            R.string.chat_first_prompt,
            listOf(
                Reply("talk", R.string.chat_reply_talk, R.string.chat_reaction_talk, 8),
                Reply("rest", R.string.chat_reply_rest, R.string.chat_reaction_rest, 5)
            )
        ),
        Turn(
            R.string.chat_second_prompt,
            listOf(
                Reply("music", R.string.chat_reply_music, R.string.chat_reaction_music, 8),
                Reply("story", R.string.chat_reply_story, R.string.chat_reaction_story, 8)
            )
        )
    )

    val questions = listOf(
        Turn(R.string.chat_how_are_you, listOf(
            Reply("fine", R.string.chat_fine, R.string.chat_glad, 8),
            Reply("tired", R.string.chat_tired, R.string.chat_rest_together, 8)
        )),
        Turn(R.string.chat_how_sleep, listOf(
            Reply("well", R.string.chat_slept_well, R.string.chat_good_sleep, 8),
            Reply("poorly", R.string.chat_slept_poorly, R.string.chat_more_rest, 8)
        )),
        Turn(R.string.chat_look, listOf(
            Reply("great", R.string.chat_look_great, R.string.chat_thanks, 8),
            Reply("change", R.string.chat_try_outfit, R.string.chat_agree, 8)
        ))
    )

    fun question(turn: Int): Turn = questions[turn % questions.size]
}
