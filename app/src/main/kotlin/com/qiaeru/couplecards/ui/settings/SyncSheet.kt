@file:OptIn(ExperimentalMaterial3ExpressiveApi::class)

package com.qiaeru.couplecards.ui.settings

import android.Manifest
import android.bluetooth.BluetoothAdapter
import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import android.os.Build
import android.provider.Settings
import androidx.activity.compose.LocalActivity
import androidx.activity.compose.rememberLauncherForActivityResult
import androidx.activity.result.contract.ActivityResultContracts
import androidx.compose.animation.core.LinearEasing
import androidx.compose.animation.core.RepeatMode
import androidx.compose.animation.core.animateFloat
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.animation.core.infiniteRepeatable
import androidx.compose.animation.core.rememberInfiniteTransition
import androidx.compose.animation.core.spring
import androidx.compose.animation.core.tween
import androidx.compose.foundation.Canvas
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.remember
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.graphicsLayer
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.qiaeru.couplecards.R
import com.qiaeru.couplecards.sync.PartnerSync
import com.qiaeru.couplecards.sync.SyncStatus
import com.qiaeru.couplecards.ui.card.EmojiImage
import com.qiaeru.couplecards.ui.common.AppIcon
import com.qiaeru.couplecards.ui.common.BigButton
import com.qiaeru.couplecards.ui.common.Sheet
import com.qiaeru.couplecards.ui.feedback.LocalReducedMotion
import com.qiaeru.couplecards.ui.theme.drawShape
import com.qiaeru.couplecards.ui.theme.unitPath

/** Takes the couple through the sync with a second phone, one step at a time, then shows how it goes. */
@Composable
internal fun SyncSheet(sync: PartnerSync, onDismiss: () -> Unit) {
  val status by sync.status.collectAsStateWithLifecycle()
  val partner by sync.partner.collectAsStateWithLifecycle()
  val candidates by sync.candidates.collectAsStateWithLifecycle()
  val request by sync.request.collectAsStateWithLifecycle()
  val context = LocalContext.current
  val activity = LocalActivity.current

  // While it is open, a phone that is not the partner's yet can ask to be.
  DisposableEffect(sync) {
    sync.setPageOpen(true)
    onDispose { sync.setPageOpen(false) }
  }

  val permission = rememberLauncherForActivityResult(ActivityResultContracts.RequestPermission()) { granted ->
    sync.refresh()
    // After two refusals Android no longer asks: only its settings can help.
    if (!granted && Build.VERSION.SDK_INT >= Build.VERSION_CODES.S &&
      activity?.shouldShowRequestPermissionRationale(Manifest.permission.BLUETOOTH_CONNECT) == false
    ) {
      context.open(Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, "package:${context.packageName}".toUri()))
    }
  }
  val turnOn = rememberLauncherForActivityResult(ActivityResultContracts.StartActivityForResult()) { sync.refresh() }
  val pair = { context.open(Intent(Settings.ACTION_BLUETOOTH_SETTINGS)) }

  Sheet(stringResource(R.string.settings_sync), onDismiss) {
    Column(Modifier.padding(horizontal = 8.dp), verticalArrangement = Arrangement.spacedBy(16.dp)) {
      TwoPhones(together = status == SyncStatus.CONNECTED, searching = status == SyncStatus.WAITING)
      val name = partner?.name.orEmpty()
      when (status) {
        SyncStatus.UNAVAILABLE -> Unit
        SyncStatus.NOT_ALLOWED -> {
          Words(null, stringResource(R.string.sync_intro))
          Words(null, stringResource(R.string.sync_allow_hint))
          Action(R.string.sync_allow) {
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.S) permission.launch(Manifest.permission.BLUETOOTH_CONNECT)
          }
        }
        SyncStatus.BLUETOOTH_OFF -> {
          Words(null, stringResource(R.string.sync_intro))
          Words(null, stringResource(R.string.sync_turnOn_hint))
          Action(R.string.sync_turnOn) { turnOn.launch(Intent(BluetoothAdapter.ACTION_REQUEST_ENABLE)) }
        }
        SyncStatus.NO_PARTNER -> {
          Words(null, stringResource(R.string.sync_intro))
          if (candidates.isEmpty()) {
            Words(null, stringResource(R.string.sync_none))
            Action(R.string.sync_pair, onClick = pair)
          } else {
            Words(stringResource(R.string.sync_choose), stringResource(R.string.sync_choose_hint))
            Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap)) {
              candidates.forEachIndexed { i, phone ->
                SegmentedListItem(
                  onClick = { sync.choose(phone) },
                  shapes = ListItemDefaults.segmentedShapes(i, candidates.size),
                  leadingContent = { RowIcon(R.drawable.ic_phone) },
                  trailingContent = { AppIcon(R.drawable.ic_chevron, size = 20.dp) },
                  verticalAlignment = Alignment.CenterVertically,
                  colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest)
                ) { RowTitle(phone.name) }
              }
            }
            Quiet(R.string.sync_pair, pair)
          }
        }
        SyncStatus.UNPAIRED -> {
          Words(stringResource(R.string.sync_unpaired, name), stringResource(R.string.sync_unpaired_hint))
          Action(R.string.sync_pair, onClick = pair)
          Quiet(R.string.sync_stop) { sync.choose(null) }
        }
        SyncStatus.WAITING -> {
          Words(stringResource(R.string.sync_waiting, name), stringResource(R.string.sync_waiting_hint))
          Action(R.string.sync_retry, onClick = sync::tryNow)
          Quiet(R.string.sync_stop) { sync.choose(null) }
        }
        SyncStatus.CONNECTED -> {
          Words(stringResource(R.string.sync_connected, name), stringResource(R.string.sync_connected_hint))
          Quiet(R.string.sync_stop) { sync.choose(null) }
        }
      }
    }
  }

  request?.let { asked ->
    AlertDialog(
      onDismissRequest = { sync.answer(asked, false) },
      icon = { RowIcon(R.drawable.ic_sync) },
      title = { Text(stringResource(R.string.sync_request_title, asked.name), textAlign = TextAlign.Center) },
      text = { Text(stringResource(R.string.sync_request_text)) },
      confirmButton = {
        Button(onClick = { sync.answer(asked, true) }, shapes = ButtonDefaults.shapes()) {
          Text(stringResource(R.string.sync_request_accept))
        }
      },
      dismissButton = {
        TextButton(onClick = { sync.answer(asked, false) }, shapes = ButtonDefaults.shapes()) {
          Text(stringResource(R.string.sync_request_decline))
        }
      }
    )
  }
}

@Composable
private fun Words(title: String?, text: String) {
  val type = MaterialTheme.typography
  Column(
    modifier = Modifier.fillMaxWidth().semantics(mergeDescendants = true) { liveRegion = LiveRegionMode.Polite },
    verticalArrangement = Arrangement.spacedBy(4.dp)
  ) {
    if (title != null) Text(title, style = type.titleLargeEmphasized)
    Text(text, style = type.bodyLarge, color = MaterialTheme.colorScheme.onSurfaceVariant)
  }
}

@Composable
private fun Action(label: Int, onClick: () -> Unit) {
  BigButton(stringResource(label), null, onClick, Modifier.fillMaxWidth())
}

@Composable
private fun Quiet(label: Int, onClick: () -> Unit) {
  TextButton(onClick = onClick, modifier = Modifier.fillMaxWidth(), shapes = ButtonDefaults.shapes()) { Text(stringResource(label)) }
}

/**
 * One shape per phone. They sway apart while they look for each other, then
 * spring together around a heart.
 */
@Composable
private fun TwoPhones(together: Boolean, searching: Boolean) {
  val scheme = MaterialTheme.colorScheme
  val meet by animateFloatAsState(if (together) 1f else 0f, spring(dampingRatio = 0.45f, stiffness = 180f), label = "meet")
  // Still unless it says something, and always with the animations off.
  val loop = if (LocalReducedMotion.current || !(together || searching)) null else rememberInfiniteTransition(label = "phones")
  val spin = loop?.animateFloat(0f, 360f, infiniteRepeatable(tween(24_000, easing = LinearEasing)), label = "spin")
  val sway = loop?.animateFloat(-1f, 1f, infiniteRepeatable(tween(900), RepeatMode.Reverse), label = "sway")
  val left = remember { MaterialShapes.Cookie9Sided.unitPath() }
  val right = remember { MaterialShapes.Clover4Leaf.unitPath() }
  Box(Modifier.fillMaxWidth().height(136.dp), contentAlignment = Alignment.Center) {
    Canvas(Modifier.fillMaxSize()) {
      val swing = (sway?.value ?: 0f) * (1f - meet)
      val apart = (74f - 40f * meet + 6f * swing).dp.toPx()
      val side = 104.dp.toPx()
      val turn = spin?.value ?: 0f
      drawShape(left, scheme.primary, Offset(center.x - apart, center.y), side, turn)
      drawShape(right, scheme.tertiary, Offset(center.x + apart, center.y), side, -turn, alpha = 0.92f)
    }
    EmojiImage(
      "two-hearts",
      Modifier.size(64.dp).graphicsLayer {
        val beat = 1f + 0.06f * (sway?.value ?: 0f)
        scaleX = meet * beat
        scaleY = meet * beat
      }
    )
  }
}

private fun Context.open(intent: Intent) {
  try {
    startActivity(intent)
  } catch (_: ActivityNotFoundException) {
  }
}
