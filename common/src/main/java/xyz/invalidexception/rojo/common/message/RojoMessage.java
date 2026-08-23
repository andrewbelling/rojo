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

package xyz.invalidexception.rojo.common.message;

import lombok.AllArgsConstructor;
import lombok.Data;
import xyz.invalidexception.rojo.common.event.impl.RojoNewMessageEvent;

public record RojoMessage(
    String guildId,
    String channelId,
    String messageId,
    String userId,
    String content
) {

    public static RojoMessage fromEvent(RojoNewMessageEvent source) {
        return new RojoMessage(source.getGuildId(), source.getChannelId(), source.getMessageId(), source.getAuthorId(), source.getContent());
    }
}