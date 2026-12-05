package nl.komenzie.pms.common.security

import io.smallrye.config.ConfigMapping
import io.smallrye.config.WithDefault
import java.time.Duration
import java.util.Optional

@ConfigMapping(prefix = "pms.auth")
interface AuthConfig {
    fun session(): Session

    fun devLogin(): DevLogin

    fun planningCenter(): PlanningCenter

    interface Session {
        @WithDefault("pms_session")
        fun cookieName(): String

        @WithDefault("P30D")
        fun lifetime(): Duration

        /** The cookie's `Secure` flag. Only plain-http development turns it off. */
        @WithDefault("true")
        fun secureCookie(): Boolean
    }

    interface DevLogin {
        /** Offer "log in as developer-admin". On in dev and test mode only. */
        @WithDefault("false")
        fun enabled(): Boolean

        /** Second key needed to enable the development login in production mode. */
        @WithDefault("false")
        fun allowInProduction(): Boolean
    }

    interface PlanningCenter {
        @WithDefault("false")
        fun enabled(): Boolean

        /** Only people in this Planning Center organisation may log in (id token claim `organization_id`). */
        fun organizationId(): Optional<String>

        /** Planning Center person ids that become PMS administrators when they log in (bootstrap). */
        fun adminPersonIds(): Optional<List<String>>

        @WithDefault("https://api.planningcenteronline.com")
        fun apiUrl(): String
    }
}
