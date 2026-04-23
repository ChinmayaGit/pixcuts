package com.pixcuts.ui

import android.graphics.Bitmap
import android.util.Log
import androidx.compose.foundation.Image
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.PaddingValues
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.LazyListState
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.lazy.rememberLazyListState
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.items
import androidx.compose.foundation.lazy.grid.rememberLazyGridState
import androidx.compose.foundation.selection.selectable
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material.icons.Icons
import androidx.compose.material.icons.filled.Check
import androidx.compose.material.icons.filled.ColorLens
import androidx.compose.material.icons.filled.KeyboardArrowRight
import androidx.compose.material.icons.filled.Link
import androidx.compose.material.icons.filled.Widgets
import androidx.compose.material.icons.outlined.ScreenRotation
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.compose.material3.Icon
import androidx.compose.material3.IconButton
import androidx.compose.material3.LinearProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.ModalBottomSheet
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.RadioButton
import androidx.compose.material3.TopAppBar
import androidx.compose.material3.TopAppBarDefaults
import androidx.compose.material3.rememberModalBottomSheetState
import androidx.compose.runtime.Composable
import androidx.compose.runtime.DisposableEffect
import androidx.compose.runtime.LaunchedEffect
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.runtime.snapshotFlow
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.asImageBitmap
import androidx.compose.ui.layout.ContentScale
import androidx.compose.ui.platform.LocalContext
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.text.style.TextOverflow
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import androidx.lifecycle.viewmodel.compose.viewModel
import com.pixcuts.data.AppInfo
import com.pixcuts.data.IconPackInfo
import com.pixcuts.shortcut.ShortcutCreator
import com.pixcuts.viewmodel.MainViewModel
import kotlinx.coroutines.flow.distinctUntilChanged

private const val LOG_TAG = "PixcutsUI"

private enum class AddToHomeMode { Shortcut, Widget }

@OptIn(ExperimentalMaterial3Api::class)
@Composable
fun MainScreen(vm: MainViewModel = viewModel()) {
    val context = LocalContext.current
    val apps by vm.apps.collectAsStateWithLifecycle()
    val iconPacks by vm.iconPacks.collectAsStateWithLifecycle()
    val selectedPack by vm.selectedIconPack.collectAsStateWithLifecycle()
    val iconCache by vm.iconCache.collectAsStateWithLifecycle()
    val isLoading by vm.isLoading.collectAsStateWithLifecycle()
    val isLoadingIcons by vm.isLoadingIcons.collectAsStateWithLifecycle()

    var showPackSheet by remember { mutableStateOf(false) }
    var addToHomeMode by remember { mutableStateOf(AddToHomeMode.Shortcut) }
    var recentlyAdded by remember { mutableStateOf(setOf<String>()) }

    val appGridState = rememberLazyGridState()
    LaunchedEffect(appGridState) {
        snapshotFlow {
            val li = appGridState.layoutInfo
            li.visibleItemsInfo.firstOrNull()?.index to
                li.visibleItemsInfo.lastOrNull()?.index
        }
            .distinctUntilChanged()
            .collect { (first, last) ->
                Log.d(
                    LOG_TAG,
                    "app grid visible indices $first..$last " +
                        "(items=${appGridState.layoutInfo.totalItemsCount} " +
                        "scrolling=${appGridState.isScrollInProgress})"
                )
            }
    }

    Scaffold(
        topBar = {
            TopAppBar(
                title = { Text("Pixcuts") },
                actions = {
                    IconButton(onClick = { showPackSheet = true }) {
                        Icon(Icons.Default.ColorLens, contentDescription = "Select Icon Pack")
                    }
                },
                colors = TopAppBarDefaults.topAppBarColors(
                    containerColor = MaterialTheme.colorScheme.background
                )
            )
        }
    ) { padding ->
        Column(
            modifier = Modifier
                .fillMaxSize()
                .padding(padding)
        ) {
            IconPackBanner(
                selectedPack = selectedPack,
                matchedCount = iconCache.values.count { it != null },
                totalCount = iconCache.size,
                isLoadingIcons = isLoadingIcons,
                onSelectClick = { showPackSheet = true }
            )

            AddToHomeModeRow(
                mode = addToHomeMode,
                onModeChange = { addToHomeMode = it }
            )

            if (isLoadingIcons) {
                LinearProgressIndicator(modifier = Modifier.fillMaxWidth())
            }

            if (isLoading) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Column(horizontalAlignment = Alignment.CenterHorizontally) {
                        CircularProgressIndicator()
                        Spacer(Modifier.height(12.dp))
                        Text("Loading apps…", style = MaterialTheme.typography.bodyMedium)
                    }
                }
            } else if (apps.isEmpty()) {
                Box(modifier = Modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                    Text("No apps found")
                }
            } else {
                LazyVerticalGrid(
                    state = appGridState,
                    columns = GridCells.Adaptive(minSize = 76.dp),
                    contentPadding = PaddingValues(12.dp),
                    horizontalArrangement = Arrangement.spacedBy(4.dp),
                    verticalArrangement = Arrangement.spacedBy(4.dp),
                    modifier = Modifier
                        .weight(1f)
                        .fillMaxWidth()
                ) {
                    items(apps, key = { it.packageName }) { app ->
                        val icon = iconCache[app.packageName] ?: app.defaultIcon
                        AppGridItem(
                            app = app,
                            icon = icon,
                            hasPackIcon = iconCache[app.packageName] != null,
                            wasAdded = app.packageName in recentlyAdded,
                            onClick = {
                                when (addToHomeMode) {
                                    AddToHomeMode.Shortcut ->
                                        ShortcutCreator.createShortcut(context, app, icon)
                                    AddToHomeMode.Widget ->
                                        ShortcutCreator.createWidget(context, app, icon)
                                }
                                recentlyAdded = recentlyAdded + app.packageName
                            }
                        )
                    }
                }
            }
        }
    }

    if (showPackSheet) {
        val sheetState = rememberModalBottomSheetState(skipPartiallyExpanded = true)
        val packListState = rememberLazyListState()
        LaunchedEffect(packListState) {
            snapshotFlow {
                val li = packListState.layoutInfo
                li.visibleItemsInfo.firstOrNull()?.index to
                    li.visibleItemsInfo.lastOrNull()?.index
            }
                .distinctUntilChanged()
                .collect { (first, last) ->
                    Log.d(
                        LOG_TAG,
                        "icon pack list visible $first..$last " +
                            "(items=${packListState.layoutInfo.totalItemsCount})"
                    )
                }
        }
        ModalBottomSheet(
            onDismissRequest = { showPackSheet = false },
            sheetState = sheetState
        ) {
            IconPackSheet(
                listState = packListState,
                iconPacks = iconPacks,
                selectedPack = selectedPack,
                onPackSelected = { pack ->
                    vm.selectIconPack(pack)
                    showPackSheet = false
                }
            )
        }
    }
}

@Composable
private fun AddToHomeModeRow(
    mode: AddToHomeMode,
    onModeChange: (AddToHomeMode) -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 4.dp),
        shape = RoundedCornerShape(12.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        tonalElevation = 1.dp
    ) {
        Column(
            modifier = Modifier
                .fillMaxWidth()
                .padding(horizontal = 12.dp, vertical = 8.dp)
        ) {
            Text(
                "Add to home as",
                style = MaterialTheme.typography.labelLarge,
                color = MaterialTheme.colorScheme.onSurfaceVariant
            )
            Spacer(Modifier.height(4.dp))
            Row(
                modifier = Modifier.fillMaxWidth(),
                horizontalArrangement = Arrangement.SpaceEvenly,
                verticalAlignment = Alignment.CenterVertically
            ) {
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier
                        .selectable(
                            selected = mode == AddToHomeMode.Shortcut,
                            onClick = { onModeChange(AddToHomeMode.Shortcut) },
                            role = Role.RadioButton
                        )
                        .padding(vertical = 4.dp, horizontal = 8.dp)
                ) {
                    RadioButton(
                        selected = mode == AddToHomeMode.Shortcut,
                        onClick = null
                    )
                    Icon(
                        Icons.Default.Link,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Text("Shortcut", style = MaterialTheme.typography.bodyMedium)
                }
                Row(
                    verticalAlignment = Alignment.CenterVertically,
                    horizontalArrangement = Arrangement.spacedBy(2.dp),
                    modifier = Modifier
                        .selectable(
                            selected = mode == AddToHomeMode.Widget,
                            onClick = { onModeChange(AddToHomeMode.Widget) },
                            role = Role.RadioButton
                        )
                        .padding(vertical = 4.dp, horizontal = 8.dp)
                ) {
                    RadioButton(
                        selected = mode == AddToHomeMode.Widget,
                        onClick = null
                    )
                    Icon(
                        Icons.Default.Widgets,
                        contentDescription = null,
                        modifier = Modifier.size(18.dp)
                    )
                    Text("Widget", style = MaterialTheme.typography.bodyMedium)
                }
            }
        }
    }
}

@Composable
private fun IconPackBanner(
    selectedPack: IconPackInfo?,
    matchedCount: Int,
    totalCount: Int,
    isLoadingIcons: Boolean,
    onSelectClick: () -> Unit
) {
    Surface(
        modifier = Modifier
            .fillMaxWidth()
            .padding(horizontal = 16.dp, vertical = 8.dp),
        shape = RoundedCornerShape(14.dp),
        color = MaterialTheme.colorScheme.surfaceVariant,
        tonalElevation = 2.dp
    ) {
        Row(
            modifier = Modifier
                .clickable(onClick = onSelectClick)
                .padding(horizontal = 16.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            if (selectedPack != null) {
                Image(
                    bitmap = selectedPack.icon.asImageBitmap(),
                    contentDescription = null,
                    modifier = Modifier
                        .size(40.dp)
                        .clip(CircleShape)
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text(selectedPack.label, style = MaterialTheme.typography.titleSmall)
                    if (!isLoadingIcons && totalCount > 0) {
                        Text(
                            "$matchedCount / $totalCount icons matched",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    } else if (isLoadingIcons) {
                        Text(
                            "Matching icons…",
                            style = MaterialTheme.typography.bodySmall,
                            color = MaterialTheme.colorScheme.onSurfaceVariant
                        )
                    }
                }
            } else {
                Icon(
                    Icons.Default.ColorLens,
                    contentDescription = null,
                    modifier = Modifier.size(40.dp),
                    tint = MaterialTheme.colorScheme.onSurfaceVariant
                )
                Spacer(Modifier.width(12.dp))
                Column(modifier = Modifier.weight(1f)) {
                    Text("No icon pack selected", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Tap to choose an icon pack",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                }
            }
            Icon(
                Icons.Default.KeyboardArrowRight,
                contentDescription = "Change",
                tint = MaterialTheme.colorScheme.onSurfaceVariant
            )
        }
    }
}

@Composable
private fun AppGridItem(
    app: AppInfo,
    icon: Bitmap,
    hasPackIcon: Boolean,
    wasAdded: Boolean,
    onClick: () -> Unit
) {
    DisposableEffect(app.packageName, icon) {
        if (icon.isRecycled) {
            Log.e(LOG_TAG, "AppGridItem: RECYCLED bitmap for ${app.packageName} / ${app.label}")
        } else if (Log.isLoggable(LOG_TAG, Log.VERBOSE)) {
            Log.v(
                LOG_TAG,
                "AppGridItem: in composition ${app.packageName} w=${icon.width} h=${icon.height}"
            )
        }
        onDispose {
            if (Log.isLoggable(LOG_TAG, Log.VERBOSE)) {
                Log.v(LOG_TAG, "AppGridItem: disposed (off-screen) ${app.packageName}")
            }
        }
    }

    Column(
        modifier = Modifier
            .clip(RoundedCornerShape(12.dp))
            .clickable(onClick = onClick)
            .padding(vertical = 8.dp, horizontal = 4.dp),
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(4.dp)
    ) {
        Box {
            Image(
                bitmap = icon.asImageBitmap(),
                contentDescription = app.label,
                modifier = Modifier
                    .size(52.dp)
                    .clip(RoundedCornerShape(12.dp)),
                contentScale = ContentScale.Fit
            )
            if (wasAdded) {
                Box(
                    modifier = Modifier
                        .size(16.dp)
                        .align(Alignment.BottomEnd)
                        .background(MaterialTheme.colorScheme.primary, CircleShape)
                        .border(1.5.dp, MaterialTheme.colorScheme.background, CircleShape),
                    contentAlignment = Alignment.Center
                ) {
                    Icon(
                        Icons.Default.Check,
                        contentDescription = null,
                        modifier = Modifier.size(10.dp),
                        tint = MaterialTheme.colorScheme.onPrimary
                    )
                }
            } else if (hasPackIcon) {
                Box(
                    modifier = Modifier
                        .size(10.dp)
                        .align(Alignment.BottomEnd)
                        .background(MaterialTheme.colorScheme.tertiary, CircleShape)
                        .border(1.dp, MaterialTheme.colorScheme.background, CircleShape)
                )
            }
        }
        Text(
            text = app.label,
            style = MaterialTheme.typography.labelSmall,
            textAlign = TextAlign.Center,
            maxLines = 1,
            overflow = TextOverflow.Ellipsis,
            fontSize = 9.sp,
            lineHeight = 12.sp
        )
    }
}

@Composable
private fun IconPackSheet(
    listState: LazyListState,
    iconPacks: List<IconPackInfo>,
    selectedPack: IconPackInfo?,
    onPackSelected: (IconPackInfo?) -> Unit
) {
    Column(modifier = Modifier.padding(bottom = 40.dp)) {
        Text(
            "Select Icon Pack",
            style = MaterialTheme.typography.titleLarge,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 8.dp)
        )
        Text(
            "Choose Shortcut or Widget on the main screen, then tap an app to add it.",
            style = MaterialTheme.typography.bodySmall,
            color = MaterialTheme.colorScheme.onSurfaceVariant,
            modifier = Modifier.padding(horizontal = 20.dp, vertical = 4.dp)
        )
        Spacer(Modifier.height(8.dp))

        Row(
            modifier = Modifier
                .fillMaxWidth()
                .clickable { onPackSelected(null) }
                .padding(horizontal = 20.dp, vertical = 12.dp),
            verticalAlignment = Alignment.CenterVertically
        ) {
            Box(
                modifier = Modifier
                    .size(44.dp)
                    .clip(CircleShape)
                    .background(MaterialTheme.colorScheme.surfaceVariant),
                contentAlignment = Alignment.Center
            ) {
                Icon(Icons.Default.ColorLens, contentDescription = null, modifier = Modifier.size(24.dp))
            }
            Spacer(Modifier.width(16.dp))
            Text("Default icons", modifier = Modifier.weight(1f))
            if (selectedPack == null) {
                Icon(Icons.Default.Check, contentDescription = null, tint = MaterialTheme.colorScheme.primary)
            }
        }

        if (iconPacks.isEmpty()) {
            Box(
                modifier = Modifier
                    .fillMaxWidth()
                    .padding(vertical = 32.dp),
                contentAlignment = Alignment.Center
            ) {
                Column(horizontalAlignment = Alignment.CenterHorizontally) {
                    Icon(
                        Icons.Outlined.ScreenRotation,
                        contentDescription = null,
                        modifier = Modifier.size(48.dp),
                        tint = MaterialTheme.colorScheme.onSurfaceVariant
                    )
                    Spacer(Modifier.height(8.dp))
                    Text("No icon packs found", style = MaterialTheme.typography.titleSmall)
                    Text(
                        "Install an icon pack from the Play Store\n(e.g. Whicons, Pixel Icon Pack, Delta)",
                        style = MaterialTheme.typography.bodySmall,
                        color = MaterialTheme.colorScheme.onSurfaceVariant,
                        textAlign = TextAlign.Center,
                        modifier = Modifier.padding(top = 4.dp, start = 32.dp, end = 32.dp)
                    )
                }
            }
        } else {
            LazyColumn(state = listState) {
                items(iconPacks, key = { it.packageName }) { pack ->
                    Row(
                        modifier = Modifier
                            .fillMaxWidth()
                            .clickable { onPackSelected(pack) }
                            .padding(horizontal = 20.dp, vertical = 10.dp),
                        verticalAlignment = Alignment.CenterVertically
                    ) {
                        Image(
                            bitmap = pack.icon.asImageBitmap(),
                            contentDescription = null,
                            modifier = Modifier
                                .size(44.dp)
                                .clip(CircleShape)
                        )
                        Spacer(Modifier.width(16.dp))
                        Text(pack.label, modifier = Modifier.weight(1f))
                        if (selectedPack?.packageName == pack.packageName) {
                            Icon(
                                Icons.Default.Check,
                                contentDescription = null,
                                tint = MaterialTheme.colorScheme.primary
                            )
                        }
                    }
                }
            }
        }
    }
}
