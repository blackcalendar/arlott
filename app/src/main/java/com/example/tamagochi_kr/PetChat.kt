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
}
