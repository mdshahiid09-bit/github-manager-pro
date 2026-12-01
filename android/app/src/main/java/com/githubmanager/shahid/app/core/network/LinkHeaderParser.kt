package com.githubmanager.shahid.app.core.network

data class PaginationInfo(
    val nextPage: Int? = null,
    val lastPage: Int? = null,
    val hasNext: Boolean = false
)

object LinkHeaderParser {
    private val linkRegex = Regex("<([^>]+)>;\\s*rel=\"([^\"]+)\"")
    private val pageParamRegex = Regex("[?&]page=(\\d+)")

    fun parse(linkHeader: String?): PaginationInfo {
        if (linkHeader.isNullOrBlank()) return PaginationInfo()
        var nextPage: Int? = null
        var lastPage: Int? = null
        for (match in linkRegex.findAll(linkHeader)) {
            val url = match.groupValues[1]
            val rel = match.groupValues[2]
            val pageNum = pageParamRegex.find(url)?.groupValues?.get(1)?.toIntOrNull()
            when (rel) {
                "next" -> nextPage = pageNum
                "last" -> lastPage = pageNum
            }
        }
        return PaginationInfo(nextPage = nextPage, lastPage = lastPage, hasNext = nextPage != null)
    }
}
