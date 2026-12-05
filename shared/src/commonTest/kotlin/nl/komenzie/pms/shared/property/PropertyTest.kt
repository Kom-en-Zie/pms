package nl.komenzie.pms.shared.property

import kotlinx.datetime.LocalDate
import kotlinx.datetime.LocalDateTime
import nl.komenzie.pms.shared.api.PmsJson
import kotlin.test.Test
import kotlin.test.assertEquals
import kotlin.uuid.Uuid

class PropertyTest {
    private val space = Uuid.random()

    private fun definition(
        name: String,
        appliesToAllLists: Boolean,
        position: Double,
    ) = PropertyDefinitionDto(
        id = Uuid.random(),
        ownerSpaceId = space,
        name = name,
        type = PropertyType.TEXT,
        appliesToAllLists = appliesToAllLists,
        position = position,
    )

    @Test
    fun `lists show global properties and the optional ones they opted into`() {
        val location = definition("Locatie", appliesToAllLists = true, position = 1.0)
        val serial = definition("Serienummer", appliesToAllLists = false, position = 2.0)
        val supplier = definition("Leverancier", appliesToAllLists = false, position = 3.0)

        val shown =
            EffectiveProperties.forList(
                available = listOf(location, serial, supplier),
                listSettings = listOf(ListPropertyDto(serial.id, required = true)),
            )

        assertEquals(listOf("Locatie", "Serienummer"), shown.map { it.definition.name })
        assertEquals(true, shown.single { it.definition.id == serial.id }.required)
    }

    @Test
    fun `a list can hide a property that applies to all lists and reorder others`() {
        val location = definition("Locatie", appliesToAllLists = true, position = 1.0)
        val owner = definition("Eigenaar", appliesToAllLists = true, position = 2.0)

        val shown =
            EffectiveProperties.forList(
                available = listOf(location, owner),
                listSettings = listOf(ListPropertyDto(location.id, enabled = false), ListPropertyDto(owner.id, position = 0.5)),
            )

        assertEquals(listOf("Eigenaar"), shown.map { it.definition.name })
        assertEquals(0.5, shown.single().position)
    }

    @Test
    fun `values are stored with a type tag`() {
        val value: PropertyValue = PropertyValue.Date(LocalDate(2026, 12, 24))

        val json = PmsJson.encodeToString(PropertyValue.serializer(), value)

        assertEquals("""{"type":"DATE","date":"2026-12-24"}""", json)
        assertEquals(value, PmsJson.decodeFromString(PropertyValue.serializer(), json))
    }

    @Test
    fun `every property type has a value class with the same tag`() {
        val values: List<PropertyValue> =
            listOf(
                PropertyValue.Text("a"),
                PropertyValue.RichText("*a*"),
                PropertyValue.Number(1.5),
                PropertyValue.Checkbox(true),
                PropertyValue.Date(LocalDate(2026, 1, 1)),
                PropertyValue.DateTime(LocalDateTime(2026, 1, 1, 10, 0)),
                PropertyValue.Select(Uuid.random()),
                PropertyValue.MultiSelect(listOf(Uuid.random())),
                PropertyValue.Users(listOf(Uuid.random())),
                PropertyValue.Url("https://example.org"),
                PropertyValue.Email("someone@example.org"),
                PropertyValue.Phone("+31 6 00000000"),
                PropertyValue.Attachments(listOf(Uuid.random())),
            )

        assertEquals(PropertyType.entries.toSet(), values.map { it.propertyType }.toSet())
        for (value in values) {
            val json = PmsJson.encodeToJsonElement(PropertyValue.serializer(), value)
            assertEquals(value.propertyType.name, json.jsonObjectType())
            assertEquals(value, PmsJson.decodeFromJsonElement(PropertyValue.serializer(), json))
        }
    }

    private fun kotlinx.serialization.json.JsonElement.jsonObjectType(): String =
        (this as kotlinx.serialization.json.JsonObject)["type"].toString().trim('"')
}
