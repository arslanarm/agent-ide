package kz.plony.utils

import kotlinx.serialization.ExperimentalSerializationApi
import kotlinx.serialization.descriptors.*
import kotlinx.serialization.json.*
import kotlinx.serialization.serializer
import kotlin.reflect.KClass


fun KClass<*>.singleExample(json: Json = Json): JsonElement {
    val serializer = json.serializersModule.serializer(this.java)
    return serializer.descriptor.singleExample()
}

@OptIn(ExperimentalSerializationApi::class)
private fun SerialDescriptor.singleExample(): JsonElement = when (kind) {
    PolymorphicKind.OPEN -> JsonObject(mapOf("type" to JsonPrimitive("string")))
    PolymorphicKind.SEALED -> JsonObject(mutableMapOf<String, JsonElement>().apply {
        val subclasses = this@singleExample.getElementDescriptor(1)
        if (subclasses.elementsCount == 0) return@apply

        val subclassName = subclasses.getElementName(0)
        val subclassDescriptor = subclasses.getElementDescriptor(0)
        put("type", JsonPrimitive(subclassName))
        (0..<subclassDescriptor.elementsCount).forEach {
            put(subclassDescriptor.getElementName(it), subclassDescriptor.getElementDescriptor(it).singleExample())
        }
    })
    PrimitiveKind.BOOLEAN -> JsonPrimitive(true)
    PrimitiveKind.CHAR -> JsonPrimitive("c")
    PrimitiveKind.DOUBLE,
    PrimitiveKind.FLOAT -> JsonPrimitive(3.14)

    PrimitiveKind.BYTE,
    PrimitiveKind.INT,
    PrimitiveKind.LONG,
    PrimitiveKind.SHORT -> JsonPrimitive(0)

    PrimitiveKind.STRING -> JsonPrimitive("string")
    SerialKind.CONTEXTUAL -> JsonObject(mapOf())
    SerialKind.ENUM -> JsonPrimitive(getElementName(0))
    StructureKind.CLASS -> JsonObject((0..<elementsCount).associate { getElementName(it) to getElementDescriptor(it).singleExample() })
    StructureKind.LIST -> JsonArray(listOf(getElementDescriptor(0).singleExample()))
    StructureKind.MAP -> {
        val keyDescriptor = getElementDescriptor(0)
        val valueDescriptor = getElementDescriptor(1)
        JsonObject(mapOf(keyDescriptor.singleExample().jsonPrimitive.content to valueDescriptor.singleExample()))
    }
    StructureKind.OBJECT -> JsonObject(mapOf())
}