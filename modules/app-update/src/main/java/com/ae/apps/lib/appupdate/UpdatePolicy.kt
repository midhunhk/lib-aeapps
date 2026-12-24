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
package com.ae.apps.lib.appupdate

/**
 * Decides which update type to suggest for an available update ([UpdateState.Available.recommended]).
 *
 * - **Immediate** when Play allows it and the update matters: its priority is at least
 *   [immediatePriority], or Play has known of it for [immediateAfterDays] days or more. Set
 *   either to `null` to leave that rule out; with both `null`, updates are always flexible.
 * - **Flexible** otherwise, when Play allows it, unless the user postponed this version less than
 *   [remindAfterDays] days ago. A newer version is suggested again at once.
 * - Nothing in the other cases.
 *
 * The priority is set per release when publishing through the Google Play Developer API; releases
 * published from the Play Console have priority 0.
 */
public class UpdatePolicy
@JvmOverloads
constructor(
    public val immediatePriority: Int? = 4,
    public val immediateAfterDays: Int? = null,
    public val remindAfterDays: Int = 3
) {
    init {
        require(immediatePriority == null || immediatePriority in 0..5) {
            "Play priorities go from 0 to 5"
        }
        require(immediateAfterDays == null || immediateAfterDays >= 0) {
            "immediateAfterDays can't be negative"
        }
        require(remindAfterDays >= 0) { "remindAfterDays can't be negative" }
    }

    /**
     * The type to suggest for an update of [priority] and [stalenessDays] that Play allows as
     * [allowedTypes], when the user last postponed it [daysSincePostponed] days ago (`null` if
     * they never postponed this version).
     */
    internal fun recommend(
        priority: Int,
        stalenessDays: Int?,
        allowedTypes: Set<UpdateType>,
        daysSincePostponed: Long?
    ): UpdateType? {
        val urgent =
            (immediatePriority != null && priority >= immediatePriority) ||
                (
                    immediateAfterDays != null && stalenessDays != null &&
                        stalenessDays >= immediateAfterDays
                    )
        val remindNow = daysSincePostponed == null || daysSincePostponed >= remindAfterDays
        return when {
            urgent && UpdateType.IMMEDIATE in allowedTypes -> UpdateType.IMMEDIATE
            remindNow && UpdateType.FLEXIBLE in allowedTypes -> UpdateType.FLEXIBLE
            else -> null
        }
    }

    override fun equals(other: Any?): Boolean = other is UpdatePolicy &&
        other.immediatePriority == immediatePriority &&
        other.immediateAfterDays == immediateAfterDays &&
        other.remindAfterDays == remindAfterDays

    override fun hashCode(): Int =
        ((immediatePriority ?: -1) * 31 + (immediateAfterDays ?: -1)) * 31 + remindAfterDays

    override fun toString(): String = "UpdatePolicy(immediatePriority=$immediatePriority, " +
        "immediateAfterDays=$immediateAfterDays, remindAfterDays=$remindAfterDays)"
}
