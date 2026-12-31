package com.d4viddf.hyperbridge.ui.panel

import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.material3.OutlinedTextField
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.res.stringResource
import com.d4viddf.hyperbridge.R
import com.d4viddf.hyperbridge.data.AppPreferences
import com.d4viddf.hyperbridge.service.capsule.OwnCard
import com.d4viddf.hyperbridge.ui.theme.HyperBridgeTheme
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.launch

/** Writes the note of a card. The keyboard does not work over the capsule, which is not an activity. */
class NoteActivity : ComponentActivity() {
    private val preferences by lazy { AppPreferences(applicationContext) }
    private val card by lazy { intent.getIntExtra(EXTRA_CARD, -1) }
    /** Null until it is read, so leaving early does not erase it. */
    private var note by mutableStateOf<String?>(null)

    override fun onCreate(savedInstanceState: Bundle?) {
        enableEdgeToEdge()
        super.onCreate(savedInstanceState)
        setContent {
            HyperBridgeTheme(darkTheme = true) {
                IslandSheet(onClosed = ::finish) { close ->
                    LaunchedEffect(Unit) {
                        if (note == null) note = preferences.ownCardsFlow.first().getOrNull(card)?.note ?: return@LaunchedEffect finish()
                    }
                    val text = note ?: return@IslandSheet
                    val focus = remember { FocusRequester() }
                    LaunchedEffect(Unit) { focus.requestFocus() }
                    OutlinedTextField(
                        text, onValueChange = { note = it.take(OwnCard.MAX_NOTE) }, Modifier.fillMaxWidth().focusRequester(focus),
                        label = { Text(stringResource(R.string.piece_note)) }, minLines = 3, maxLines = 8
                    )
                    TextButton(onClick = close) { Text(stringResource(R.string.save)) }
                }
            }
        }
    }

    override fun onStop() {
        super.onStop()
        val text = note ?: return
        // Not in the scope of the activity, which ends with it.
        CoroutineScope(Dispatchers.IO).launch {
            preferences.changeOwnCards { cards -> cards.mapIndexed { index, it -> if (index == card) it.copy(note = text) else it } }
        }
    }

    override fun onUserLeaveHint() {
        super.onUserLeaveHint()
        finish()
    }

    companion object {
        const val EXTRA_CARD = "card"
    }
}
