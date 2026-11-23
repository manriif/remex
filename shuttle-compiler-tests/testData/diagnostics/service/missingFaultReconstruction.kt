// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.annotation.ClientService
import shuttle.annotation.Fault
import shuttle.annotation.Service
import shuttle.stdlib.IllegalStateException

@Fault
class Failure(message: String?) : IllegalStateException(message)

@Service(id = "test.FaultService", faults = [Failure::class])
interface FaultService

// A client service is concrete, so Kotlin reports a missing direction.
@ClientService(FaultService::class)
<!ABSTRACT_MEMBER_NOT_IMPLEMENTED!>class MissingClientService<!>

@ClientService(FaultService::class)
<!ABSTRACT_MEMBER_NOT_IMPLEMENTED!>class WrongClientService<!> {

    override fun failure(throwable: Throwable): Failure? = null

    fun failure(model: Failure): Throwable = kotlin.IllegalStateException(model.message)
}

@ClientService(FaultService::class)
<!ABSTRACT_MEMBER_NOT_IMPLEMENTED!>class UnmatchedClientService<!> {

    override fun failure(model: Failure, cause: Throwable?): Throwable =
        kotlin.IllegalStateException(model.message, cause)
}

@ClientService(FaultService::class)
class ValidClientService {

    override fun failure(throwable: Throwable): Failure? = null

    override fun failure(model: Failure, cause: Throwable?): Throwable =
        kotlin.IllegalStateException(model.message, cause)
}

// Both directions written once, for the client and the server.
interface SharedFaults : FaultService.Faults {

    override fun failure(throwable: Throwable): Failure? =
        (throwable as? kotlin.IllegalStateException)?.let { Failure(it.message) }

    override fun failure(model: Failure, cause: Throwable?): Throwable =
        kotlin.IllegalStateException(model.message, cause)
}

@ClientService(FaultService::class)
class SharedClientService : SharedFaults
