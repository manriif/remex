// RUN_PIPELINE_TILL: FRONTEND

package test

import remex.client.service.ClientServiceRegistrar
import remex.server.adapter.ResultWriter

// The API reserved for generated code needs an explicit opt-in.
fun register(registrar: <!OPT_IN_USAGE_ERROR!>ClientServiceRegistrar<!>) {}

fun write(results: <!OPT_IN_USAGE_ERROR!>ResultWriter<!>) {}
