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

package xyz.invalidexception.rojo.test.command;

import xyz.invalidexception.rojo.common.message.RojoMessage;
import xyz.invalidexception.rojo.common.outbound.OutboundEmbed;
import xyz.invalidexception.rojo.common.outbound.OutboundMessage;
import xyz.invalidexception.rojo.service.command.impl.TextCommand;
import xyz.invalidexception.rojo.test.TestService;

public class PingEmbedCommand extends TextCommand {
    public PingEmbedCommand() {
        super("pingembed", "Ping Embed", "Sends a ping message.");
    }


    @Override
    public void execute(RojoMessage message) {
        logger.info(
                "Pong! (Sent from instance {}) {}",
                ProcessHandle.current().pid(),
                message.channelId()
        );

        OutboundEmbed embed = new OutboundEmbed();
        embed.setChannelId(message.channelId());
        embed.setGuildId(message.guildId());
        embed.setDescription("Pong!");
        embed.setAuthor(
                new OutboundEmbed.Author("Pong!", null, null)
        );
        embed.setFooter(
                new OutboundEmbed.Footer(
                        "(Sent from instance "
                                + ProcessHandle.current().pid()
                                + ")",
                        null
                )
        );

        int targetShard = calculateShard(message.guildId(), TestService.getInstance().getGlobalConfiguration());

        sendEmbed(embed, TestService.getInstance().jedis, targetShard);
    }
}
