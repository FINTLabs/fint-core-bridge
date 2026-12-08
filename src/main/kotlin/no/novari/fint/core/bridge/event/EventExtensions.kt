package no.novari.fint.core.bridge.event

import no.fint.event.model.Event

/** Sets the org and client of the event from the request headers, as Core 1 does. */
fun Event<*>.withCaller(
    orgId: String,
    client: String,
    source: String?,
) = apply {
    this.orgId = orgId
    this.client = if (source.isNullOrBlank()) client else "$client $source"
}

/** Tells if the action is a GET_ALL action, for example GET_ALL_ELEV */
fun Event<*>.isGetAll(): Boolean = action?.startsWith("GET_ALL_") == true

/** Gets the resource name from the action, for example GET_ALL_ELEV -> elev */
fun Event<*>.resourceName(): String? = action.split("_").lastOrNull()?.lowercase()
