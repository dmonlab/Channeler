package com.dmonlab.channeler

import android.content.Intent
import android.os.Bundle
import androidx.activity.ComponentActivity
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import com.dmonlab.channeler.data.watch.AndroidWatchNotifier
import com.dmonlab.channeler.data.watch.WatchNavigationRequest
import com.dmonlab.channeler.ui.ChannelerApp

class MainActivity : ComponentActivity() {
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()
        handleNavigationIntent(intent)
        setContent {
            ChannelerApp()
        }
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        setIntent(intent)
        handleNavigationIntent(intent)
    }

    private fun handleNavigationIntent(intent: Intent?) {
        val board = intent?.getStringExtra(AndroidWatchNotifier.EXTRA_BOARD_CODE) ?: return
        val threadId = intent.getLongExtra(AndroidWatchNotifier.EXTRA_THREAD_ID, 0L)
        val postId = intent.getLongExtra(AndroidWatchNotifier.EXTRA_POST_ID, 0L)
        if (threadId <= 0L) return
        (application as? ChannelerApplication)?.container?.navigationRequests?.trySend(
            WatchNavigationRequest(board, threadId, postId),
        )
    }
}
