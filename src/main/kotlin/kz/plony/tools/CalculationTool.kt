package kz.plony.tools

import ai.koog.agents.core.tools.annotations.Tool
import ai.koog.agents.core.tools.reflect.ToolSet
import kotlin.math.pow

class CalculationTool : ToolSet {
    @Tool
    fun add(a: Double, b: Double): Double {
        return a + b
    }
    @Tool
    fun subtract(a: Double, b: Double): Double {
        return a - b
    }
    @Tool
    fun multiply(a: Double, b: Double): Double {
        return a * b
    }
    @Tool
    fun divide(a: Double, b: Double): Double {
        return a / b
    }
    @Tool
    fun power(a: Double, power: Double): Double {
        return a.pow(power)
    }
    @Tool
    fun sqrt(a: Double): Double {
        return kotlin.math.sqrt(a)
    }
    @Tool
    fun log(a: Double, base: Double): Double {
        return kotlin.math.log(a, base)
    }
}