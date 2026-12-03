package pl.sebastiankuzyk.playshelf.data

import pl.sebastiankuzyk.playshelf.domain.LoadError
import pl.sebastiankuzyk.playshelf.domain.Outcome
import retrofit2.HttpException
import java.io.IOException
import java.net.ConnectException
import java.net.SocketTimeoutException
import java.net.UnknownHostException
import kotlin.coroutines.cancellation.CancellationException

fun Throwable.toLoadError(): LoadError = when (this) {
    is HttpException -> when (code()) {
        401, 403 -> LoadError.RawgRejected
        404 -> LoadError.NotFound
        429 -> LoadError.RateLimit
        else -> LoadError.Other
    }
    is UnknownHostException, is SocketTimeoutException, is ConnectException -> LoadError.Offline
    is IOException -> LoadError.Offline
    else -> LoadError.Other
}

suspend fun <T> runLoad(block: suspend () -> T): Outcome<T> {
    return try {
        Outcome.Ok(block())
    } catch (cancelled: CancellationException) {
        throw cancelled
    } catch (error: Throwable) {
        Outcome.Err(error.toLoadError())
    }
}
