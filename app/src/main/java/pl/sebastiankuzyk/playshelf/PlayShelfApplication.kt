package pl.sebastiankuzyk.playshelf

import android.app.Application
import androidx.work.Constraints
import androidx.work.ExistingPeriodicWorkPolicy
import androidx.work.ExistingWorkPolicy
import androidx.work.NetworkType
import androidx.work.OneTimeWorkRequestBuilder
import androidx.work.PeriodicWorkRequestBuilder
import androidx.work.WorkManager
import pl.sebastiankuzyk.playshelf.data.PriceAlertWorker
import pl.sebastiankuzyk.playshelf.data.auth.AuthRepository
import pl.sebastiankuzyk.playshelf.data.local.PlayShelfDatabase
import pl.sebastiankuzyk.playshelf.data.remote.HowLongToBeat
import pl.sebastiankuzyk.playshelf.data.remote.Network
import pl.sebastiankuzyk.playshelf.data.repository.AlertRepository
import pl.sebastiankuzyk.playshelf.data.repository.CustomListRepository
import pl.sebastiankuzyk.playshelf.data.repository.DealRepository
import pl.sebastiankuzyk.playshelf.data.repository.FriendRepository
import pl.sebastiankuzyk.playshelf.data.repository.GameRepository
import pl.sebastiankuzyk.playshelf.data.repository.LibraryRepository
import pl.sebastiankuzyk.playshelf.data.repository.MediaRepository
import pl.sebastiankuzyk.playshelf.data.repository.RateRepository
import pl.sebastiankuzyk.playshelf.data.repository.ShelfBackupRepository
import pl.sebastiankuzyk.playshelf.data.repository.SteamImportRepository
import pl.sebastiankuzyk.playshelf.data.repository.TimeRepository
import pl.sebastiankuzyk.playshelf.data.repository.TierRepository
import java.util.concurrent.TimeUnit

class PlayShelfApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
        val request = PeriodicWorkRequestBuilder<PriceAlertWorker>(12, TimeUnit.HOURS)
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(this).enqueueUniquePeriodicWork(
            "price-alerts",
            ExistingPeriodicWorkPolicy.UPDATE,
            request
        )
    }
}

class AppContainer(private val application: Application) {
    private val database = PlayShelfDatabase.create(application)
    private val http = Network.client(application)

    val auth = AuthRepository(database.userDao(), application)
    val games = GameRepository(Network.steam(http))
    val library = LibraryRepository(database.libraryDao())
    val tiers = TierRepository(database.tierDao())
    val customLists = CustomListRepository(database.customListDao())
    val media = MediaRepository(database.mediaDao())
    val friends = FriendRepository(database.userDao(), database.followDao())
    val deals = DealRepository(Network.cheapShark(http), database.priceDao())
    val rates = RateRepository(Network.nbp(http))
    val times = TimeRepository(database.timeDao(), HowLongToBeat(application))
    val alerts = AlertRepository(database.alertDao())
    val backup = ShelfBackupRepository(
        database.userDao(),
        database.libraryDao(),
        database.customListDao(),
        database.tierDao(),
        database.followDao(),
        database.alertDao()
    )
    val steamImport = SteamImportRepository(library)

    fun checkPricesSoon() {
        val once = OneTimeWorkRequestBuilder<PriceAlertWorker>()
            .setConstraints(Constraints.Builder().setRequiredNetworkType(NetworkType.CONNECTED).build())
            .build()
        WorkManager.getInstance(application).enqueueUniqueWork(
            "price-alerts-now",
            ExistingWorkPolicy.REPLACE,
            once
        )
    }
}
