package io.github.aedev.flow

import android.app.Application
import android.content.Context
import android.util.Log
import androidx.compose.material3.ComposeMaterial3Flags
import androidx.compose.material3.ExperimentalMaterial3Api
import androidx.work.Configuration
import androidx.work.WorkManager
import coil3.ImageLoader
import coil3.PlatformContext
import coil3.SingletonImageLoader
import dagger.hilt.android.HiltAndroidApp
import io.github.aedev.flow.applock.AppLock
import io.github.aedev.flow.data.contentfilter.MembersOnlyFilter
import io.github.aedev.flow.data.contentfilter.aislist.AiListRepository
import io.github.aedev.flow.data.local.PlayerPreferences
import io.github.aedev.flow.data.local.SubscriptionRepository
import io.github.aedev.flow.data.music.MusicCache
import io.github.aedev.flow.data.profile.ActiveProfile
import io.github.aedev.flow.data.profile.PendingSlice
import io.github.aedev.flow.data.profile.PostSwitchWork
import io.github.aedev.flow.data.profile.ProfileFiles
import io.github.aedev.flow.data.profile.ProfileSlices
import io.github.aedev.flow.data.profile.ProfileWebView
import io.github.aedev.flow.data.profile.ProfileWorkReconciler
import io.github.aedev.flow.data.recommendation.FlowNeuroEngine
import io.github.aedev.flow.data.repository.YouTubePlaylistRepository
import io.github.aedev.flow.data.repository.YouTubeRepository
import io.github.aedev.flow.data.video.downloader.collection.PlaylistDownloadFollower
import io.github.aedev.flow.discord.DiscordPresenceRuntime
import io.github.aedev.flow.innertube.ChannelBrowseCache
import io.github.aedev.flow.innertube.InnerTubeBodyGate
import io.github.aedev.flow.innertube.YouTube
import io.github.aedev.flow.network.AppProxyManager
import io.github.aedev.flow.network.VpnStateMonitor
import io.github.aedev.flow.notification.AutoBackupWorker
import io.github.aedev.flow.notification.BackgroundCheckScheduler
import io.github.aedev.flow.notification.BreakReminderTimer
import io.github.aedev.flow.notification.DailyLimitGuard
import io.github.aedev.flow.notification.NotificationHelper
import io.github.aedev.flow.platform.memory.DeviceTier
import io.github.aedev.flow.platform.memory.HeapSampler
import io.github.aedev.flow.player.GlobalPlayerState
import io.github.aedev.flow.player.PlaybackShutdown
import io.github.aedev.flow.player.SleepTimerManager
import io.github.aedev.flow.player.stream.StreamClientChoice
import io.github.aedev.flow.sync2.service.LinkedCatchUp
import io.github.aedev.flow.sync2.service.LinkedForeground
import io.github.aedev.flow.sync2.service.LinkedProfiles
import io.github.aedev.flow.sync2.service.LinkedSync
import io.github.aedev.flow.sync2.service.syncAtStart
import io.github.aedev.flow.ui.screens.home.HomeFeedLanguageReset
import io.github.aedev.flow.ui.tv.diagnostics.TvCrashWatch
import io.github.aedev.flow.utils.ActivityCreationBreadcrumbs
import io.github.aedev.flow.utils.AppLanguageManager
import io.github.aedev.flow.utils.FlowCrashHandler
import io.github.aedev.flow.utils.NetworkState
import io.github.aedev.flow.utils.PerformanceDispatcher
import io.github.aedev.flow.utils.TvStartupReport
import io.github.aedev.flow.utils.cipher.PipePipeNsigDecoder
import io.github.aedev.flow.utils.contentYouTubeLocale
import io.github.aedev.flow.utils.potoken.VisitorIdentityStore
import io.github.aedev.flow.utils.potoken.WebPoTokenSession
import kotlinx.coroutines.CoroutineScope
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.ExperimentalCoroutinesApi
import kotlinx.coroutines.SupervisorJob
import kotlinx.coroutines.flow.collectLatest
import kotlinx.coroutines.flow.combine
import kotlinx.coroutines.flow.distinctUntilChanged
import kotlinx.coroutines.flow.filterNotNull
import kotlinx.coroutines.flow.first
import kotlinx.coroutines.flow.flatMapLatest
import kotlinx.coroutines.flow.flowOf
import kotlinx.coroutines.flow.map
import kotlinx.coroutines.launch
import kotlinx.coroutines.withTimeoutOrNull
import okhttp3.OkHttpClient
import java.util.Locale
import javax.inject.Inject

@HiltAndroidApp
class FlowApplication :
    Application(),
    SingletonImageLoader.Factory {
    @Inject
    lateinit var imageLoader: ImageLoader

    @Inject
    lateinit var okHttpClient: OkHttpClient

    @Inject
    lateinit var playlistRepository: YouTubePlaylistRepository

    @Inject
    lateinit var vpnStateMonitor: VpnStateMonitor

    @Inject
    lateinit var visitorIdentityStore: VisitorIdentityStore

    @Inject
    internal lateinit var homeFeedLanguageReset: HomeFeedLanguageReset

    @Inject
    lateinit var profileWorkReconciler: ProfileWorkReconciler

    @Inject
    lateinit var postSwitchWork: PostSwitchWork

    @Inject
    lateinit var profileSlices: dagger.Lazy<ProfileSlices>

    @Inject
    lateinit var linkedForeground: LinkedForeground

    @Inject
    lateinit var breakReminderTimer: BreakReminderTimer

    @Inject
    lateinit var dailyLimitGuard: DailyLimitGuard

    @Inject
    lateinit var appLock: AppLock

    @Inject
    lateinit var linkedProfiles: dagger.Lazy<LinkedProfiles>

    @Inject
    lateinit var linkedSync: dagger.Lazy<LinkedSync>

    @Inject
    lateinit var aiList: AiListRepository

    @Inject
    lateinit var membersOnlyFilter: MembersOnlyFilter

    @Inject
    lateinit var playlistDownloadFollower: PlaylistDownloadFollower

    @Inject
    lateinit var heapSampler: HeapSampler

    @Inject
    lateinit var deviceTier: DeviceTier

    @Inject
    lateinit var youTubeRepository: dagger.Lazy<YouTubeRepository>

    @Inject
    lateinit var subscriptionRepository: dagger.Lazy<SubscriptionRepository>

    override fun newImageLoader(context: PlatformContext): ImageLoader = imageLoader

    companion object {
        private const val TAG = "FlowApplication"
        lateinit var appContext: Context
            private set
    }

    /** Runs one start-up step so that its failure is recorded instead of closing the app. */
    private inline fun startInstall(
        name: String,
        step: () -> Unit,
    ) {
        try {
            step()
        } catch (e: Exception) {
            Log.e(TAG, "$name start-up step failed", e)
            TvStartupReport.mark("application:$name failed ${e.javaClass.simpleName}: ${e.message.orEmpty().take(80)}")
        }
    }

    override fun attachBaseContext(base: Context) {
        ActiveProfile.attach(base)
        super.attachBaseContext(AppLanguageManager.wrapContext(base, AppLanguageManager.resolveLanguageTag(base)))
    }

    @OptIn(ExperimentalCoroutinesApi::class, ExperimentalMaterial3Api::class)
    override fun onCreate() {
        // Before anything else in the TV build: if this process dies, its last exception is written
        // down and shown on the next launch, because a television gives us no log.
        if (BuildConfig.TV_ONLY) TvCrashWatch.install(this)
        // The TV report reads the crash this handler records, so it has to be in place before the
        // first thing below that can throw.
        FlowCrashHandler.install(this)
        if (BuildConfig.TV_ONLY) {
            TvStartupReport.attach(this)
            TvStartupReport.mark("application:onCreate")
        }
        ProfileWebView.applySuffix(this)
        super.onCreate()
        // A sheet re-anchored mid-animation (a menu that became shorter than half the window) throws
        // AnchoredDraggableUninitializedException with this on; off, M3 places it a frame later (#2065).
        ComposeMaterial3Flags.isAnchoredDraggableComponentsStrictOffsetCheckEnabled = false
        appContext = applicationContext
        // WorkManager's own start-up initializer opens its database before this method is reached,
        // where a failure is a launch that dies with nothing recorded. The TV manifest removes that
        // initializer, so it is started here instead, behind a guard: a database that will not open
        // then costs background work rather than the app.
        if (BuildConfig.TV_ONLY) {
            try {
                WorkManager.initialize(this, Configuration.Builder().build())
            } catch (e: Exception) {
                Log.e(TAG, "WorkManager could not start", e)
                TvStartupReport.mark("application:workmanager failed ${e.javaClass.simpleName}")
            }
        }
        // A television has no log, so an exception in one of these would be an app that opens and
        // closes with nothing to read. Each one records its failure and the rest still start.
        startInstall("linked foreground") { linkedForeground.install() }
        startInstall("break reminder") { breakReminderTimer.install() }
        startInstall("daily limit") { dailyLimitGuard.install() }
        startInstall("app lock") { appLock.install() }
        // Work the first frame does not wait on. A TV box starts on a slow CPU, so everything here
        // would otherwise be time between the tap and the first screen. What stays above has to be in
        // place before a screen draws: the lock that hides content, the wellbeing guards, the crash
        // handler and the decoder the player needs.
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            // Left by the InnerTube HTTP cache of older builds; nothing writes to it any more.
            cacheDir.resolve("innertube_http_cache").deleteRecursively()
            playlistDownloadFollower.install()
            heapSampler.install()
            DiscordPresenceRuntime.initialize(this@FlowApplication, okHttpClient)
            // Notifications read their toggles from memory; this keeps that copy in step.
            NotificationHelper.observeNotificationPreferences(this@FlowApplication)
        }

        val playerPreferences = PlayerPreferences(this)
        registerActivityLifecycleCallbacks(ActivityCreationBreadcrumbs())
        YouTube.limitResponsesInFlight(InnerTubeBodyGate.permitsFor(deviceTier.isSmallHeap))
        if (deviceTier.isSmallHeap) YouTube.limitChannelBrowseChars(ChannelBrowseCache.SMALL_HEAP_MAX_CHARS)

        try {
            io.github.aedev.flow.utils.cipher.CipherDeobfuscator
                .initialize(this)
            Log.d(TAG, "CipherDeobfuscator initialized")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize CipherDeobfuscator", e)
        }

        PipePipeNsigDecoder.initialize(this)

        // Initialize notification channels
        NotificationHelper.createNotificationChannels(this)
        Log.d(TAG, "Notification channels created")

        /*
        try {
            // Initialize YoutubeDL
            com.yausername.youtubedl_android.YoutubeDL.getInstance().init(this)
            Log.d(TAG, "YoutubeDL initialized")
        } catch (e: Exception) {
            Log.e(TAG, "Failed to initialize YoutubeDL", e)
        }
         */

        PendingSlice.start(ProfileFiles.noBackupRoot(this), CoroutineScope(SupervisorJob() + Dispatchers.IO)) { file ->
            profileSlices.get().applyPending(file)
        }
        LinkedCatchUp.start(CoroutineScope(SupervisorJob() + Dispatchers.IO)) {
            PendingSlice.await()
            if (syncAtStart(linkedProfiles.get().catchingUp(), linkedSync.get().lastRunUnfinished())) linkedSync.get().syncNow()
        }
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            FlowNeuroEngine.getInstance(this@FlowApplication).apply {
                aiListMatcher = aiList::currentMatcher
                hidesMembersOnly = membersOnlyFilter::current
            }
            launch { profileWorkReconciler.reconcile() }
            launch { AutoBackupWorker.keepScheduled(this@FlowApplication) }
            launch { postSwitchWork.runIfSwitched() }
            BackgroundCheckScheduler.follow(this@FlowApplication, playerPreferences, subscriptionRepository.get().getAllSubscriptions())
        }
        SleepTimerManager.attachExitCallback { PlaybackShutdown.closeApp(this) }

        val warmups = StartupWarmups(this) { repairSubscriptionAvatars(playerPreferences) }
        warmups.startWithFirstActivity()
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            playerPreferences.proxyConfig
                .distinctUntilChanged()
                .flatMapLatest { config ->
                    if (config.watchesVpn()) {
                        vpnStateMonitor.vpnActive().map { vpnActive -> config to vpnActive }
                    } else {
                        flowOf(config to false)
                    }
                }.collectLatest { (proxyConfig, vpnActive) ->
                    applyProxyConfig(proxyConfig, vpnActive)
                    warmups.onProxyApplied()
                }
        }

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            playerPreferences.meteredWifiAsMobile.distinctUntilChanged().collect(NetworkState::setMeteredWifiIsMobile)
        }
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            playerPreferences.streamClient.distinctUntilChanged().collect(StreamClientChoice::set)
        }

        YouTube.onVisitorDataChanged = visitorIdentityStore::save
        WebPoTokenSession.bindIdentityStore(visitorIdentityStore)
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            try {
                visitorIdentityStore.restore()?.let { restored ->
                    YouTube.visitorData = restored
                    Log.d(TAG, "visitorData restored")
                }
            } catch (e: Exception) {
                Log.w(TAG, "visitorData restore error: ${e.message}")
            }
            warmups.onIdentityRestored()
        }

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            AppLanguageManager.appliedLanguage.filterNotNull().collect { tag ->
                if (playerPreferences.appLanguage.first() != tag) playerPreferences.setAppLanguage(tag)
            }
        }

        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch {
            combine(
                AppLanguageManager.appliedLanguage.filterNotNull(),
                playerPreferences.contentLanguage,
                playerPreferences.trendingRegion,
            ) { appLanguage, contentLanguage, region ->
                contentYouTubeLocale(appLanguage, contentLanguage, region, AppLanguageManager.deviceLocale(this@FlowApplication))
            }.distinctUntilChanged().collectLatest { newLocale ->
                YouTube.locale = newLocale
                Log.d(TAG, "Dynamic YouTube Locale updated: gl=${newLocale.gl}, hl=${newLocale.hl}")
                homeFeedLanguageReset.onContentLanguage(newLocale.hl)
            }
        }
    }

    /** One channel page per subscription whose stored avatar cannot be shown. */
    private suspend fun repairSubscriptionAvatars(playerPreferences: PlayerPreferences) {
        try {
            val youtubeRepository = YouTubeRepository.getInstance(playerPreferences)
            val repaired =
                subscriptionRepository.get().repairVideoThumbnailSubscriptions { channelId ->
                    // Startup's own fetches hold the InnerTube connections for a while; nothing waits on this.
                    withTimeoutOrNull(20_000L) {
                        youtubeRepository.fetchChannelAvatarById(channelId)
                    }.orEmpty()
                }
            if (repaired > 0) {
                Log.i(TAG, "Repaired $repaired subscription thumbnails")
            }
        } catch (e: Exception) {
            Log.w(TAG, "Subscription thumbnail repair failed: ${e.message}")
        }
    }

    private fun applyProxyConfig(
        config: io.github.aedev.flow.network.AppProxyConfig,
        vpnActive: Boolean,
    ) {
        AppProxyManager.update(config, vpnActive)
        YouTube.proxy = AppProxyManager.currentProxy()
        YouTube.proxyAuth = AppProxyManager.currentHttpProxyAuthorizationHeader()
    }

    override fun onTerminate() {
        DiscordPresenceRuntime.shutdown()
        super.onTerminate()
        // Clean up performance dispatcher resources
        PerformanceDispatcher.shutdown()
    }

    override fun onLowMemory() {
        super.onLowMemory()
        FlowCrashHandler.recordPhase("memory", "FlowApplication.onLowMemory")
        releaseVolatileMemory()
    }

    override fun onTrimMemory(level: Int) {
        super.onTrimMemory(level)
        FlowCrashHandler.recordPhase("memory", "FlowApplication.onTrimMemory level=$level")
        if (AppMemoryTrim.releasesRefetchableCaches(level)) {
            releaseRefetchableCaches()
        }
        if (AppMemoryTrim.releasesVolatileMemory(level)) {
            releaseVolatileMemory()
        }
        if (AppMemoryTrim.releasesChannelPages(level)) YouTube.trimMemory()
    }

    private fun releaseRefetchableCaches() {
        if (::youTubeRepository.isInitialized) {
            youTubeRepository.get().trimWatchCache(keepVideoId = GlobalPlayerState.currentVideo.value?.id)
        }
        CoroutineScope(SupervisorJob() + Dispatchers.IO).launch { MusicCache.clearAll() }
    }

    private fun releaseVolatileMemory() {
        if (::playlistRepository.isInitialized) playlistRepository.trimMemory()
        if (::youTubeRepository.isInitialized) {
            val repository = youTubeRepository.get()
            repository.trimWatchCache(keepVideoId = GlobalPlayerState.currentVideo.value?.id)
            repository.trimMetadataCaches()
        }
    }
}
