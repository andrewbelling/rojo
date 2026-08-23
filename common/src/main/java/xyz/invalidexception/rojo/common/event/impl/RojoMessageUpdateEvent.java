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
public class RojoMessageUpdateEvent extends AbstractEvent {
    private final String channelId;
    private final String guildId;
    private final String authorId;
    private final String messageId;
    private final String newContent;

    public RojoMessageUpdateEvent(
            String channelId, String guildId, String authorId, String messageId, String newContent) {
        super("discord:event:message:update");
        this.channelId = channelId;
        this.guildId = guildId;
        this.authorId = authorId;
        this.messageId = messageId;
        this.newContent = newContent;
    }
}
