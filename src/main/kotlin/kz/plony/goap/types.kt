package kz.plony.goap

interface Step {
    val name: String
    val value: Double
}
interface Action : Step {
    val cost: Double
}
interface Goal : Step

interface PlanningSystem {
    val actions: Set<Action>
    val goals: Set<Goal>
}

interface WorldState

open class Plan<A: Action, G: Goal>(
    val actions: List<A>,
    val goal: G
) {
    fun isComplete() = actions.isEmpty()
    val cost: Double get() = actions.sumOf { it.cost }
    val actionsValue: Double get() = actions.sumOf { it.value }

    val netValue: Double get() = goal.value + actionsValue - cost
}

interface Planner<S: PlanningSystem, W: WorldState, A: Action, G: Goal, P: Plan<A, G>> {
    fun worldState(): W
    fun planToGoal(actions: Collection<Action>, goal: Goal): P?
    fun plansToGoals(system: S): List<P> = system.goals.mapNotNull {
        planToGoal(system.actions, it)
    }.sortedByDescending { it.netValue }
    fun bestValuePlanToAnyGoal(system: S): P? =
        plansToGoals(system).firstOrNull()
    fun prune(planningSystem: S): S
}
