package kz.plony.tools

import ai.koog.agents.core.tools.annotations.LLMDescription
import ai.koog.agents.core.tools.annotations.Tool
import ai.koog.agents.core.tools.reflect.ToolSet
import io.ktor.client.*
import io.ktor.client.request.*
import io.ktor.client.statement.*

class FetchTools(val httpClient: HttpClient) : ToolSet {
    @LLMDescription("""Fetches url content using http get request.""")
    @Tool
    suspend fun fetch(url: String): String {
        return httpClient.get(url).bodyAsText()
    }
}