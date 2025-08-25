package kz.plony.goap


fun main() {
    val system = GoapPlanningSystem(
        setOf(
            SimpleGoapAction("go shopping", mapOf("shop" to ConditionDetermination.TRUE), mapOf(), 0.0, 4.0),
            SimpleGoapAction("buy cake", mapOf("cake" to ConditionDetermination.TRUE), mapOf("shop" to ConditionDetermination.TRUE), 0.0, 5.0),
            SimpleGoapAction("buy eggs", mapOf("eggs" to ConditionDetermination.TRUE), mapOf("shop" to ConditionDetermination.TRUE), 0.0, 1.0),
            SimpleGoapAction("buy milk", mapOf("milk" to ConditionDetermination.TRUE), mapOf("shop" to ConditionDetermination.TRUE), 0.0, 1.0),
            SimpleGoapAction("go home", mapOf("shop" to ConditionDetermination.FALSE), mapOf("shop" to ConditionDetermination.TRUE), 0.0, 2.0),
            SimpleGoapAction("bake cake", mapOf("cake" to ConditionDetermination.TRUE), mapOf("eggs" to ConditionDetermination.TRUE, "milk" to ConditionDetermination.TRUE, "shop" to ConditionDetermination.FALSE), 0.0, 5.0),
        ),
        setOf(
            GoapGoalImpl(
                "Eat cake",
                mapOf("cake" to ConditionDetermination.TRUE, "shop" to ConditionDetermination.FALSE),
                10.0
            ),
            GoapGoalImpl(
                "Buy milk",
                mapOf("milk" to ConditionDetermination.TRUE, "shop" to ConditionDetermination.TRUE),
                10.0
            )
        )
    )
    val plan = AStarGoapPlanner(FromMapWorldStateDeterminer(mapOf(
//        "eggs" to ConditionDetermination.TRUE,
//        "milk" to ConditionDetermination.TRUE,
        "shop" to ConditionDetermination.FALSE
    ))).plansToGoals(system)


    println(plan.map { it.actions.map { it.name } })
}

data class GoapWorldState(
    val state: Map<String, ConditionDetermination> = mapOf()
) : WorldState {
    fun unknownConditions() = state
        .filterValues { it == ConditionDetermination.UNKNOWN }
        .keys

    internal fun variants(unknownCondition: String): Collection<GoapWorldState> {
        return setOf(ConditionDetermination.TRUE, ConditionDetermination.FALSE).map {
            this + (unknownCondition to it)
        }
    }

    operator fun plus(pair: Pair<String, ConditionDetermination>): GoapWorldState =
        GoapWorldState(this.state + pair)
}

enum class ConditionDetermination {
    TRUE, FALSE, UNKNOWN;

    /**
     * Treat UNKNOWN as false
     */
    fun asTrueOrFalse(): ConditionDetermination = when (this) {
        TRUE -> TRUE
        else -> FALSE
    }

    companion object {
        operator fun invoke(value: Boolean?) = when (value) {
            true -> TRUE
            false -> FALSE
            null -> UNKNOWN
        }
    }
}

interface GoapPlanner : Planner<GoapPlanningSystem, GoapWorldState, GoapAction, GoapGoal, GoapPlan>

typealias EffectSpec = Map<String, ConditionDetermination>
interface GoapStep : Step {
    val preconditions: EffectSpec
    val knownConditions: Set<String>
    fun isAchievable(currentState: GoapWorldState): Boolean {
        return preconditions.all { (key, value) -> currentState.state[key] == value }
    }
}

interface GoapAction : GoapStep, Action {
    val effects: EffectSpec
    override val knownConditions: Set<String>
        get() = preconditions.keys + effects.keys
}

data class SimpleGoapAction(
    override val name: String,
    override val effects: EffectSpec,
    override val preconditions: EffectSpec,
    override val value: Double,
    override val cost: Double
) : GoapAction

interface GoapGoal : GoapStep, Goal {
    override val knownConditions: Set<String>
        get() = preconditions.keys
}
data class GoapGoalImpl(
    override val name: String,
    override val preconditions: EffectSpec,
    override val value: Double
) : GoapGoal


data class GoapPlanningSystem(
    override val actions: Set<GoapAction>,
    override val goals: Set<GoapGoal>
) : PlanningSystem {
    fun knownPredictions(): Set<String> {
        return actions.flatMap { it.preconditions.keys }.toSet()
    }
    fun knownEffects(): Set<String> {
        return actions.flatMap { it.effects.keys }.toSet()
    }
    fun knownConditions(): Set<String> {
        return knownPredictions() + knownEffects()
    }
}

class GoapPlan(
    actions: List<GoapAction>,
    goal: GoapGoal,
    val worldState: GoapWorldState
) : Plan<GoapAction, GoapGoal>(actions, goal)


interface WorldStateDeterminer {
    fun determineWorldState(): GoapWorldState
    fun determineCondition(condition: String): ConditionDetermination
}

class FromMapWorldStateDeterminer(
    val map: Map<String, ConditionDetermination>
) : WorldStateDeterminer {
    override fun determineWorldState(): GoapWorldState = GoapWorldState(map)

    override fun determineCondition(condition: String): ConditionDetermination = map[condition] ?: ConditionDetermination.UNKNOWN
}

abstract class OptimizingGoapPlanner(
    val worldStateDeterminer: WorldStateDeterminer
) : GoapPlanner {
    override fun worldState(): GoapWorldState {
        return worldStateDeterminer.determineWorldState()
    }

    final override fun planToGoal(actions: Collection<Action>, goal: Goal): GoapPlan? {
        goal as GoapGoal
        val startState = worldState()
        val goapActions = actions.filterIsInstance<GoapAction>()
        val directPlan = planToGoalFrom(startState, goapActions, goal)

        val unknownConditions = startState.unknownConditions()
        if (unknownConditions.isNotEmpty()) {
            if (unknownConditions.size > 1) {
                TODO("Handle more than one unknown condition: Have $unknownConditions")
            }
            val condition = unknownConditions.single()
            val variants = startState.variants(condition)
            val allPossiblePlans = variants.map {
                planToGoalFrom(it, goapActions, goal)
            } + directPlan
            if (allPossiblePlans.filterNotNull().distinctBy { it.actions.joinToString { it.name } }.size > 1) {
                val fullyEvaluatedState = startState + (condition to worldStateDeterminer.determineCondition(condition))
                return planToGoalFrom(fullyEvaluatedState, goapActions, goal)
            }
        }

        return directPlan
    }

    override fun prune(planningSystem: GoapPlanningSystem): GoapPlanningSystem {
        val allPlans = plansToGoals(planningSystem)
        return planningSystem.copy(
            actions = planningSystem.actions.filter { action ->
                allPlans.any { plan ->
                    action in plan.actions
                }
            }.toSet()
        )
    }

    protected abstract fun planToGoalFrom(
        startState: GoapWorldState,
        actions: Collection<GoapAction>,
        goal: GoapGoal
    ) : GoapPlan?
}