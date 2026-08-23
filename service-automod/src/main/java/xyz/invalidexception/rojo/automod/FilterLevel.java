/*
 * Copyright (C) 2026 Andrew Belling
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published
 * by the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 */

package xyz.invalidexception.rojo.automod;

import lombok.Getter;

@Getter
public enum FilterLevel {
    OFF(1.0f),
    LIGHT(0.88f),
    MODERATE(0.70f),
    HEAVY(0.5f),
    EXTREME(0.3f);

    private final float threshold;

    FilterLevel(float threshold) {
        this.threshold = threshold;
    }


    public static FilterLevel fromString(String input) {
        for (FilterLevel level : values()) {
            if (level.name().equalsIgnoreCase(input)) {
                return level;
            }
        }
        return OFF;
    }
}