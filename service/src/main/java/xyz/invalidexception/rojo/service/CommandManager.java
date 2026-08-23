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


import xyz.invalidexception.rojo.service.command.Command;
import xyz.invalidexception.rojo.service.command.impl.TextCommand;

import java.util.HashMap;
import java.util.Map;

public class CommandManager {
    private static CommandManager INSTANCE;

    public CommandManager() {
        INSTANCE = this;
    }

    public static CommandManager getInstance() {
        if(INSTANCE == null) {
            new CommandManager();
        }
        return INSTANCE;
    }

    private final Map<String, Command> commands = new HashMap<>();


    public Map<String, Command> getCommands() {
        return commands;
    }

    public void registerCommand(Command command) {
        if(command instanceof TextCommand) {
            commands.put(command.getName(), command);
            return;
        }
    }
}
