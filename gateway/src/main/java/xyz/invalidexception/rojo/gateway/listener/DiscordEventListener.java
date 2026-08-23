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

package xyz.invalidexception.rojo.gateway.listener;

import com.google.gson.Gson;
import net.dv8tion.jda.api.events.guild.GuildJoinEvent;
import net.dv8tion.jda.api.events.guild.GuildLeaveEvent;
import net.dv8tion.jda.api.events.guild.member.GuildMemberJoinEvent;
import net.dv8tion.jda.api.events.guild.member.GuildMemberRemoveEvent;
import net.dv8tion.jda.api.events.guild.member.GuildMemberUpdateEvent;
import net.dv8tion.jda.api.events.guild.update.GuildUpdateBoostCountEvent;
import net.dv8tion.jda.api.events.message.MessageDeleteEvent;
import net.dv8tion.jda.api.events.message.MessageReceivedEvent;
import net.dv8tion.jda.api.events.message.MessageUpdateEvent;
import net.dv8tion.jda.api.events.message.react.MessageReactionAddEvent;
import net.dv8tion.jda.api.events.message.react.MessageReactionRemoveEvent;
import net.dv8tion.jda.api.hooks.ListenerAdapter;
import net.dv8tion.jda.api.interactions.commands.OptionType;
import net.dv8tion.jda.api.interactions.commands.build.OptionData;
import org.jetbrains.annotations.NotNull;
import xyz.invalidexception.rojo.common.event.impl.RojoMessageDeleteEvent;
import xyz.invalidexception.rojo.common.event.impl.RojoMessageUpdateEvent;
import xyz.invalidexception.rojo.common.event.impl.RojoNewMessageEvent;
import xyz.invalidexception.rojo.gateway.GatewayService;

public class DiscordEventListener extends ListenerAdapter {

    private static final Gson gson = new Gson();

    @Override
    public void onMessageReceived(MessageReceivedEvent event) {
        if (event.getAuthor().isBot()) {
            return;
        }

        RojoNewMessageEvent messageEvent = new RojoNewMessageEvent(
                event.getChannel().getId(),
                event.getGuild().getId(),
                event.getAuthor().getId(),
                event.getMessageId(),
                event.getMessage().getContentRaw());

        GatewayService.getJedis().rpush("discord:event:message", gson.toJson(messageEvent));
    }

    @Override
    public void onMessageUpdate(MessageUpdateEvent event) {
        RojoMessageUpdateEvent messageEvent = new RojoMessageUpdateEvent(
                event.getChannel().getId(),
                event.getGuild().getId(),
                event.getAuthor().getId(),
                event.getMessageId(),
                event.getMessage().getContentRaw());

        GatewayService.getJedis().rpush("discord:event:message:update", gson.toJson(messageEvent));
    }

    @Override
    public void onMessageDelete(MessageDeleteEvent event) {
        RojoMessageDeleteEvent messageEvent = new RojoMessageDeleteEvent(
                event.getChannel().getId(), event.getGuild().getId(), event.getMessageId());

        GatewayService.getJedis().rpush("discord:event:message:delete", gson.toJson(messageEvent));
    }

    @Override
    public void onMessageReactionAdd(@NotNull MessageReactionAddEvent event) {
        super.onMessageReactionAdd(event);
    }

    @Override
    public void onMessageReactionRemove(@NotNull MessageReactionRemoveEvent event) {
        super.onMessageReactionRemove(event);
    }

    @Override
    public void onGuildJoin(@NotNull GuildJoinEvent event) {
        super.onGuildJoin(event);
    }

    @Override
    public void onGuildLeave(@NotNull GuildLeaveEvent event) {
        super.onGuildLeave(event);
    }

    @Override
    public void onGuildMemberJoin(@NotNull GuildMemberJoinEvent event) {
        super.onGuildMemberJoin(event);
    }

    @Override
    public void onGuildMemberUpdate(@NotNull GuildMemberUpdateEvent event) {
        super.onGuildMemberUpdate(event);
    }

    @Override
    public void onGuildMemberRemove(@NotNull GuildMemberRemoveEvent event) {
        super.onGuildMemberRemove(event);
    }

    @Override
    public void onGuildUpdateBoostCount(@NotNull GuildUpdateBoostCountEvent event) {
        super.onGuildUpdateBoostCount(event);
    }
}
