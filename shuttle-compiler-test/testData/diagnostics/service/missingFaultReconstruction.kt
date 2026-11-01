// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.annotation.ClientService
import shuttle.annotation.Fault
import shuttle.annotation.Service
import shuttle.fault.IllegalStateException

@Fault
class Failure(message: String?) : IllegalStateException(message)

@Service(id = "test.FaultService", faults = [Failure::class])
interface FaultService

@ClientService(FaultService::class)
abstract <!MISSING_FAULT_RECONSTRUCTION!>class MissingClientService<!>

@ClientService(FaultService::class)
abstract <!MISSING_FAULT_RECONSTRUCTION!>class WrongClientService<!> {

    fun failure(model: Failure): Throwable = kotlin.IllegalStateException(model.message)
}

@ClientService(FaultService::class)
abstract class ValidClientService {

    override fun failure(model: Failure, cause: Throwable?): Throwable =
        kotlin.IllegalStateException(model.message, cause)
}
