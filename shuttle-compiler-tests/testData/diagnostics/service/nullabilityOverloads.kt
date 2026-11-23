// RUN_PIPELINE_TILL: FRONTEND

package test

import shuttle.annotation.Service

// Overloads differing only by nullability erase alike on the JVM. A nullable primitive is boxed,
// so it differs from its primitive.
interface Parameters {

    fun bindString(index: Int, value: String)

    <!NULLABILITY_OVERLOAD!>fun bindString(index: Int, value: String?)<!>

    fun bindInt(index: Int, value: Int)

    fun bindInt(index: Int, value: Int?)

    <!NULLABILITY_OVERLOAD!>fun bindText(value: String)<!>
}

@Service(id = "test.ParametersService", handles = [Parameters::class])
interface ParametersService {

    fun Parameters.bindBytes(index: Int, value: ByteArray)

    <!NULLABILITY_OVERLOAD!>fun Parameters.bindBytes(index: Int, value: ByteArray?)<!>

    // A marker member and an extension on its marker are both server functions.
    fun Parameters.bindText(value: String?)
}
