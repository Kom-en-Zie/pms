package nl.komenzie.pms.shared.access

import nl.komenzie.pms.shared.access.PermissionLevel.COMMENT
import nl.komenzie.pms.shared.access.PermissionLevel.EDIT
import nl.komenzie.pms.shared.access.PermissionLevel.MANAGE
import nl.komenzie.pms.shared.access.PermissionLevel.VIEW
import nl.komenzie.pms.shared.space.SpaceNode
import nl.komenzie.pms.shared.space.SpaceTree
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.test.assertFalse
import kotlin.test.assertNull
import kotlin.test.assertTrue
import kotlin.uuid.Uuid

class AccessResolverTest {
    private val global = Uuid.random()
    private val media = Uuid.random()
    private val streaming = Uuid.random()
    private val audio = Uuid.random()
    private val tree =
        SpaceTree(
            listOf(SpaceNode(global, null), SpaceNode(media, global), SpaceNode(streaming, media), SpaceNode(audio, global)),
        )

    private val anna = Uuid.random()
    private val cameraTeam = Uuid.random()
    private val annaSubject = AccessSubject(anna, groupIds = setOf(cameraTeam), isAdmin = false)
    private val stranger = AccessSubject(Uuid.random(), groupIds = emptySet(), isAdmin = false)

    @Test
    fun `levels are inherited by sub-spaces`() {
        val resolver = AccessResolver(tree, listOf(Grant(media, Principal.Group(cameraTeam), EDIT)))

        assertEquals(EDIT, resolver.levelIn(media, annaSubject))
        assertEquals(EDIT, resolver.levelIn(streaming, annaSubject))
        assertNull(resolver.levelIn(audio, annaSubject))
        assertNull(resolver.levelIn(global, annaSubject))
    }

    @Test
    fun `a sub-space can raise a level but never lower it`() {
        val resolver =
            AccessResolver(
                tree,
                listOf(
                    Grant(media, Principal.User(anna), EDIT),
                    Grant(streaming, Principal.User(anna), VIEW),
                    Grant(streaming, Principal.Group(cameraTeam), MANAGE),
                ),
            )

        assertEquals(EDIT, resolver.levelIn(media, annaSubject))
        assertEquals(MANAGE, resolver.levelIn(streaming, annaSubject))
    }

    @Test
    fun `grants on the global space apply everywhere`() {
        val resolver = AccessResolver(tree, listOf(Grant(global, Principal.AllUsers, VIEW)))

        assertEquals(VIEW, resolver.levelIn(streaming, stranger))
        assertEquals(VIEW, resolver.levelIn(audio, stranger))
    }

    @Test
    fun `the highest matching grant wins`() {
        val resolver =
            AccessResolver(
                tree,
                listOf(
                    Grant(media, Principal.AllUsers, VIEW),
                    Grant(media, Principal.Group(cameraTeam), COMMENT),
                ),
            )

        assertEquals(COMMENT, resolver.levelIn(media, annaSubject))
        assertEquals(VIEW, resolver.levelIn(media, stranger))
    }

    @Test
    fun `administrators manage everything`() {
        val admin = AccessSubject(Uuid.random(), emptySet(), isAdmin = true)
        val resolver = AccessResolver(tree, emptyList())

        assertEquals(MANAGE, resolver.levelIn(streaming, admin))
        assertEquals(4, resolver.levels(admin).size)
    }

    @Test
    fun `levels for all spaces match levels per space`() {
        val resolver =
            AccessResolver(
                tree,
                listOf(Grant(global, Principal.AllUsers, VIEW), Grant(streaming, Principal.User(anna), EDIT)),
            )

        val all = resolver.levels(annaSubject)
        for (space in tree.topDown()) {
            assertEquals(resolver.levelIn(space, annaSubject), all[space])
        }
        assertTrue(resolver.can(streaming, annaSubject, COMMENT))
        assertFalse(resolver.can(media, annaSubject, COMMENT))
    }
}
