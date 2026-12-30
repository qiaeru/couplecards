@file:OptIn(ExperimentalMaterial3Api::class, ExperimentalMaterial3ExpressiveApi::class)

package com.qiaeru.couplecards.ui.settings

import android.content.ActivityNotFoundException
import android.content.Context
import android.content.Intent
import androidx.annotation.DrawableRes
import androidx.appcompat.app.AppCompatDelegate
import androidx.compose.animation.core.animateFloatAsState
import androidx.compose.foundation.background
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxScope
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.ColumnScope
import androidx.compose.foundation.layout.FlowRow
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxHeight
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.rememberScrollState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.selection.selectableGroup
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.verticalScroll
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.ButtonDefaults
import androidx.compose.material3.ButtonGroupDefaults
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.ExperimentalMaterial3ExpressiveApi
import androidx.compose.material3.Icon
import androidx.compose.material3.ListItemDefaults
import androidx.compose.material3.MaterialShapes
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.SegmentedListItem
import androidx.compose.material3.SheetValue
import androidx.compose.material3.Surface
import androidx.compose.material3.Switch
import androidx.compose.material3.SwitchDefaults
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.material3.ToggleButton
import androidx.compose.material3.ToggleButtonDefaults
import androidx.compose.material3.rememberBottomSheetState
import androidx.compose.material3.toShape
import androidx.compose.runtime.Composable
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.saveable.rememberSaveable
import androidx.compose.runtime.setValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.luminance
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.res.booleanResource
import androidx.compose.ui.res.colorResource
import androidx.compose.ui.res.painterResource
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.heading
import androidx.compose.ui.semantics.role
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.core.net.toUri
import androidx.core.os.LocaleListCompat
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.qiaeru.couplecards.R
import com.qiaeru.couplecards.deck.SUPPORTED_LOCALES
import com.qiaeru.couplecards.state.PaletteChoice
import com.qiaeru.couplecards.state.ThemeMode
import com.qiaeru.couplecards.sync.PartnerSync
import com.qiaeru.couplecards.sync.SyncStatus
import com.qiaeru.couplecards.ui.GameViewModel
import com.qiaeru.couplecards.ui.common.AppIcon
import com.qiaeru.couplecards.ui.common.TabScreen
import com.qiaeru.couplecards.ui.common.TabTitle
import com.qiaeru.couplecards.ui.common.cardLanguage
import com.qiaeru.couplecards.ui.theme.MorphShape
import com.qiaeru.couplecards.ui.theme.Morphs
import com.qiaeru.couplecards.ui.theme.colorScheme
import com.qiaeru.couplecards.ui.theme.supportsDynamicColor

// License names are proper nouns, not translated wording, so they live in code.
private val LICENSES = listOf(
  "Couplecards: GNU General Public License 3.0 or later",
  "Fluent UI Emoji (Microsoft): MIT License",
  "Google Sans Flex (The Google Sans Flex Authors): SIL Open Font License 1.1",
  "AndroidX and Jetpack Compose (Google): Apache License 2.0",
  "Kotlin and kotlinx libraries (JetBrains): Apache License 2.0"
)

private const val SOURCE_CODE_URL = "https://github.com/qiaeru/couplecards"
private const val PRIVACY_URL = "$SOURCE_CODE_URL/blob/main/PRIVACY.md"
private const val SUPPORT_URL = "https://ko-fi.com/qiaeru"

@Composable
fun SettingsScreen(
  viewModel: GameViewModel,
  sync: PartnerSync,
  onReplayTutorial: () -> Unit,
  onResetData: () -> Unit
) {
  val uiState by viewModel.uiState.collectAsStateWithLifecycle()
  val settings = uiState.playerState.settings
  val context = LocalContext.current
  var showLanguageDialog by rememberSaveable { mutableStateOf(false) }
  var showResetDialog by rememberSaveable { mutableStateOf(false) }
  var showSyncSheet by rememberSaveable { mutableStateOf(false) }
  var showLicensesDialog by rememberSaveable { mutableStateOf(false) }

  var icon by remember { mutableStateOf(AppIconChoice.current(context)) }

  TabScreen { padding ->
    Column(
      Modifier
        .fillMaxSize()
        .verticalScroll(rememberScrollState())
        .padding(padding)
    ) {
      TabTitle(stringResource(R.string.settings_title))
      Section(stringResource(R.string.settings_appearance), first = true) {
        BlockRow(0, 4, R.drawable.ic_theme, stringResource(R.string.settings_theme)) {
          ThemePicker(settings.theme, viewModel::setTheme)
        }
        BlockRow(1, 4, R.drawable.ic_palette, stringResource(R.string.settings_palette), paletteLabel(settings.palette)) {
          PalettePicker(settings.palette, viewModel::setPalette)
        }
        BlockRow(2, 4, R.drawable.ic_app_icon, stringResource(R.string.settings_icon), stringResource(R.string.settings_icon_hint)) {
          IconPicker(icon) {
            it.select()
            icon = it
          }
        }
        val language = cardLanguage()
        ActionRow(3, 4, R.drawable.ic_language, stringResource(R.string.settings_language), languageLabel(language), { showLanguageDialog = true }) {
          Flag(language)
        }
      }
      Section(stringResource(R.string.settings_feedback)) {
        ToggleRow(0, 2, R.drawable.ic_vibration, stringResource(R.string.settings_vibrations), settings.vibrations, viewModel::setVibrations)
        ToggleRow(1, 2, R.drawable.ic_sound, stringResource(R.string.settings_sounds), settings.sounds, viewModel::setSounds)
      }
      Section(stringResource(R.string.settings_game)) {
        val syncStatus by sync.status.collectAsStateWithLifecycle()
        val syncable = syncStatus != SyncStatus.UNAVAILABLE
        val first = if (syncable) 1 else 0
        if (syncable) {
          val partner = uiState.playerState.partner
          val value = when {
            partner == null -> stringResource(R.string.settings_sync_hint)
            syncStatus == SyncStatus.CONNECTED -> stringResource(R.string.sync_connected, partner.name)
            else -> partner.name
          }
          ActionRow(0, first + 2, R.drawable.ic_sync, stringResource(R.string.settings_sync), value, { showSyncSheet = true })
        }
        ActionRow(first, first + 2, R.drawable.ic_tour, stringResource(R.string.settings_tutorial), null, onReplayTutorial)
        ActionRow(first + 1, first + 2, R.drawable.ic_delete, stringResource(R.string.settings_resetData), null, { showResetDialog = true }, danger = true)
      }
      Section(stringResource(R.string.settings_about)) {
        // Google Play forbids links to other ways to pay: its build has no such row.
        val support = booleanResource(R.bool.support_link)
        val first = if (support) 1 else 0
        val count = first + 3
        if (support) {
          ActionRow(
            0, count, R.drawable.ic_support, stringResource(R.string.settings_support), stringResource(R.string.settings_support_hint),
            { context.openPage(SUPPORT_URL) }
          )
        }
        ActionRow(first, count, R.drawable.ic_privacy, stringResource(R.string.settings_privacy), null, { context.openPage(PRIVACY_URL) })
        ActionRow(first + 1, count, R.drawable.ic_github, stringResource(R.string.settings_sourceCode), null, { context.openPage(SOURCE_CODE_URL) })
        ActionRow(first + 2, count, R.drawable.ic_license, stringResource(R.string.settings_licenses), null, { showLicensesDialog = true })
      }
    }
  }

  if (showLanguageDialog) {
    LanguageSheet(onDismiss = { showLanguageDialog = false })
  }
  if (showSyncSheet) {
    SyncSheet(sync, onDismiss = { showSyncSheet = false })
  }
  if (showResetDialog) {
    ResetDialog(
      synced = uiState.playerState.partner != null,
      onDismiss = { showResetDialog = false },
      onConfirm = {
        showResetDialog = false
        onResetData()
      }
    )
  }
  if (showLicensesDialog) {
    LicensesSheet(onDismiss = { showLicensesDialog = false })
  }
}

/** A titled group of rows that read as one block. */
@Composable
private fun Section(title: String, first: Boolean = false, rows: @Composable ColumnScope.() -> Unit) {
  Text(
    text = title,
    modifier = Modifier
      .padding(start = 8.dp, top = if (first) 0.dp else 24.dp, bottom = 8.dp)
      .semantics { heading() },
    style = MaterialTheme.typography.titleSmallEmphasized,
    color = MaterialTheme.colorScheme.primary
  )
  Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap), content = rows)
}

@Composable
private fun rowColors() = with(MaterialTheme.colorScheme) {
  // The switch shows the state: the row itself stays the same when on.
  ListItemDefaults.segmentedColors(
    containerColor = surfaceContainer,
    selectedContainerColor = surfaceContainer,
    selectedContentColor = onSurface
  )
}

/** The icon of a row, on a small shape of its own. */
@Composable
internal fun RowIcon(@DrawableRes icon: Int, danger: Boolean = false) {
  val scheme = MaterialTheme.colorScheme
  Box(
    Modifier
      .size(40.dp)
      .clip(MaterialShapes.Cookie9Sided.toShape())
      .background(if (danger) scheme.errorContainer else scheme.secondaryContainer),
    contentAlignment = Alignment.Center
  ) { AppIcon(icon, size = 20.dp, tint = if (danger) scheme.onErrorContainer else scheme.onSecondaryContainer) }
}

@Composable
internal fun RowTitle(text: String) = Text(text, style = MaterialTheme.typography.titleMediumEmphasized)

@Composable
private fun ActionRow(
  index: Int,
  count: Int,
  @DrawableRes icon: Int,
  title: String,
  value: String?,
  onClick: () -> Unit,
  danger: Boolean = false,
  trailing: @Composable () -> Unit = { AppIcon(R.drawable.ic_chevron, size = 20.dp) }
) {
  SegmentedListItem(
    onClick = onClick,
    shapes = ListItemDefaults.segmentedShapes(index, count),
    leadingContent = { RowIcon(icon, danger) },
    supportingContent = value?.let { { Text(it) } },
    trailingContent = trailing,
    verticalAlignment = Alignment.CenterVertically,
    colors = rowColors()
  ) { RowTitle(title) }
}

@Composable
private fun ToggleRow(index: Int, count: Int, @DrawableRes icon: Int, title: String, checked: Boolean, onChange: (Boolean) -> Unit) {
  SegmentedListItem(
    checked = checked,
    onCheckedChange = onChange,
    shapes = ListItemDefaults.segmentedShapes(index, count),
    modifier = Modifier.semantics { role = Role.Switch },
    leadingContent = { RowIcon(icon) },
    trailingContent = {
      Switch(
        checked = checked,
        // The row takes the tap.
        onCheckedChange = null,
        thumbContent = { AppIcon(if (checked) R.drawable.ic_check else R.drawable.ic_close, size = SwitchDefaults.IconSize) }
      )
    },
    verticalAlignment = Alignment.CenterVertically,
    colors = rowColors()
  ) { RowTitle(title) }
}

/** A row that holds its choices right below its title. */
@Composable
private fun BlockRow(
  index: Int,
  count: Int,
  @DrawableRes icon: Int,
  title: String,
  value: String? = null,
  choices: @Composable () -> Unit
) {
  Surface(shape = ListItemDefaults.segmentedShapes(index, count).shape, color = MaterialTheme.colorScheme.surfaceContainer) {
    Column(Modifier.fillMaxWidth().padding(16.dp), verticalArrangement = Arrangement.spacedBy(14.dp)) {
      Row(verticalAlignment = Alignment.CenterVertically, horizontalArrangement = Arrangement.spacedBy(12.dp)) {
        RowIcon(icon)
        Column {
          RowTitle(title)
          if (value != null) {
            Text(value, style = MaterialTheme.typography.bodyMedium, color = MaterialTheme.colorScheme.onSurfaceVariant)
          }
        }
      }
      choices()
    }
  }
}

@Composable
private fun ThemePicker(selected: ThemeMode, onSelect: (ThemeMode) -> Unit) {
  val modes = listOf(
    ThemeMode.SYSTEM to R.string.settings_theme_system,
    ThemeMode.LIGHT to R.string.settings_theme_light,
    ThemeMode.DARK to R.string.settings_theme_dark
  )
  Row(
    Modifier.fillMaxWidth().selectableGroup(),
    horizontalArrangement = Arrangement.spacedBy(ButtonGroupDefaults.ConnectedSpaceBetween)
  ) {
    modes.forEachIndexed { i, (mode, label) ->
      ToggleButton(
        checked = mode == selected,
        onCheckedChange = { onSelect(mode) },
        modifier = Modifier.weight(1f).semantics { role = Role.RadioButton },
        shapes = when (i) {
          0 -> ButtonGroupDefaults.connectedLeadingButtonShapes()
          modes.lastIndex -> ButtonGroupDefaults.connectedTrailingButtonShapes()
          else -> ButtonGroupDefaults.connectedMiddleButtonShapes()
        },
        colors = ToggleButtonDefaults.colors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest),
        contentPadding = PaddingValues(horizontal = 6.dp, vertical = 10.dp)
      ) { Text(stringResource(label), maxLines = 1) }
    }
  }
}

/** One choice of a picker: its shape blooms into a cookie once chosen. */
@Composable
private fun Swatch(selected: Boolean, label: String, onClick: () -> Unit, content: @Composable BoxScope.() -> Unit) {
  val progress by animateFloatAsState(if (selected) 1f else 0f, MaterialTheme.motionScheme.defaultSpatialSpec(), label = "swatch")
  Box(Modifier.size(56.dp)) {
    Box(
      Modifier
        .fillMaxSize()
        .clip(MorphShape(Morphs.swatch, progress))
        .selectable(selected = selected, role = Role.RadioButton, onClick = onClick)
        .semantics { contentDescription = label },
      contentAlignment = Alignment.Center,
      content = content
    )
    if (selected) SelectedMark(Modifier.align(Alignment.BottomEnd))
  }
}

@Composable
private fun Swatches(content: @Composable () -> Unit) {
  FlowRow(
    modifier = Modifier.fillMaxWidth().selectableGroup(),
    horizontalArrangement = Arrangement.spacedBy(8.dp),
    verticalArrangement = Arrangement.spacedBy(8.dp)
  ) { content() }
}

@Composable
private fun PalettePicker(selected: PaletteChoice, onSelect: (PaletteChoice) -> Unit) {
  val context = LocalContext.current
  val light = MaterialTheme.colorScheme.surface.luminance() > 0.5f
  Swatches {
    for (palette in PaletteChoice.entries) {
      if (palette == PaletteChoice.DYNAMIC && !supportsDynamicColor) continue
      val scheme = remember(palette, light) { colorScheme(context, palette, light) }
      Swatch(palette == selected, paletteLabel(palette), { onSelect(palette) }) {
        // The two pile colors, side by side.
        Row(Modifier.fillMaxSize()) {
          Box(Modifier.weight(1f).fillMaxHeight().background(scheme.primary))
          Box(Modifier.weight(1f).fillMaxHeight().background(scheme.tertiary))
        }
      }
    }
  }
}

@Composable
private fun IconPicker(selected: AppIconChoice, onSelect: (AppIconChoice) -> Unit) {
  Swatches {
    for (icon in AppIconChoice.entries) {
      if (icon == AppIconChoice.DYNAMIC && !supportsDynamicColor) continue
      Swatch(icon == selected, paletteLabel(icon.palette), { if (icon != selected) onSelect(icon) }) {
        Box(Modifier.fillMaxSize().background(colorResource(icon.background)), contentAlignment = Alignment.Center) {
          Icon(painterResource(R.drawable.ic_logo), null, Modifier.size(30.dp), tint = colorResource(icon.foreground))
        }
      }
    }
  }
}

@Composable
private fun SelectedMark(modifier: Modifier) {
  val scheme = MaterialTheme.colorScheme
  Box(modifier.size(22.dp).clip(CircleShape).background(scheme.inverseSurface), contentAlignment = Alignment.Center) {
    AppIcon(R.drawable.ic_check, size = 14.dp, tint = scheme.inverseOnSurface)
  }
}

@Composable
private fun paletteLabel(palette: PaletteChoice): String = stringResource(
  when (palette) {
    PaletteChoice.COUPLECARDS -> R.string.app_name
    PaletteChoice.SUNSET -> R.string.settings_palette_sunset
    PaletteChoice.LAGOON -> R.string.settings_palette_lagoon
    PaletteChoice.MEADOW -> R.string.settings_palette_meadow
    PaletteChoice.DYNAMIC -> R.string.settings_palette_dynamic
  }
)

@Composable
internal fun Sheet(title: String, onDismiss: () -> Unit, content: @Composable ColumnScope.() -> Unit) {
  val state = rememberBottomSheetState(SheetValue.Hidden, enabledValues = setOf(SheetValue.Hidden, SheetValue.Expanded))
  ModalBottomSheet(onDismissRequest = onDismiss, sheetState = state) {
    Column(Modifier.verticalScroll(rememberScrollState()).padding(start = 16.dp, end = 16.dp, bottom = 24.dp)) {
      Text(
        text = title,
        modifier = Modifier.padding(start = 8.dp, bottom = 16.dp).semantics { heading() },
        style = MaterialTheme.typography.headlineMediumEmphasized
      )
      Column(verticalArrangement = Arrangement.spacedBy(ListItemDefaults.SegmentedGap), content = content)
    }
  }
}

@Composable
private fun LanguageSheet(onDismiss: () -> Unit) {
  val current = cardLanguage()
  val scheme = MaterialTheme.colorScheme
  Sheet(stringResource(R.string.settings_language), onDismiss) {
    SUPPORTED_LOCALES.forEachIndexed { i, code ->
      SegmentedListItem(
        selected = code == current,
        onClick = {
          // The activity recreates itself with the new locale.
          AppCompatDelegate.setApplicationLocales(LocaleListCompat.forLanguageTags(code))
          onDismiss()
        },
        shapes = ListItemDefaults.segmentedShapes(i, SUPPORTED_LOCALES.size),
        leadingContent = { Flag(code) },
        trailingContent = if (code == current) ({ AppIcon(R.drawable.ic_check) }) else null,
        colors = ListItemDefaults.segmentedColors(
          containerColor = scheme.surfaceContainerHighest,
          selectedContainerColor = scheme.primaryContainer,
          selectedContentColor = scheme.onPrimaryContainer,
          selectedTrailingContentColor = scheme.onPrimaryContainer
        )
      ) { RowTitle(languageLabel(code)) }
    }
  }
}

@Composable
private fun LicensesSheet(onDismiss: () -> Unit) {
  // The only place the app shows its version, for whoever reports a problem.
  val context = LocalContext.current
  val version = remember(context) { context.appVersionName() }
  Sheet(stringResource(R.string.settings_licenses), onDismiss) {
    LICENSES.forEachIndexed { i, license ->
      val (name, terms) = license.split(": ", limit = 2)
      SegmentedListItem(
        shapes = ListItemDefaults.segmentedShapes(i, LICENSES.size),
        supportingContent = { Text(terms) },
        colors = ListItemDefaults.segmentedColors(containerColor = MaterialTheme.colorScheme.surfaceContainerHighest)
      ) { RowTitle(if (i == 0) "$name $version" else name) }
    }
  }
}

@Composable
private fun ResetDialog(synced: Boolean, onDismiss: () -> Unit, onConfirm: () -> Unit) {
  val scheme = MaterialTheme.colorScheme
  AlertDialog(
    onDismissRequest = onDismiss,
    icon = { RowIcon(R.drawable.ic_delete, danger = true) },
    title = { Text(stringResource(R.string.settings_resetData), textAlign = TextAlign.Center) },
    text = { Text(stringResource(if (synced) R.string.settings_resetData_confirm_synced else R.string.settings_resetData_confirm)) },
    confirmButton = {
      Button(
        onClick = onConfirm,
        shapes = ButtonDefaults.shapes(),
        colors = ButtonDefaults.buttonColors(containerColor = scheme.error, contentColor = scheme.onError)
      ) { Text(stringResource(R.string.settings_resetData_action)) }
    },
    dismissButton = {
      TextButton(onClick = onDismiss, shapes = ButtonDefaults.shapes()) { Text(stringResource(R.string.common_cancel)) }
    }
  )
}

@Composable
private fun languageLabel(code: String): String = stringResource(
  when (code) {
    "fr" -> R.string.settings_language_fr
    "de" -> R.string.settings_language_de
    "it" -> R.string.settings_language_it
    "es" -> R.string.settings_language_es
    else -> R.string.settings_language_en
  }
)

// The deprecated overload works on every API level and keeps the code short.
private fun Context.appVersionName(): String {
  @Suppress("DEPRECATION")
  val info = packageManager.getPackageInfo(packageName, 0)
  return info.versionName.orEmpty()
}

// The browser loads the page: the app itself has no INTERNET permission.
private fun Context.openPage(url: String) {
  val intent = Intent(Intent.ACTION_VIEW, url.toUri())
  try {
    startActivity(intent)
  } catch (_: ActivityNotFoundException) {
  }
}
