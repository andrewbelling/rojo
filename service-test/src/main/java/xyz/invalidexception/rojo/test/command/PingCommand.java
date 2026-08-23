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
import xyz.invalidexception.rojo.common.outbound.OutboundMessage;
import xyz.invalidexception.rojo.service.command.impl.TextCommand;
import xyz.invalidexception.rojo.test.TestService;

public class PingCommand extends TextCommand {
    public PingCommand() {
        super("ping", "Ping", "Sends a ping message.");
    }

    @Override
    public void execute(RojoMessage message) {
        logger.info(
                "Pong! (Sent from instance {}) {}",
                ProcessHandle.current().pid(),
                message.channelId()
        );

        OutboundMessage out = new OutboundMessage(
                message.channelId(),
                "Pong! \n-# (Sent from instance "
                        + ProcessHandle.current().pid()
                        + ")"
        );

        int targetShard = calculateShard(message.guildId(), TestService.getInstance().getGlobalConfiguration());

        sendMessage(out, TestService.getInstance().jedis, targetShard);
    }
}
