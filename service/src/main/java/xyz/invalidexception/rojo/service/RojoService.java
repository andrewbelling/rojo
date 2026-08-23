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

package xyz.invalidexception.rojo.service;

import com.google.gson.Gson;
import java.util.concurrent.atomic.AtomicBoolean;
import redis.clients.jedis.JedisPooled;
import xyz.invalidexception.rojo.common.ServiceManifest;
import xyz.invalidexception.rojo.common.configuration.GlobalConfiguration;
import xyz.invalidexception.rojo.common.event.AbstractEvent;

public abstract class RojoService {

    public final ServiceManifest manifest;

    public final AtomicBoolean running;

    public final Gson gson;
    public final JedisPooled jedis;

    public RojoService(ServiceManifest manifest) {
        this.manifest = manifest;
        this.running = new AtomicBoolean(true);
        this.gson = new Gson();
        this.jedis = new JedisPooled(
                System.getenv().getOrDefault("REDIS_HOST", "localhost"),
                Integer.parseInt(System.getenv().getOrDefault("REDIS_PORT", "6379")));
    }

    public abstract void start();

    public abstract void stop();

    public abstract void handleEvent(AbstractEvent event);

    public GlobalConfiguration getGlobalConfiguration() {
        String configJson = jedis.get("global:config");
        if (configJson == null) {
            throw new RuntimeException("Seems like the configuration service isn't running... weird!");
        }

        return gson.fromJson(configJson, GlobalConfiguration.class);
    }
}
