package dev.kitteh.factions.util;

import org.bukkit.command.CommandSender;
import org.jetbrains.annotations.ApiStatus;
import org.jspecify.annotations.NullMarked;

@ApiStatus.AvailableSince("4.0.0")
@NullMarked
public enum Permission {
    MANAGE_SAFE_ZONE("managesafezone"),
    MANAGE_WAR_ZONE("managewarzone"),
    ADMIN("admin"),
    AHOME("ahome"),
    ANNOUNCE("announce"),
    AUTOCLAIM("autoclaim"),
    AUTO_LEAVE_BYPASS("autoleavebypass"),
    AUTOSAVE("autosave"),
    BAN("ban"),
    BYPASS("bypass"),
    CHAT("chat"),
    CHATSPY("chatspy"),
    CLAIM("claim"),
    CLAIM_FILL("claim.fill"),
    CLAIM_RADIUS("claim.radius"),
    CONFIRM("confirm"),
    COORDS("coords"),
    CREATE("create"),
    DEFAULTRANK("defaultrank"),
    DEINVITE("deinvite"),
    DELHOME("delhome"),
    DESCRIPTION("description"),
    DISBAND("disband"),
    DISBAND_ANY("disband.any"),
    DTR("dtr"),
    DTR_ANY("dtr.any"),
    DUES("dues"),
    FLY("fly"),
    FLY_AUTO("fly.auto"),
    FLY_WILDERNESS("fly.wilderness"),
    FLY_SAFEZONE("fly.safezone"),
    FLY_WARZONE("fly.warzone"),
    FLY_TRAILS("fly.trails"),
    FORCE_JOIN("force.join"),
    FORCE_ROLE("force.role"),
    @ApiStatus.AvailableSince("4.7.3")
    GET("get"),
    GRACE_VIEW("grace.view"),
    GRACE_SET("grace.set"),
    @Deprecated(forRemoval = true, since = "4.6.1")
    @ApiStatus.ScheduledForRemoval(inVersion = "5.0.0")
    HELP("help"),
    HOME("home"),
    INVITE("invite"),
    JOIN("join"),
    KICK("kick"),
    KICK_ANY("kick.any"),
    LEAVE("leave"),
    LINK("link"),
    LIST("list"),
    LISTCLAIMS("listclaims"),
    LISTCLAIMS_OTHER("listclaims.other"),
    MAP("map"),
    MAP_AUTO("map.auto"),
    @Deprecated(forRemoval = true, since = "4.6.1")
    @ApiStatus.ScheduledForRemoval(inVersion = "5.0.0")
    MAPHEIGHT("mapheight"),
    MODIFY_DTR("modifydtr"),
    MODIFY_POWER("modifypower"),
    MONEY_BALANCE("money.balance"),
    MONEY_BALANCE_ANY("money.balance.any"),
    MONEY_DEPOSIT("money.deposit"),
    MONEY_WITHDRAW("money.withdraw"),
    MONEY_WITHDRAW_ANY("money.withdraw.any"),
    MONEY_F2F("money.f2f"),
    MONEY_F2P("money.f2p"),
    MONEY_MODIFY("money.modify"),
    MONITOR_LOGINS("monitorlogins"),
    NO_BOOM("noboom"),
    OPEN("open"),
    SET_PEACEFUL("setpeaceful"),
    SET_PERMANENT("setpermanent"),
    SET_PERMANENTPOWER("setpermanentpower"),
    SET_RENT_EXEMPT("setrentexempt"),
    SHOW_INVITES("showinvites"),
    PERMISSIONS("permissions"),
    POWERBOOST("powerboost"),
    POWER("power"),
    POWER_ANY("power.any"),
    PROMOTE("promote"),
    RELATION("relation"),
    RELOAD("reload"),
    RENT("rent"),
    SAVE("save"),
    SETHOME("sethome"),
    SET_EXPLOSIONS("admin.set.explosions"),
    SHOW("show"),
    SHOW_BYPASS_EXEMPT("show.bypassexempt"),
    STATUS("status"),
    STUCK("stuck"),
    TAG("tag"),
    TITLE("title"),
    TITLE_COLOR("title.color"),
    TNT_INFO("tnt.info"),
    TNT_DEPOSIT("tnt.deposit"),
    TNT_WITHDRAW("tnt.withdraw"),
    TNT_FILL("tnt.fill"),
    TNT_SIPHON("tnt.siphon"),
    TNT_MODIFY("tnt.modify"),
    UNCLAIM("unclaim"),
    UNCLAIM_FILL("unclaim.fill"),
    UNCLAIM_ALL("unclaimall"),
    SCOREBOARD("scoreboard"),
    SEECHUNK("seechunk"),
    SETWARP("setwarp"),
    SHIELD("shield"),
    TOP("top"),
    VAULT("vault"),
    @Deprecated(forRemoval = true, since = "4.6.1")
    @ApiStatus.ScheduledForRemoval(inVersion = "5.0.0")
    SETMAXVAULTS("setmaxvaults"),
    NEAR("near"),
    WARP("warp"),
    UPDATES("updates"),
    DEBUG("debug"),
    UPGRADES("upgrades"),
    UPGRADES_MANAGE("upgrades.manage"),
    WARMUP_EXEMPT("warmups.exempt");

    @Deprecated(forRemoval = true, since = "4.6.1")
    @ApiStatus.ScheduledForRemoval(inVersion = "5.0.0")
    public final String node;

    Permission(final String node) {
        this.node = "factions." + node;
    }

    @Override
    public String toString() {
        return this.node;
    }

    public boolean has(CommandSender sender) {
        return sender.hasPermission(node);
    }
}
