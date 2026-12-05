package nl.komenzie.pms.common.security

import io.quarkus.runtime.LaunchMode
import io.quarkus.runtime.StartupEvent
import jakarta.enterprise.context.ApplicationScoped
import jakarta.enterprise.event.Observes
import org.jboss.logging.Logger

/** Refuses to start a production build with the development login, unless explicitly allowed. */
@ApplicationScoped
class DevelopmentLoginGuard(
    private val config: AuthConfig,
) {
    private val log = Logger.getLogger(DevelopmentLoginGuard::class.java)

    fun onStart(
        @Observes event: StartupEvent,
    ) {
        if (!config.devLogin().enabled()) return
        if (LaunchMode.current() == LaunchMode.NORMAL) {
            check(config.devLogin().allowInProduction()) {
                "The development login is enabled in production mode. Anyone could log in as an administrator. " +
                    "Disable pms.auth.dev-login.enabled, or also set pms.auth.dev-login.allow-in-production=true " +
                    "if this is a closed test environment."
            }
            log.warn("DEVELOPMENT LOGIN IS ENABLED IN PRODUCTION MODE: anyone who can reach PMS can log in as an administrator.")
        } else {
            log.info("Development login is enabled (${LaunchMode.current()} mode).")
        }
    }
}
