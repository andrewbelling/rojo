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

package xyz.invalidexception.rojo.common.outbound;

import java.util.ArrayList;
import java.util.List;
import lombok.AllArgsConstructor;
import lombok.Getter;
import lombok.Setter;

@Getter
@Setter
public class OutboundEmbed {

    private String channelId;
    private String guildId;

    private String title;
    private String description;
    private String url;
    /// HEX COLOR!!!
    private Integer color;

    private Footer footer;
    private Thumbnail thumbnail;
    private Image image;
    private Author author;
    private List<Field> fields = new ArrayList<>();

    public void addField(String name, String value, boolean inline) {
        this.fields.add(new Field(name, value, inline));
    }

    @Getter
    @Setter
    @AllArgsConstructor
    public static class Footer {
        private String text;
        private String iconUrl;
    }

    @Getter
    @Setter
    @AllArgsConstructor
    public static class Thumbnail {
        private String url;
    }

    @Getter
    @Setter
    @AllArgsConstructor
    public static class Image {
        private String url;
    }

    @Getter
    @Setter
    @AllArgsConstructor
    public static class Author {
        private String name;
        private String url;
        private String iconUrl;
    }

    @Getter
    @Setter
    @AllArgsConstructor
    public static class Field {
        private String name;
        private String value;
        private boolean inline;
    }
}
