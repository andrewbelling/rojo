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

package xyz.invalidexception.rojo.common.event;

import java.util.HashMap;
import lombok.Getter;
import xyz.invalidexception.rojo.common.event.impl.RojoMessageDeleteEvent;
import xyz.invalidexception.rojo.common.event.impl.RojoMessageUpdateEvent;
import xyz.invalidexception.rojo.common.event.impl.RojoNewMessageEvent;

@Getter
public class EventRegistry {
    private static final HashMap<String, Class<? extends AbstractEvent>> eventMap = new HashMap<>();

    static {
        eventMap.put("discord:event:message", RojoNewMessageEvent.class);
        eventMap.put("discord:event:message:update", RojoMessageUpdateEvent.class);
        eventMap.put("discord:event:message:delete", RojoMessageDeleteEvent.class);
    }

    public static HashMap<String, Class<? extends AbstractEvent>> getEventMap() {
        return eventMap;
    }
}
