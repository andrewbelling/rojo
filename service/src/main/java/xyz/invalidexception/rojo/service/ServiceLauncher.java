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

import java.util.List;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import xyz.invalidexception.rojo.common.event.AbstractEvent;
import xyz.invalidexception.rojo.common.event.EventRegistry;

public class ServiceLauncher {
    static Logger logger = LoggerFactory.getLogger(ServiceLauncher.class);

    /**
     * ok so basically i made this after i realized it was really REALLLLLY a pain in the ass to implemeent logic over and over and ober again for each service.
     */
    public static void launch(RojoService service) {

        if (service.getGlobalConfiguration().service().disabledServices().contains(service.manifest.name())) {
            logger.info("Service '{}' is disabled.", service.manifest.name());
            return;
        }

        service.start();

        Runtime.getRuntime().addShutdownHook(new Thread(() -> {
            logger.info("Stopping service '{}'.", service.manifest.name());
            service.stop();
            service.running.set(false);
        }));

        while (service.running.get()) {
            List<String> response =
                    service.jedis.blpop(2, EventRegistry.getEventMap().keySet().toArray(new String[0]));

            if (response == null || response.size() < 2) {
                continue;
            }

            String queue = response.get(0);
            String json = response.get(1);

            Class<? extends AbstractEvent> eventClass =
                    EventRegistry.getEventMap().get(queue);

            if (eventClass == null) {
                continue;
            }

            AbstractEvent event = service.gson.fromJson(json, eventClass);

            service.handleEvent(event);
        }
    }
}
