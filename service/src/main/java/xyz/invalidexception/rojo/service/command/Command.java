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

package xyz.invalidexception.rojo.service.command;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Getter;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import redis.clients.jedis.Jedis;
import redis.clients.jedis.JedisPooled;
import xyz.invalidexception.rojo.common.configuration.GlobalConfiguration;
import xyz.invalidexception.rojo.common.message.RojoMessage;
import xyz.invalidexception.rojo.common.outbound.OutboundEmbed;
import xyz.invalidexception.rojo.common.outbound.OutboundMessage;

@AllArgsConstructor
@Getter
public abstract class Command {
    String name;
    String displayName;
    String description;

    protected static final Logger logger = LoggerFactory.getLogger(Command.class);
    protected static final Gson gson = new GsonBuilder().create();

    public abstract void execute(RojoMessage message);

    protected int calculateShard(String guildId, GlobalConfiguration config) {
        return (int) (
                (Long.parseLong(guildId) >> 22)
                        % config.primary().maxWorkers()
        );
    }

    protected void sendMessage(OutboundMessage message, JedisPooled jedis, int targetShard) {
        jedis.rpush(
                "discord:outbound:text:" + targetShard,
                gson.toJson(message)
        );
    }

    protected void sendMessage(OutboundMessage message, JedisPooled jedis, String guildId, GlobalConfiguration config) {
        int targetShard = calculateShard(guildId, config);
        sendMessage(message, jedis, targetShard);
    }

    protected void sendEmbed(OutboundEmbed message, JedisPooled jedis, int targetShard) {
        jedis.rpush(
                "discord:outbound:embed:" + targetShard,
                gson.toJson(message)
        );
    }


}
