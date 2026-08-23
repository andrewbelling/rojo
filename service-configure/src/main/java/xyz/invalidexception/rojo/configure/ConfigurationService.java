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

package xyz.invalidexception.rojo.configure;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import com.mongodb.client.MongoClient;
import com.mongodb.client.MongoClients;
import com.mongodb.client.MongoCollection;
import java.io.FileReader;
import java.io.FileWriter;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Paths;
import java.util.ArrayList;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.bson.Document;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import redis.clients.jedis.JedisPooled;
import xyz.invalidexception.rojo.common.configuration.DatabaseConfiguration;
import xyz.invalidexception.rojo.common.configuration.GlobalConfiguration;
import xyz.invalidexception.rojo.common.configuration.PrimaryConfiguration;
import xyz.invalidexception.rojo.common.configuration.ServiceConfiguration;

public class ConfigurationService {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final String REDIS_CONFIG_KEY = "global:config";
    private static final Logger logger = LoggerFactory.getLogger(ConfigurationService.class);

    static void main() {
        DatabaseConfiguration dbConfig = loadBootstrapConfig();

        logger.info("Starting rojo configuration service.");

        try (var executor = Executors.newVirtualThreadPerTaskExecutor();
                JedisPooled jedis = new JedisPooled(dbConfig.redisHost(), dbConfig.redisPort());
                MongoClient mongoClient = MongoClients.create(dbConfig.mongoUri())) {

            MongoCollection<Document> configCollection =
                    mongoClient.getDatabase(dbConfig.mongoDatabase()).getCollection("config");

            executor.submit(() -> {
                while (true) {
                    try {
                        PrimaryConfiguration primaryConfig = loadPrimaryConfig(configCollection);
                        ServiceConfiguration serviceConfig = loadServiceConfig(configCollection);
                        GlobalConfiguration globalConfig =
                                new GlobalConfiguration(dbConfig, primaryConfig, serviceConfig);

                        jedis.set(REDIS_CONFIG_KEY, GSON.toJson(globalConfig));
                        logger.info("Pushed updated configuration to Redis.");

                        TimeUnit.SECONDS.sleep(30);
                    } catch (InterruptedException _) {
                        Thread.currentThread().interrupt();
                        break;
                    } catch (Exception e) {
                        logger.error("Error occurred while updating configuration.", e);
                    }
                }
            });

            Thread.currentThread().join();
        } catch (InterruptedException _) {
            Thread.currentThread().interrupt();
        }
    }

    private static DatabaseConfiguration loadBootstrapConfig() {

        if (!Files.exists(Paths.get("bootstrap.json"))) {
            try (FileWriter writer = new FileWriter("bootstrap.json")) {
                logger.info("Writing base config to bootstrap.json.");
                writer.write(GSON.toJson(
                        new DatabaseConfiguration("mongodb://localhost:27017", "rojo", "localhost", "", 6379)));
            } catch (IOException e) {
                logger.error("Failed to write base config.", e);

                return new DatabaseConfiguration("mongodb://localhost:27017", "rojo", "localhost", "", 6379);
            }
        }

        try (FileReader reader = new FileReader("bootstrap.json")) {
            return GSON.fromJson(reader, DatabaseConfiguration.class);
        } catch (IOException e) {
            logger.error("Failed to read bootstrap.json. Falling back to defaults.", e);

            return new DatabaseConfiguration("mongodb://localhost:27017", "rojo", "localhost", "", 6379);
        }
    }

    private static PrimaryConfiguration loadPrimaryConfig(MongoCollection<Document> collection) {
        Document doc = collection.find(new Document("_id", "primary")).first();
        if (doc == null) {
            collection.insertOne(new Document("_id", "primary")
                    .append("commandPrefix", "!")
                    .append("debug", false)
                    .append("maxWorkers", 5)
                    .append("token", "<insert_token>"));
            return new PrimaryConfiguration("!", false, 5, "<insert_token>");
        }
        return new PrimaryConfiguration(
                doc.getString("commandPrefix"),
                doc.getBoolean("debug", false),
                doc.getInteger("maxWorkers", 5),
                doc.getString("token"));
    }

    private static ServiceConfiguration loadServiceConfig(MongoCollection<Document> collection) {
        Document doc = collection.find(new Document("_id", "service")).first();
        if (doc == null) {
            collection.insertOne(new Document("_id", "service").append("disabledServices", new ArrayList<>()));
            return new ServiceConfiguration(new ArrayList<>());
        }
        return new ServiceConfiguration(doc.getList("disabledServices", String.class));
    }
}
