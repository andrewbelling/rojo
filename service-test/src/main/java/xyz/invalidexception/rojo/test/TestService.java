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

package xyz.invalidexception.rojo.test;

import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import org.bson.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import xyz.invalidexception.rojo.common.message.RojoMessage;
import xyz.invalidexception.rojo.common.outbound.OutboundEmbed;
import xyz.invalidexception.rojo.common.outbound.OutboundMessage;
import xyz.invalidexception.rojo.common.ServiceManifest;
import xyz.invalidexception.rojo.common.configuration.GlobalConfiguration;
import xyz.invalidexception.rojo.common.event.AbstractEvent;
import xyz.invalidexception.rojo.common.event.EventRegistry;
import xyz.invalidexception.rojo.common.event.impl.RojoMessageDeleteEvent;
import xyz.invalidexception.rojo.common.event.impl.RojoMessageUpdateEvent;
import xyz.invalidexception.rojo.common.event.impl.RojoNewMessageEvent;
import xyz.invalidexception.rojo.service.CommandManager;
import xyz.invalidexception.rojo.service.RojoService;
import xyz.invalidexception.rojo.service.command.Command;
import xyz.invalidexception.rojo.test.command.PingCommand;
import xyz.invalidexception.rojo.test.command.PingEmbedCommand;

import java.util.UUID;

public class TestService extends RojoService {

    private static TestService INSTANCE;

    private static final Logger logger = LoggerFactory.getLogger(TestService.class);

    private MongoClient mongoClient;

    public TestService() {
        super(new ServiceManifest("test"));
    }

    public static TestService getInstance() {
        if (INSTANCE == null) {
            INSTANCE = new TestService();
        }
        return INSTANCE;
    }

    @Override
    public void start() {
        INSTANCE = this;

        GlobalConfiguration config = getGlobalConfiguration();

        mongoClient = MongoClients.create(config.storage().mongoUri());

        CommandManager commandManager = new CommandManager();


        commandManager.registerCommand(
                new PingEmbedCommand()
        );
        commandManager.registerCommand(
                new PingCommand()
        );

        logger.info(
                "Starting test instance with ID: {}",
                ProcessHandle.current().pid()
        );

        Runtime.getRuntime().addShutdownHook(new Thread(this::stop));
    }

    @Override
    public void stop() {
        if (!running.compareAndSet(true, false)) {
            return;
        }

        logger.info(
                "Shutting down service '{}' (PID {})",
                manifest,
                ProcessHandle.current().pid()
        );

        if (mongoClient != null) {
            mongoClient.close();
            mongoClient = null;
        }

        if (jedis != null) {
            jedis.close();
        }
    }

    @Override
    public void handleEvent(AbstractEvent event) {
        if (event instanceof RojoNewMessageEvent messageEvent) {
            handleMessage(messageEvent);
            return;
        }

        if (event instanceof RojoMessageUpdateEvent updateEvent) {
            logger.info("Received message update event");
            return;
        }

        if (event instanceof RojoMessageDeleteEvent deleteEvent) {
            logger.info("Received message delete event");
            return;
        }

        logger.warn(
                "Received unsupported event type: {}",
                event.getClass().getName()
        );
    }

    private void handleMessage(RojoNewMessageEvent event) {
        GlobalConfiguration config = getGlobalConfiguration();

        if (event.getContent() == null) {
            return;
        }

        String content = event.getContent().trim();

        for(Command c : CommandManager.getInstance().getCommands().values()) {
            if(content.equalsIgnoreCase(config.primary().commandPrefix() + c.getName())) {
                c.execute(RojoMessage.fromEvent(event));
            }
        }

    }

    private int calculateShard(String guildId, GlobalConfiguration config) {
        return (int) (
                (Long.parseLong(guildId) >> 22)
                        % config.primary().maxWorkers()
        );
    }

}
