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

package xyz.invalidexception.rojo.gateway;

import com.google.gson.Gson;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.atomic.AtomicBoolean;
import lombok.Getter;
import net.dv8tion.jda.api.EmbedBuilder;
import net.dv8tion.jda.api.JDA;
import net.dv8tion.jda.api.JDABuilder;
import net.dv8tion.jda.api.requests.GatewayIntent;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import redis.clients.jedis.JedisPooled;
import xyz.invalidexception.rojo.common.outbound.OutboundEmbed;
import xyz.invalidexception.rojo.common.outbound.OutboundMessage;
import xyz.invalidexception.rojo.common.configuration.GlobalConfiguration;
import xyz.invalidexception.rojo.gateway.listener.DiscordEventListener;

public class GatewayService {

    private static final Logger logger = LoggerFactory.getLogger(GatewayService.class);

    private static final Gson gson = new Gson();

    private static final String REDIS_HOST = System.getenv().getOrDefault("REDIS_HOST", "localhost");

    private static final int REDIS_PORT = Integer.parseInt(System.getenv().getOrDefault("REDIS_PORT", "6379"));

    private static final int QUEUE_POLL_TIMEOUT_SECONDS = 2;

    @Getter
    private static final JedisPooled jedis = new JedisPooled(REDIS_HOST, REDIS_PORT);

    private static final String allocShard = """
            local shards = KEYS[1]
            local max = tonumber(ARGV[1])

            for shard = 0, max - 1 do
                if redis.call('SISMEMBER', shards, tostring(shard)) == 0 then
                    redis.call('SADD', shards, tostring(shard))
                    return shard
                end
            end

            return -1
            """;

    private static final String unallocShard = """
            local shards = KEYS[1]
            local shard = ARGV[1]

            redis.call('SREM', shards, shard)

            return 1
            """;

    private static final AtomicBoolean running = new AtomicBoolean(true);

    private static JDA jda;
    private static ExecutorService queueExecutor;

    private static int shardId = -1;
    private static int shardTotal;

    static void main() throws InterruptedException {
        GlobalConfiguration config = loadConfiguration();

        shardTotal = config.primary().maxWorkers();

        if (shardTotal <= 0) {
            throw new IllegalStateException("maxWorkers must be greater than zero.");
        }

        shardId = allocateShard(shardTotal);

        logger.info("Reserved gateway shard {}/{}", shardId, shardTotal);

        try {
            jda = JDABuilder.createDefault(config.primary().discordToken())
                    .enableIntents(GatewayIntent.MESSAGE_CONTENT, GatewayIntent.GUILD_MESSAGES)
                    .addEventListeners(new DiscordEventListener())
                    .useSharding(shardId, shardTotal)
                    .build()
                    .awaitReady();

            logger.info(
                    "Gateway started. shard={}/{}, pid={}",
                    shardId + 1,
                    shardTotal,
                    ProcessHandle.current().pid());

            startQueueConsumer();

            Runtime.getRuntime()
                    .addShutdownHook(new Thread(
                            () -> {
                                if (!running.compareAndSet(true, false)) {
                                    return;
                                }

                                logger.info(
                                        "Shutting down gateway. shard={}/{}, pid={}",
                                        shardId,
                                        shardTotal,
                                        ProcessHandle.current().pid());

                                if (queueExecutor != null) {
                                    queueExecutor.shutdownNow();
                                }

                                if (jda != null) {
                                    jda.shutdown();
                                }

                                releaseShard();

                                try {
                                    jedis.close();
                                } catch (Exception e) {
                                    logger.warn("Failed to close Redis client cleanly.", e);
                                }
                            },
                            "gateway-shutdown"));

        } catch (Exception e) {
            releaseShard();
            throw e;
        }
    }

    private static GlobalConfiguration loadConfiguration() {
        String configJson = jedis.get("global:config");

        if (configJson == null || configJson.isBlank()) {
            throw new IllegalStateException("Global configuration is missing from Redis.");
        }

        GlobalConfiguration config = gson.fromJson(configJson, GlobalConfiguration.class);

        if (config == null || config.primary() == null) {
            throw new IllegalStateException("Global configuration is invalid.");
        }

        String token = config.primary().discordToken();

        if (token == null || token.isBlank() || token.equals("<insert_token>")) {

            throw new IllegalStateException("No Discord token provided in configuration.");
        }

        return config;
    }

    private static int allocateShard(int totalShards) {
        Object result = jedis.eval(allocShard, List.of("cluster:gateway:shards"), List.of(String.valueOf(totalShards)));

        int allocatedShard = ((Number) result).intValue();

        if (allocatedShard < 0) {
            long activeShards = jedis.scard("cluster:gateway:shards");

            throw new IllegalStateException("Maximum number of gateway instances reached. "
                    + "Active shards: "
                    + activeShards
                    + "/"
                    + totalShards);
        }

        return allocatedShard;
    }

    private static void releaseShard() {
        if (shardId < 0) {
            return;
        }

        try {
            jedis.eval(unallocShard, List.of("cluster:gateway:shards"), List.of(String.valueOf(shardId)));

            logger.info("Released gateway shard {}/{}", shardId, shardTotal);

            shardId = -1;

        } catch (Exception e) {
            logger.error("Failed to release gateway shard {}", shardId, e);
        }
    }

    private static void startQueueConsumer() {
        queueExecutor = Executors.newSingleThreadExecutor(
                Thread.ofVirtual().name("redis-outbound-consumer").factory());

        queueExecutor.submit(() -> {
            while (running.get()) {
                try {
                    List<String> response = jedis.blpop(
                            QUEUE_POLL_TIMEOUT_SECONDS,
                            "discord:outbound:text:" + shardId,
                            "discord:outbound:embed:" + shardId);

                    if (response == null || response.size() < 2) {
                        continue;
                    }

                    String queue = response.get(0);
                    String json = response.get(1);

                    if (!queue.endsWith(":" + shardId)) {
                        logger.warn("Received message from a queue not belonging to this shard... weird!! {}", queue);
                        return;
                    }

                    String queueType = queue.substring(0, queue.lastIndexOf(":"));

                    switch (queueType) {
                        case "discord:outbound:text" -> handleTextMessage(json);

                        case "discord:outbound:embed" -> handleEmbedMessage(json);

                        default -> logger.warn("Received message from unknown queue type: {}", queue);
                    }

                } catch (Exception e) {
                    if (running.get()) {
                        logger.error("Error while consuming Redis outbound queue", e);
                    }
                }
            }

            logger.info("Redis outbound consumer stopped.");
        });
    }

    private static void handleTextMessage(String json) {
        OutboundMessage message = gson.fromJson(json, OutboundMessage.class);

        if (message == null) {
            logger.warn("Received invalid outbound text message: {}", json);
            return;
        }

        var channel = jda.getTextChannelById(message.channelId());

        if (channel == null) {
            logger.warn(
                    "Failed to send text message to {}!! That channel isn't available on this shard! (Shard ID: {})",
                    message.channelId(),
                    shardId);

            return;
        }

        channel.sendMessage(message.content())
                .queue(
                        success -> {},
                        error -> logger.error("Failed to send text message to channel {}", message.channelId(), error));
    }

    private static void handleEmbedMessage(String json) {
        logger.debug("Received outbound embed: {}", json);

        OutboundEmbed message = gson.fromJson(json, OutboundEmbed.class);

        if (message == null) {
            logger.warn("Received invalid outbound embed: {}", json);
            return;
        }

        var channel = jda.getTextChannelById(message.getChannelId());

        if (channel == null) {
            logger.warn(
                    "Failed to send embed to {}!! That channel isn't available on this shard! (Shard ID: {})",
                    message.getChannelId(),
                    shardId);

            return;
        }

        EmbedBuilder embed = buildEmbed(message);

        channel.sendMessageEmbeds(embed.build())
                .queue(
                        success -> {},
                        error -> logger.error("Failed to send embed to channel {}", message.getChannelId(), error));
    }

    private static EmbedBuilder buildEmbed(OutboundEmbed message) {
        EmbedBuilder embed = new EmbedBuilder();

        if (message.getTitle() != null) {
            embed.setTitle(message.getTitle());
        }

        if (message.getDescription() != null) {
            embed.setDescription(message.getDescription());
        }

        if (message.getUrl() != null) {
            embed.setUrl(message.getUrl());
        }

        if (message.getColor() != null) {
            embed.setColor(message.getColor());
        }

        if (message.getFooter() != null) {
            embed.setFooter(message.getFooter().getText(), message.getFooter().getIconUrl());
        }

        if (message.getThumbnail() != null) {
            embed.setThumbnail(message.getThumbnail().getUrl());
        }

        if (message.getImage() != null) {
            embed.setImage(message.getImage().getUrl());
        }

        if (message.getAuthor() != null) {
            embed.setAuthor(
                    message.getAuthor().getName(),
                    message.getAuthor().getUrl(),
                    message.getAuthor().getIconUrl());
        }

        if (message.getFields() != null) {
            for (OutboundEmbed.Field field : message.getFields()) {

                embed.addField(field.getName(), field.getValue(), field.isInline());
            }
        }

        return embed;
    }
}
