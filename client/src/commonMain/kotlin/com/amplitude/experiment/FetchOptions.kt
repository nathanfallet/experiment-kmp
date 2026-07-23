package com.amplitude.experiment

/**
 * Options for fetch requests.
 *
 * @property flagKeys Optional list of specific flag keys to fetch. If null, fetches all flags.
 */
public data class FetchOptions(
    val flagKeys: List<String>? = null,
)
