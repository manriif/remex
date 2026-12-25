package test

import remex.annotation.ServerService
import remex.annotation.Service

@Service(id = "test.AsHandleService")
interface AsHandleService {

    fun asHandle(value: Int): Int
}

// A function of the service may be named like the helper that Remex generates for a bound
// resource. The server service implements it like any other.
@ServerService(AsHandleService::class)
class AsHandleServerService {

    override fun asHandle(value: Int): Int = value
}
