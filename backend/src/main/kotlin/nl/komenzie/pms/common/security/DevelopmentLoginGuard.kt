package nl.komenzie.pms.common.security

import io.quarkus.runtime.LaunchMode
import io.quarkus.runtime.StartupEvent
import jakarta.enterprise.context.ApplicationScoped
import jakarta.enterprise.event.Observes
import org.jboss.logging.Logger

/** Refuses to start a production build with the development login: there is no way to allow it. */
@ApplicationScoped
class DevelopmentLoginGuard(
    private val config: AuthConfig,
) {
    private val log = Logger.getLogger(DevelopmentLoginGuard::class.java)

    fun onStart(
        @Observes event: StartupEvent,
    ) {
        if (!config.devLogin().enabled()) return
        check(LaunchMode.current() != LaunchMode.NORMAL) {
            "The development login is switched on in production mode, where anyone could log in as an administrator. " +
                "Remove pms.auth.dev-login.enabled (PMS_AUTH_DEV_LOGIN_ENABLED)."
        }
        log.info("Development login is enabled (${LaunchMode.current()} mode).")
    }
}
