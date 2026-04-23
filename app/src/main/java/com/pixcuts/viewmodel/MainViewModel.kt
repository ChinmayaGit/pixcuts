package com.pixcuts.viewmodel

import android.app.Application
import android.graphics.Bitmap
import android.util.Log
import androidx.lifecycle.AndroidViewModel
import androidx.lifecycle.viewModelScope
import com.pixcuts.data.AppInfo
import com.pixcuts.data.AppRepository
import com.pixcuts.data.IconPackInfo
import com.pixcuts.data.IconPackParser
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.Job
import kotlinx.coroutines.flow.MutableStateFlow
import kotlinx.coroutines.flow.StateFlow
import kotlinx.coroutines.flow.asStateFlow
import kotlinx.coroutines.launch
import kotlinx.coroutines.withContext

private const val TAG = "PixcutsVM"

class MainViewModel(application: Application) : AndroidViewModel(application) {

    private val repository = AppRepository(application)
    private val parser = IconPackParser(application)

    private val _apps = MutableStateFlow<List<AppInfo>>(emptyList())
    val apps: StateFlow<List<AppInfo>> = _apps.asStateFlow()

    private val _iconPacks = MutableStateFlow<List<IconPackInfo>>(emptyList())
    val iconPacks: StateFlow<List<IconPackInfo>> = _iconPacks.asStateFlow()

    private val _selectedIconPack = MutableStateFlow<IconPackInfo?>(null)
    val selectedIconPack: StateFlow<IconPackInfo?> = _selectedIconPack.asStateFlow()

    private val _iconCache = MutableStateFlow<Map<String, Bitmap?>>(emptyMap())
    val iconCache: StateFlow<Map<String, Bitmap?>> = _iconCache.asStateFlow()

    private val _isLoading = MutableStateFlow(true)
    val isLoading: StateFlow<Boolean> = _isLoading.asStateFlow()

    private val _isLoadingIcons = MutableStateFlow(false)
    val isLoadingIcons: StateFlow<Boolean> = _isLoadingIcons.asStateFlow()

    private var iconLoadingJob: Job? = null

    init {
        Log.d(TAG, "init: ViewModel created")
        loadAppsAndPacks()
    }

    private fun loadAppsAndPacks() {
        viewModelScope.launch {
            Log.d(TAG, "loadAppsAndPacks: start")
            _isLoading.value = true
            val apps = withContext(Dispatchers.IO) { repository.getInstalledApps() }
            Log.d(TAG, "loadAppsAndPacks: apps=${apps.size}")
            val packs = withContext(Dispatchers.IO) { repository.getInstalledIconPacks() }
            Log.d(TAG, "loadAppsAndPacks: packs=${packs.size}")
            _apps.value = apps
            _iconPacks.value = packs
            _isLoading.value = false
            Log.d(TAG, "loadAppsAndPacks: done, isLoading=false")
        }
    }

    fun selectIconPack(pack: IconPackInfo?) {
        Log.d(TAG, "selectIconPack: ${pack?.label ?: "none"}")
        _selectedIconPack.value = pack
        _iconCache.value = emptyMap()
        iconLoadingJob?.cancel()
        if (pack != null) {
            iconLoadingJob = loadIconPackIcons(pack)
        }
    }

    private fun loadIconPackIcons(pack: IconPackInfo): Job {
        return viewModelScope.launch(Dispatchers.IO) {
            Log.d(TAG, "loadIconPackIcons: start — pack=${pack.label}, apps=${_apps.value.size}")
            _isLoadingIcons.value = true
            val mapping = parser.parseAppFilter(pack.packageName)
            Log.d(TAG, "loadIconPackIcons: mapping has ${mapping.size} entries")

            val cache = mutableMapOf<String, Bitmap?>()
            var matched = 0
            var missing = 0
            var failed = 0

            _apps.value.forEach { app ->
                val drawableName = mapping[app.packageName]
                if (drawableName != null) {
                    val bmp = parser.getIconBitmap(pack.packageName, drawableName)
                    cache[app.packageName] = bmp
                    if (bmp != null) matched++ else failed++
                } else {
                    cache[app.packageName] = null
                    missing++
                }
            }

            Log.d(TAG, "loadIconPackIcons: done — matched=$matched missing=$missing failed=$failed")
            _iconCache.value = cache
            _isLoadingIcons.value = false
        }
    }
}
