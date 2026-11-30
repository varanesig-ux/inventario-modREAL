package it.example.inventario;

import com.mojang.brigadier.context.CommandContext;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.EntityArgument;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.Container;
import net.minecraft.world.entity.player.Inventory;
import net.minecraft.world.item.ItemStack;
import net.minecraft.ChatFormatting;

/**
 * /inventario <giocatore>             -> inventario, armatura e mano secondaria
 * /inventario <giocatore> enderchest  -> contenuto dell'Ender Chest
 *
 * Solo per operatori (livello "gamemaster"). Funziona lato server.
 */
public class InventarioMod implements ModInitializer {

    @Override
    public void onInitialize() {
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) ->
            dispatcher.register(
                Commands.literal("inventario")
                    .requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
                    .then(Commands.argument("giocatore", EntityArgument.player())
                        .executes(ctx -> mostraInventario(ctx))
                        .then(Commands.literal("enderchest")
                            .executes(ctx -> mostraEnderChest(ctx))))
            )
        );
    }

    private static int mostraInventario(CommandContext<CommandSourceStack> ctx) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        CommandSourceStack src = ctx.getSource();
        ServerPlayer target = EntityArgument.getPlayer(ctx, "giocatore");
        Inventory inv = target.getInventory();

        src.sendSuccess(() -> Component.literal("=== Inventario di " + target.getName().getString() + " ===")
                .withStyle(ChatFormatting.GOLD, ChatFormatting.BOLD), false);

        int totale = 0;
        totale += sezione(src, "Hotbar", inv, 0, 9);
        totale += sezione(src, "Zaino", inv, 9, 36);
        totale += sezione(src, "Armatura", inv, 36, 40);
        totale += sezione(src, "Mano secondaria", inv, 40, 41);

        final int tot = totale;
        src.sendSuccess(() -> Component.literal("Slot occupati: " + tot + "/41").withStyle(ChatFormatting.GREEN), false);
        return totale;
    }

    private static int mostraEnderChest(CommandContext<CommandSourceStack> ctx) throws com.mojang.brigadier.exceptions.CommandSyntaxException {
        CommandSourceStack src = ctx.getSource();
        ServerPlayer target = EntityArgument.getPlayer(ctx, "giocatore");
        Container ender = target.getEnderChestInventory();

        src.sendSuccess(() -> Component.literal("=== Ender Chest di " + target.getName().getString() + " ===")
                .withStyle(ChatFormatting.DARK_PURPLE, ChatFormatting.BOLD), false);

        int totale = 0;
        for (int i = 0; i < ender.getContainerSize(); i++) {
            ItemStack s = ender.getItem(i);
            if (s.isEmpty()) continue;
            totale++;
            riga(src, i, s);
        }
        if (totale == 0) {
            src.sendSuccess(() -> Component.literal("L'Ender Chest è vuota.").withStyle(ChatFormatting.GRAY), false);
        }
        return totale;
    }

    /** Stampa sempre l'intestazione della sezione, poi gli oggetti (o "vuota"). Restituisce gli slot occupati. */
    private static int sezione(CommandSourceStack src, String titolo, Container c, int da, int a) {
        src.sendSuccess(() -> Component.literal("-- " + titolo + " --").withStyle(ChatFormatting.YELLOW), false);
        int n = 0;
        for (int i = da; i < a && i < c.getContainerSize(); i++) {
            ItemStack s = c.getItem(i);
            if (s.isEmpty()) continue;
            n++;
            riga(src, i, s);
        }
        if (n == 0) {
            src.sendSuccess(() -> Component.literal("  (vuota)").withStyle(ChatFormatting.GRAY), false);
        }
        return n;
    }

    private static void riga(CommandSourceStack src, int slot, ItemStack s) {
        Component riga = Component.literal("  [" + slot + "] ")
                .withStyle(ChatFormatting.DARK_GRAY)
                .append(Component.literal(s.getCount() + "x ").withStyle(ChatFormatting.WHITE))
                .append(s.getHoverName().copy().withStyle(ChatFormatting.AQUA));
        src.sendSuccess(() -> riga, false);
    }
}
