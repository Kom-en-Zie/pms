package nl.komenzie.pms.live

import io.quarkus.websockets.next.HttpUpgradeCheck
import io.quarkus.websockets.next.WebSocket
import io.smallrye.mutiny.Uni
import jakarta.enterprise.context.ApplicationScoped
import java.net.URI

/**
 * Rejects WebSocket upgrades from other origins (cross-site WebSocket hijacking). The SameSite
 * session cookie already prevents this in browsers; this is a second line of defence.
 */
@ApplicationScoped
class SameOriginUpgradeCheck : HttpUpgradeCheck {
    override fun perform(context: HttpUpgradeCheck.HttpUpgradeContext): Uni<HttpUpgradeCheck.CheckResult> {
        val origin = context.httpRequest().getHeader("Origin") ?: return HttpUpgradeCheck.CheckResult.permitUpgrade()
        val host = context.httpRequest().getHeader("Host")
        val originAuthority = runCatching { URI(origin).authority }.getOrNull()
        return if (originAuthority != null && originAuthority.equals(host, ignoreCase = true)) {
            HttpUpgradeCheck.CheckResult.permitUpgrade()
        } else {
            HttpUpgradeCheck.CheckResult.rejectUpgrade(403)
        }
    }
}
