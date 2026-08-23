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

package xyz.invalidexception.rojo.service.command.impl;

import lombok.Getter;
import xyz.invalidexception.rojo.common.message.RojoMessage;
import xyz.invalidexception.rojo.service.command.Command;

@Getter
public abstract class TextCommand extends Command {
    String name;
    String displayName;
    String description;

    public TextCommand(String name, String displayName, String description) {
        super(name, displayName, description);
        this.description = description;
        this.name = name;
        this.displayName = displayName;
    }


    public abstract void execute(RojoMessage message);
}
