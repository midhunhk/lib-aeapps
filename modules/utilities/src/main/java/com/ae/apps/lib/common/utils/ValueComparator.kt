/*
 * Copyright (c) 2026 Midhun Harikumar
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 * http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 */

package com.ae.apps.lib.common.utils

/**
 * Orders the keys of [map] by their values, largest first. Keys that are not in the map compare
 * as equal to every other key.
 *
 * In Kotlin, `map.keys.sortedByDescending { map[it] }` does the same without this class.
 */
public class ValueComparator<K, V : Comparable<V>>(private val map: Map<K, V>) : Comparator<K> {
    override fun compare(a: K, b: K): Int {
        val valueA = map[a] ?: return 0
        val valueB = map[b] ?: return 0
        return valueB.compareTo(valueA)
    }
}
