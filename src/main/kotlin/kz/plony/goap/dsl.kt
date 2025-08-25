package kz.plony.goap

import kz.plony.goap.ConditionDetermination.TRUE

suspend fun main() {
    val system = goapSystem {
        planner = AStarGoapPlanner(FromMapWorldStateDeterminer(mapOf()))
        action(
            name = "get image",
            effects = mapOf("image" to TRUE),
        ) {
            it["image"] = "got the image"
        }
        action(
            name = "ocr image",
            effects = mapOf("fullText" to TRUE),
            preconditions = mapOf("image" to TRUE)
        ) {
            val image: String = it["image"]!!
            it["fullText"] = "full text of the image: $image"
        }
        action(
            name = "get image description",
            effects = mapOf("description" to TRUE),
            preconditions = mapOf("fullText" to TRUE)
        ) {
            val fullText: String = it["fullText"]!!
            it["description"] = "cool image"
        }
    }

    val result = system.achieveGoal(GoapGoalImpl("Image description", mapOf("description" to TRUE), 10.0))
    println(result)
    val description: String? = result!!["description"]
    println(description)
}

data class GoapSystem(
    val actions: Set<GoapAction>,
    val planner: GoapPlanner
) {
    suspend fun achieveGoal(goal: GoapGoal): RunContext? {
        val plan = planner.planToGoal(actions, goal) ?: return null
        val context = RunContext(mutableMapOf())
        plan.actions.forEach {
            (it as LambdaGoapAction).lambda(context)
        }
        return context
    }
}

data class RunContext(
    val storage: MutableMap<String, Any>
) {
    inline operator fun <reified T> get(name: String): T? = storage[name] as? T
    operator fun set(name: String, value: Any) {
        storage[name] = value
    }
}

data class LambdaGoapAction(
    override val name: String,
    override val preconditions: EffectSpec,
    override val effects: EffectSpec,
    override val value: Double,
    override val cost: Double,
    val lambda: suspend (RunContext) -> Unit
) : GoapAction

class SystemBuilder {
    val actions = mutableSetOf<GoapAction>()
    var planner: GoapPlanner? = null

    fun build(): GoapSystem {
        require(actions.isNotEmpty())
        require(planner != null)
        return GoapSystem(actions, planner!!)
    }

    fun action(
        name: String,
        effects: EffectSpec,
        preconditions: EffectSpec = mapOf(),
        value: Double = 0.0,
        cost: Double = 1.0,
        action: suspend (RunContext) -> Unit
    ): GoapAction = LambdaGoapAction(
        name = name,
        preconditions = preconditions,
        effects = effects,
        value = value,
        cost = cost,
        lambda = action
    ).also { actions.add(it) }
}

inline fun goapSystem(block: SystemBuilder.() -> Unit): GoapSystem = SystemBuilder().apply(block).build()