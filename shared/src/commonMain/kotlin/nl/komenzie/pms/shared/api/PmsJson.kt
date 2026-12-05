package nl.komenzie.pms.shared.api

import kotlinx.serialization.json.Json

/**
 * The JSON configuration used on both sides of the wire (REST bodies, WebSocket messages and
 * JSON columns). The backend's REST layer is configured to match in `application.properties`.
 */
val PmsJson: Json =
    Json {
        // Old clients must keep working when the server adds fields (additive API changes only).
        ignoreUnknownKeys = true
        encodeDefaults = true
        // Sealed hierarchies (PropertyValue, live messages) are tagged with "type".
        classDiscriminator = "type"
    }
