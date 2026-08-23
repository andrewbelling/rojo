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

import com.modernmt.text.profanity.ProfanityFilter;
import com.modernmt.text.profanity.dictionary.Profanity;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import redis.clients.jedis.JedisPooled;
import xyz.invalidexception.rojo.common.ServiceManifest;
import xyz.invalidexception.rojo.common.configuration.GlobalConfiguration;
import xyz.invalidexception.rojo.common.event.AbstractEvent;
import xyz.invalidexception.rojo.common.event.impl.RojoNewMessageEvent;
import xyz.invalidexception.rojo.common.outbound.OutboundEmbed;
import xyz.invalidexception.rojo.common.outbound.OutboundMessage;
import xyz.invalidexception.rojo.service.RojoService;
import xyz.invalidexception.rojo.service.CommandManager;

import java.awt.*;

public class AutomodService extends RojoService {

    private static final Logger logger = LoggerFactory.getLogger(AutomodService.class);
    private static final String CONFIG_KEY_PREFIX = "automod:config:guild:";
    private static ProfanityFilter filter;

    public AutomodService() {
        super(new ServiceManifest("automod"));
    }

    @Override
    public void start() {
        logger.info("Initializing AutoModService.");
        filter = new ProfanityFilter();
    }

    @Override
    public void stop() {
        logger.info("Shutting down AutoModService.");
        if (jedis != null) {
            jedis.close();
        }
    }

    @Override
    public void handleEvent(AbstractEvent event) {
        if (event instanceof RojoNewMessageEvent messageEvent) {
            handleMessage(messageEvent);
        }
    }

    private void handleMessage(RojoNewMessageEvent event) {
        if (event.getContent() == null) {
            return;
        }

        FilterLevel level = getGuildFilterLevel(event.getGuildId());

        Profanity profanity = filter.find("en", event.getContent());

        if(profanity != null && profanity.score() > level.getThreshold()) {
            executeAutomodAction(event, profanity);
        }
    }

    private FilterLevel getGuildFilterLevel(String guildId) {
        String levelStr = jedis.get(CONFIG_KEY_PREFIX + guildId);
        if (levelStr == null) {
            return FilterLevel.OFF;
        }
        return FilterLevel.fromString(levelStr);
    }

    private void executeAutomodAction(RojoNewMessageEvent event, Profanity profanity) {
        logger.info("Message from author {} in guild {} triggered automod. Score: {}",
                event.getAuthorId(), event.getGuildId(), profanity.score());

        GlobalConfiguration config = getGlobalConfiguration();
        int targetShard = calculateShard(event.getGuildId(), config);

        OutboundEmbed embed = new OutboundEmbed();
        embed.setChannelId(event.getChannelId());
        embed.setTitle("AutoMod Alert");
        embed.setDescription("Your message was filtered.");
        embed.setColor(new Color(255, 100, 100).getRGB());

        sendEmbed(embed, jedis, targetShard);
    }

    protected void sendEmbed(OutboundEmbed message, JedisPooled jedis, int targetShard) {
        jedis.rpush(
                "discord:outbound:embed:" + targetShard,
                gson.toJson(message)
        );
    }
    private int calculateShard(String guildId, GlobalConfiguration config) {
        return (int) (
                (Long.parseLong(guildId) >> 22)
                        % config.primary().maxWorkers()
        );
    }
}