// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.annotation.ClientService
import shuttle.annotation.Fault
import shuttle.annotation.Service
import shuttle.model.ThrowableModel

@Service(id = "test.FaultService", faults = [Fault("failure", ThrowableModel::class)])
interface FaultService

@ClientService(FaultService::class)
abstract <!MISSING_FAULT_RECONSTRUCTION!>class MissingClientService<!>

@ClientService(FaultService::class)
abstract <!MISSING_FAULT_RECONSTRUCTION!>class WrongClientService<!> {

    fun failure(model: ThrowableModel): Throwable = IllegalStateException(model.message)
}

@ClientService(FaultService::class)
abstract class ValidClientService {

    fun failure(model: ThrowableModel, cause: Throwable?): Throwable = IllegalStateException(model.message, cause)
}
