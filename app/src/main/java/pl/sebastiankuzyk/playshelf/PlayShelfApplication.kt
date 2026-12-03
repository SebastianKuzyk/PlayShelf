package pl.sebastiankuzyk.playshelf

import android.app.Application
import pl.sebastiankuzyk.playshelf.data.auth.AuthRepository
import pl.sebastiankuzyk.playshelf.data.local.PlayShelfDatabase
import pl.sebastiankuzyk.playshelf.data.remote.Network
import pl.sebastiankuzyk.playshelf.data.repository.CustomListRepository
import pl.sebastiankuzyk.playshelf.data.repository.DealRepository
import pl.sebastiankuzyk.playshelf.data.repository.FriendRepository
import pl.sebastiankuzyk.playshelf.data.repository.GameRepository
import pl.sebastiankuzyk.playshelf.data.repository.LibraryRepository
import pl.sebastiankuzyk.playshelf.data.repository.MediaRepository
import pl.sebastiankuzyk.playshelf.data.repository.TierRepository

class PlayShelfApplication : Application() {
    lateinit var container: AppContainer
        private set

    override fun onCreate() {
        super.onCreate()
        container = AppContainer(this)
    }
}

class AppContainer(application: Application) {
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
}
