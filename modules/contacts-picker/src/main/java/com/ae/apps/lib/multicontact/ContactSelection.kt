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
package com.ae.apps.lib.multicontact

import com.ae.apps.lib.common.models.ContactInfo
import java.text.Collator
import java.util.Locale

/** The picker's selected contact ids, in the order they were selected. */
internal class ContactSelection(initial: Collection<String> = emptyList()) {
    private val ids = LinkedHashSet(initial)

    val selectedIds: List<String> get() = ids.toList()

    val isEmpty: Boolean get() = ids.isEmpty()

    fun isSelected(contactId: String): Boolean = contactId in ids

    fun setSelected(contactId: String, selected: Boolean) {
        if (selected) ids.add(contactId) else ids.remove(contactId)
    }
}

/** Sorts contacts by name for the given locale, contacts without a name last. */
internal fun List<ContactInfo>.sortedByName(
    locale: Locale = Locale.getDefault()
): List<ContactInfo> {
    val collator = Collator.getInstance(locale)
    return sortedWith(
        compareBy<ContactInfo> {
            it.name.isNullOrBlank()
        }.thenBy(collator) { it.name.orEmpty() }
    )
}

/** The contacts whose name contains [query], ignoring case; all of them when the query is blank. */
internal fun List<ContactInfo>.matching(
    query: String?,
    locale: Locale = Locale.getDefault()
): List<ContactInfo> {
    val needle = query?.trim()?.lowercase(locale)
    if (needle.isNullOrEmpty()) return this
    return filter { it.name?.lowercase(locale)?.contains(needle) == true }
}
