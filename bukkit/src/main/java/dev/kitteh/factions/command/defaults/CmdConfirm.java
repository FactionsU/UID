package dev.kitteh.factions.command.defaults;

import com.google.common.cache.Cache;
import com.google.common.cache.CacheBuilder;
import dev.kitteh.factions.FPlayer;
import dev.kitteh.factions.command.Cloudy;
import dev.kitteh.factions.command.Cmd;
import dev.kitteh.factions.command.Sender;
import dev.kitteh.factions.config.Confs;
import dev.kitteh.factions.util.Permission;
import dev.kitteh.factions.util.TriConsumer;
import org.incendo.cloud.Command;
import org.incendo.cloud.CommandManager;
import org.incendo.cloud.context.CommandContext;
import org.incendo.cloud.minecraft.extras.MinecraftHelp;
import org.incendo.cloud.parser.standard.StringParser;
import org.jspecify.annotations.NullMarked;

import java.text.DecimalFormat;
import java.time.Duration;
import java.time.temporal.ChronoUnit;
import java.util.Random;
import java.util.UUID;
import java.util.function.Consumer;

@NullMarked
public class CmdConfirm implements Cmd {
    private static final Cache<UUID, Conf> cache = CacheBuilder.newBuilder()
            .expireAfterWrite(Duration.of(1, ChronoUnit.MINUTES))
            .build();

    private record Conf(String code, Consumer<FPlayer> consumer) {
    }

    private static final Random random = new Random();
    private static final DecimalFormat decimalFormat = new DecimalFormat("00000");

    public static String add(FPlayer fPlayer, Consumer<FPlayer> consumer) {
        String code = decimalFormat.format(random.nextInt(100000));
        cache.put(fPlayer.uniqueId(), new Conf(code, consumer));
        return Cmd.rootCommand() +
                " " +
                Confs.tl().commands().confirm().getFirstAlias() +
                " " +
                code;
    }

    @Override
    public TriConsumer<CommandManager<Sender>, Command.Builder<Sender>, MinecraftHelp<Sender>> consumer() {
        return (manager, builder, _) -> {
            var confirm = Confs.tl().commands().confirm();
            manager.command(
                    builder.literal(confirm.getFirstAlias(), confirm.getSecondaryAliases())
                            .commandDescription(Cloudy.desc(confirm.getDescription()))
                            .permission(builder.commandPermission().and(Cloudy.hasPermission(Permission.CONFIRM).and(Cloudy.isPlayer())))
                            .required("confirmation-string", StringParser.stringParser())
                            .handler(this::handle)
            );
        };
    }

    private void handle(CommandContext<Sender> context) {
        FPlayer sender = ((Sender.Player) context.sender()).fPlayer();

        String string = context.get("confirmation-string");

        Conf conf = cache.getIfPresent(sender.uniqueId());
        if (conf == null) {
            sender.sendRichMessage(Confs.tl().commands().confirm().getNotFound());
            return;
        }

        if (conf.code.equals(string)) {
            cache.invalidate(sender.uniqueId());
            conf.consumer.accept(sender);
        } else {
            sender.sendRichMessage(Confs.tl().commands().confirm().getInvalid());
        }
    }
}
