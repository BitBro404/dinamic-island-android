package com.d4viddf.hyperbridge.service

import android.app.PendingIntent
import android.app.RemoteInput
import android.app.Service
import android.content.Intent
import android.graphics.Outline
import android.graphics.PixelFormat
import android.graphics.Rect
import android.os.Bundle
import android.os.IBinder
import android.util.Log
import android.view.Gravity
import android.view.KeyEvent
import android.view.View
import android.view.ViewOutlineProvider
import android.view.WindowManager
import androidx.compose.foundation.background
import androidx.compose.foundation.clickable
import androidx.compose.foundation.gestures.detectTapGestures
import androidx.compose.foundation.horizontalScroll
import androidx.compose.foundation.interaction.MutableInteractionSource
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.navigationBarsPadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.wrapContentHeight
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.foundation.text.KeyboardActions
import androidx.compose.foundation.text.KeyboardOptions
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.automirrored.filled.Send
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.material3.TextField
import androidx.compose.material3.TextFieldDefaults
import androidx.compose.runtime.Composable
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.collectAsState
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.focus.FocusRequester
import androidx.compose.ui.focus.focusRequester
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.input.pointer.pointerInput
import androidx.compose.ui.layout.boundsInWindow
import androidx.compose.ui.layout.onGloballyPositioned
import androidx.compose.ui.platform.ComposeView
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.platform.LocalView
import androidx.compose.ui.platform.ViewCompositionStrategy
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.text.input.ImeAction
import androidx.compose.ui.text.input.KeyboardCapitalization
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.core.graphics.drawable.toBitmap
import androidx.core.graphics.toColorInt
import androidx.lifecycle.Lifecycle
import androidx.lifecycle.LifecycleOwner
import androidx.lifecycle.LifecycleRegistry
import androidx.lifecycle.ViewModelStore
import androidx.lifecycle.ViewModelStoreOwner
import androidx.lifecycle.setViewTreeLifecycleOwner
import androidx.lifecycle.setViewTreeViewModelStoreOwner
import androidx.savedstate.SavedStateRegistry
import androidx.savedstate.SavedStateRegistryController
import androidx.savedstate.SavedStateRegistryOwner
import androidx.savedstate.setViewTreeSavedStateRegistryOwner
import com.d4viddf.hyperbridge.R
import com.d4viddf.hyperbridge.models.ActiveIsland
import com.d4viddf.hyperbridge.receiver.IslandActionReceiver
import com.d4viddf.hyperbridge.service.capsule.CapsuleApp
import com.d4viddf.hyperbridge.service.capsule.CapsuleIslands
import com.d4viddf.hyperbridge.service.capsule.Ink
import com.d4viddf.hyperbridge.service.capsule.Picture
import com.d4viddf.hyperbridge.service.message.ReplyDrafts
import com.d4viddf.hyperbridge.ui.theme.HyperBridgeTheme
import kotlinx.coroutines.delay

fun safeParseColorFallback(hex: String?, fallback: Color): Color {
    if (hex == null) return fallback
    return try {
        Color(hex.toColorInt())
    } catch (_: Exception) {
        fallback
    }
}

class InlineReplyService : Service(), LifecycleOwner, ViewModelStoreOwner, SavedStateRegistryOwner {

    private val lifecycleRegistry = LifecycleRegistry(this)
    private val store = ViewModelStore()
    private val savedStateRegistryController = SavedStateRegistryController.create(this)

    override val lifecycle: Lifecycle get() = lifecycleRegistry
    override val viewModelStore: ViewModelStore get() = store
    override val savedStateRegistry: SavedStateRegistry get() = savedStateRegistryController.savedStateRegistry

    private var windowManager: WindowManager? = null
    private var composeView: ComposeView? = null

    override fun onBind(intent: Intent?): IBinder? = null

    override fun onCreate() {
        super.onCreate()
        savedStateRegistryController.performRestore(null)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_CREATE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_START)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_RESUME)
        windowManager = getSystemService(WINDOW_SERVICE) as WindowManager
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        val pendingIntent = intent?.getParcelableExtra<PendingIntent>("pending_intent")
        val resultKey = intent?.getStringExtra("result_key")
        val packageName = intent?.getStringExtra("package_name") ?: ""

        if (pendingIntent == null || resultKey == null) {
            stopSelf()
            return START_NOT_STICKY
        }

        val sourceKey = intent.getStringExtra(IslandActionReceiver.EXTRA_SOURCE_KEY)
        showOverlay(pendingIntent, resultKey, packageName, sourceKey)
        return START_NOT_STICKY
    }

    private fun showOverlay(pendingIntent: PendingIntent, resultKey: String, packageName: String, sourceKey: String?) {
        if (composeView != null) return
        // Read once: the island can end while the user writes.
        val island = sourceKey?.let { NotificationReaderService.instance?.islandOf(it) }
        val draftKey = sourceKey ?: packageName

        composeView = ComposeView(this).apply {
            setViewTreeLifecycleOwner(this@InlineReplyService)
            setViewTreeViewModelStoreOwner(this@InlineReplyService)
            setViewTreeSavedStateRegistryOwner(this@InlineReplyService)
            setViewCompositionStrategy(ViewCompositionStrategy.DisposeOnViewTreeLifecycleDestroyed)

            setContent {
                val preferences = remember { com.d4viddf.hyperbridge.data.AppPreferences(this@InlineReplyService) }
                val themeRepository = remember { com.d4viddf.hyperbridge.data.theme.ThemeRepository(this@InlineReplyService) }
                val activeThemeId by preferences.activeThemeIdFlow.collectAsState(initial = null)
                val activeTheme by themeRepository.activeTheme.collectAsState()

                LaunchedEffect(activeThemeId) {
                    activeThemeId?.let { themeRepository.activateTheme(it) }
                }

                val replyModule = activeTheme?.apps?.get(packageName)?.replyConfig ?: activeTheme?.defaultReply
                
                val useBlur = replyModule?.useBlur ?: false
                val tfCornerRadius = replyModule?.textfieldCornerRadius ?: 24
                val btnCornerRadius = replyModule?.sendButtonCornerRadius ?: 24

                val tfBgColorHex = replyModule?.textfieldBackgroundColor
                val sendColorHex = replyModule?.sendColor
                val txtColorHex = replyModule?.textColor
                val colorMode = replyModule?.colorMode ?: com.d4viddf.hyperbridge.models.theme.ColorMode.DEFAULT

                HyperBridgeTheme {
                    var message by remember { mutableStateOf(drafts.of(draftKey)) }
                    var outcome by remember { mutableStateOf<Int?>(null) }
                    val focusRequester = remember { FocusRequester() }

                    LaunchedEffect(Unit) {
                        try {
                            focusRequester.requestFocus()
                        } catch (e: Exception) {
                            Log.e("InlineReplyService", "Focus failed", e)
                        }
                    }

                    val app = remember { CapsuleIslands.app(this@InlineReplyService, packageName) }
                    // Readable on the black card.
                    val accent = Ink.on(Color.Black).accent(app.color)
                    fun submit(text: String, isChoice: Boolean) {
                        if (outcome == R.string.reply_sent) return
                        message = text
                        val sent = drafts.submit(draftKey, text) {
                            sendReply(pendingIntent, resultKey, text, isChoice) ||
                                currentReply(sourceKey, resultKey)?.let { sendReply(it, resultKey, text, isChoice) } == true
                        }
                        if (text.isNotBlank()) outcome = if (sent) R.string.reply_sent else R.string.reply_failed
                    }
                    LaunchedEffect(outcome) {
                        if (outcome != R.string.reply_sent) return@LaunchedEffect
                        sourceKey?.let { NotificationReaderService.instance?.dismissIslandAfterAction(it) }
                        delay(SENT_MS)
                        removeOverlayAndStop()
                    }

                    val isMaterialYou = colorMode == com.d4viddf.hyperbridge.models.theme.ColorMode.MATERIAL_YOU
                    val tfBgColor = if (isMaterialYou) MaterialTheme.colorScheme.surfaceVariant else (tfBgColorHex?.let { safeParseColorFallback(it, MaterialTheme.colorScheme.surfaceVariant) } ?: TILE)
                    val sendParsedColor = if (isMaterialYou) MaterialTheme.colorScheme.primary else (sendColorHex?.let { safeParseColorFallback(it, MaterialTheme.colorScheme.primary) } ?: accent)
                    val txtColor = if (isMaterialYou) MaterialTheme.colorScheme.onSurface else (txtColorHex?.let { safeParseColorFallback(it, MaterialTheme.colorScheme.onSurface) } ?: Color.White)

                    Box(
                        modifier = Modifier
                            .fillMaxSize()
                            .background(Color.Transparent)
                            .clickable(
                                interactionSource = remember { MutableInteractionSource() },
                                indication = null
                            ) {
                                removeOverlayAndStop()
                            },
                        contentAlignment = Alignment.BottomCenter
                    ) {
                        var cardRect by remember { mutableStateOf(Rect()) }
                        val currentView = LocalView.current
                        LaunchedEffect(cardRect, useBlur) {
                            val wParams = currentView.layoutParams as? WindowManager.LayoutParams ?: return@LaunchedEffect
                            if (!useBlur || cardRect.isEmpty) return@LaunchedEffect
                            val corner = CARD_CORNER.value * currentView.resources.displayMetrics.density
                            currentView.outlineProvider = object : ViewOutlineProvider() {
                                override fun getOutline(view: View, outline: Outline) = outline.setRoundRect(cardRect, corner)
                            }
                            wParams.flags = wParams.flags or WindowManager.LayoutParams.FLAG_BLUR_BEHIND
                            wParams.blurBehindRadius = 50
                            runCatching { windowManager?.updateViewLayout(currentView, wParams) }
                        }
                        Column(
                            Modifier
                                .fillMaxWidth()
                                .navigationBarsPadding()
                                .imePadding()
                                .padding(12.dp)
                                .onGloballyPositioned { coords ->
                                    val b = coords.boundsInWindow()
                                    cardRect = Rect(b.left.toInt(), b.top.toInt(), b.right.toInt(), b.bottom.toInt())
                                }
                                .clip(RoundedCornerShape(CARD_CORNER))
                                .background(Color.Black.copy(alpha = if (useBlur) 0.7f else 1f))
                                // Touches on the card must not reach what closes it.
                                .pointerInput(Unit) { detectTapGestures { } }
                                .padding(16.dp),
                            verticalArrangement = Arrangement.spacedBy(12.dp)
                        ) {
                            island?.let { ReplyHeader(it, app) }
                            val choices = remember { choicesOf(island, resultKey) }
                            if (choices.isNotEmpty()) {
                                Row(Modifier.horizontalScroll(rememberScrollState()), horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                    choices.forEach { choice ->
                                        Text(
                                            choice, color = Color.White, fontSize = 14.sp, maxLines = 1,
                                            modifier = Modifier.clip(CircleShape).background(TILE)
                                                .clickable(role = Role.Button) { submit(choice, isChoice = true) }
                                                .heightIn(min = 48.dp).wrapContentHeight().padding(horizontal = 16.dp)
                                        )
                                    }
                                }
                            }
                            Row(verticalAlignment = Alignment.Bottom, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                                TextField(
                                    value = message,
                                    onValueChange = {
                                        message = it
                                        drafts.keep(draftKey, it)
                                        outcome = null
                                    },
                                    modifier = Modifier.weight(1f).heightIn(min = 56.dp, max = 200.dp).focusRequester(focusRequester),
                                    shape = RoundedCornerShape(tfCornerRadius.dp),
                                    placeholder = {
                                        Text(
                                            island?.let { stringResource(R.string.reply_to, it.title) } ?: stringResource(R.string.reply_hint),
                                            color = txtColor.copy(alpha = 0.7f), maxLines = 1, overflow = TextOverflow.Ellipsis
                                        )
                                    },
                                    textStyle = TextStyle(color = txtColor, fontSize = 16.sp),
                                    colors = TextFieldDefaults.colors(
                                        focusedContainerColor = tfBgColor,
                                        unfocusedContainerColor = tfBgColor,
                                        cursorColor = sendParsedColor,
                                        focusedIndicatorColor = Color.Transparent,
                                        unfocusedIndicatorColor = Color.Transparent
                                    ),
                                    maxLines = 4,
                                    keyboardOptions = KeyboardOptions(capitalization = KeyboardCapitalization.Sentences, imeAction = ImeAction.Send),
                                    keyboardActions = KeyboardActions(onSend = { submit(message, isChoice = false) })
                                )
                                val canSend = message.isNotBlank() && outcome != R.string.reply_sent
                                IconButton(
                                    onClick = { submit(message, isChoice = false) },
                                    enabled = canSend,
                                    modifier = Modifier.size(56.dp).background(if (canSend) sendParsedColor else TILE, RoundedCornerShape(btnCornerRadius.dp))
                                ) {
                                    Icon(
                                        Icons.AutoMirrored.Filled.Send, stringResource(R.string.reply_send),
                                        tint = if (canSend) Ink.on(sendParsedColor).main else Color.White.copy(alpha = 0.38f)
                                    )
                                }
                            }
                            outcome?.let {
                                Text(stringResource(it), color = Color.White, fontSize = 13.sp, modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite })
                            }
                        }
                    }
                }
            }

            setOnKeyListener { _, keyCode, event ->
                if (keyCode == KeyEvent.KEYCODE_BACK && event.action == KeyEvent.ACTION_UP) {
                    removeOverlayAndStop()
                    true
                } else {
                    false
                }
            }
        }

        val params = WindowManager.LayoutParams(
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.MATCH_PARENT,
            WindowManager.LayoutParams.TYPE_APPLICATION_OVERLAY,
            WindowManager.LayoutParams.FLAG_WATCH_OUTSIDE_TOUCH or
            WindowManager.LayoutParams.FLAG_LAYOUT_IN_SCREEN or
            WindowManager.LayoutParams.FLAG_LAYOUT_NO_LIMITS,
            PixelFormat.TRANSLUCENT
        ).apply {
            gravity = Gravity.CENTER
            // We do NOT use FLAG_NOT_FOCUSABLE because we need the keyboard to open!
            // But we must be careful to consume back presses to allow the user to exit.
        }

        try {
            windowManager?.addView(composeView, params)
        } catch (e: Exception) {
            Log.e("InlineReplyService", "Failed to add overlay. SYSTEM_ALERT_WINDOW permission missing?", e)
            stopSelf()
        }
    }

    /** The quick replies the app brings with its own field. */
    private fun choicesOf(island: ActiveIsland?, resultKey: String): List<String> =
        island?.sourceSbn?.notification?.actions.orEmpty().flatMap { it.remoteInputs.orEmpty().toList() }
            .firstOrNull { it.resultKey == resultKey }?.choices.orEmpty().map { it.toString() }.filter { it.isNotBlank() }

    /** The app may have updated its notification since, which cancels the intent this one had. */
    private fun currentReply(sourceKey: String?, resultKey: String): PendingIntent? =
        sourceKey?.let { NotificationReaderService.instance?.currentSource(it) }?.actions.orEmpty()
            .firstOrNull { action -> action.remoteInputs.orEmpty().any { it.resultKey == resultKey } }?.actionIntent

    /** @return false when the app behind it no longer takes it. */
    private fun sendReply(pendingIntent: PendingIntent, resultKey: String, message: String, isChoice: Boolean): Boolean = try {
        val replyIntent = Intent()
        val results = Bundle().apply { putCharSequence(resultKey, message) }
        RemoteInput.addResultsToIntent(arrayOf(RemoteInput.Builder(resultKey).build()), replyIntent, results)
        RemoteInput.setResultsSource(replyIntent, if (isChoice) RemoteInput.SOURCE_CHOICE else RemoteInput.SOURCE_FREE_FORM_INPUT)
        pendingIntent.send(this, 0, replyIntent)
        true
    } catch (e: PendingIntent.CanceledException) {
        Log.e("InlineReplyService", "PendingIntent canceled", e)
        false
    }

    private fun removeOverlayAndStop() {
        try {
            composeView?.let { windowManager?.removeView(it) }
        } catch (e: Exception) {
            Log.e("InlineReplyService", "Failed to remove view", e)
        }
        composeView = null
        stopSelf()
    }

    override fun onDestroy() {
        super.onDestroy()
        removeOverlayAndStop()
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_PAUSE)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_STOP)
        lifecycleRegistry.handleLifecycleEvent(Lifecycle.Event.ON_DESTROY)
        store.clear()
    }

    private companion object {
        /** Outlives the service, which ends each time the card closes. */
        val drafts = ReplyDrafts()
        val CARD_CORNER = 30.dp
        val TILE = Color(0xFF2C2C2E)
        const val SENT_MS = 700L
    }
}

/** Who wrote and what, so the answer does not have to be written from memory. */
@Composable
private fun ReplyHeader(island: ActiveIsland, app: CapsuleApp) {
    val context = LocalContext.current
    val picture = remember {
        val photo = island.sourceSbn?.notification?.getLargeIcon()
        runCatching { photo?.loadDrawable(context)?.toBitmap(PICTURE_PX, PICTURE_PX) }.getOrNull() ?: app.icon
    }
    Row(horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        Picture(picture, 40.dp, CircleShape)
        Column(Modifier.weight(1f)) {
            Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(8.dp)) {
                Text(
                    island.title, Modifier.weight(1f, fill = false), color = Color.White, fontSize = 16.sp, fontWeight = FontWeight.SemiBold,
                    maxLines = 1, overflow = TextOverflow.Ellipsis
                )
                Text(app.label, color = Ink.on(Color.Black).soft, fontSize = 12.sp, maxLines = 1)
            }
            Text(island.text, color = Ink.on(Color.Black).soft, fontSize = 14.sp, maxLines = 4, overflow = TextOverflow.Ellipsis)
        }
    }
}

private const val PICTURE_PX = 120
