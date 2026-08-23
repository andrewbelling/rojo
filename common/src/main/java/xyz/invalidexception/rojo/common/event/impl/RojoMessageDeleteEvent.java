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

package xyz.invalidexception.rojo.common.event.impl;

import lombok.Getter;
import xyz.invalidexception.rojo.common.event.AbstractEvent;

@Getter
public class RojoMessageDeleteEvent extends AbstractEvent {
    private final String channelId;
    private final String guildId;
    private final String messageId;

    public RojoMessageDeleteEvent(String channelId, String guildId, String messageId) {
        super("discord:event:message:delete");
        this.channelId = channelId;
        this.guildId = guildId;
        this.messageId = messageId;
    }
}
