package io.github.kurrycat.mpkmod.compatibility.fabric_26_4;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.vertex.PoseStack;
import com.viaversion.viafabricplus.ViaFabricPlus;
import com.viaversion.viafabricplus.api.ViaFabricPlusAPI;
import io.github.kurrycat.mpkmod.compatibility.API;
import io.github.kurrycat.mpkmod.compatibility.MCClasses.KeyBinding;
import io.github.kurrycat.mpkmod.compatibility.fabric_26_4.network.DataCustomPayload;
import io.github.kurrycat.mpknetapi.common.network.packet.MPKPacket;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayConnectionEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.VanillaHudElements;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.SharedConstants;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.KeyMapping.Category;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.Identifier;
import java.util.HashMap;
import java.util.Map;

public class MPKMod implements ModInitializer {
    public static final MPKMod INSTANCE = new MPKMod();
    public static Map<String, net.minecraft.client.KeyMapping> keyBindingMap = new HashMap<>();
    public final EventHandler eventHandler = new EventHandler();
    public PoseStack matrixStack;
    public static final Category KEYBINDING_CATEGORY = Category.register(Identifier.fromNamespaceAndPath(API.MODID, "mpkmod_2"));

    @Override
    public void onInitialize() {
        // This code runs as soon as Minecraft is in a mod-load-ready state.
        // However, some things (like resources) may still be uninitialized.
        API.LOGGER.info("Loading " + API.NAME + " " + API.VERSION);
        API.preInit(getClass());
        registerKeybindingsFromGUIs();

        HudElementRegistry.attachElementBefore(VanillaHudElements.PLAYER_LIST, Identifier.fromNamespaceAndPath(API.MODID, "hud_layer"), eventHandler::onInGameOverlayRender);
        ClientTickEvents.START_CLIENT_TICK.register(eventHandler::onClientTickStart);
        ClientTickEvents.END_CLIENT_TICK.register(eventHandler::onClientTickEnd);
        ClientPlayConnectionEvents.JOIN.register(eventHandler::onServerConnect);
        ClientPlayConnectionEvents.DISCONNECT.register(eventHandler::onServerDisconnect);

        // TODO: Temporary disabled due to Fabric API changes (something broke)
        /*DataCustomPayload.registerServerboundPayload();
        ClientPlayNetworking.registerGlobalReceiver(DataCustomPayload.registerClientboundPayload(), ((payload, context) -> {
            MPKPacket packet = MPKPacket.handle(API.PACKET_LISTENER_CLIENT, payload.data(), null);
            if (packet != null) {
                API.Events.onPluginMessage(packet);
            }
        }));*/


        if (!FabricLoader.getInstance().isModLoaded("viafabricplus")) return;

        ViaFabricPlusAPI platform = ViaFabricPlus.api();

        platform.addChangeProtocolVersionListener((oldVersion, newVersion) -> {
            String newVersionName = newVersion.getName();

            io.github.kurrycat.mpkmod.compatibility.MCClasses.Minecraft.vfpVersion = (
                    newVersionName.equals(io.github.kurrycat.mpkmod.compatibility.MCClasses.Minecraft.version)
                            ? null
                            : newVersionName
            );
        });
    }

    private void registerKeybindingsFromGUIs() {
        API.guiScreenMap.forEach((id, guiScreen) -> {
            if (guiScreen.shouldCreateKeyBind())
                registerKeyBinding(id);
        });

        API.keyBindingMap.forEach((id, consumer) -> registerKeyBinding(id));
        keyBindingMap.forEach((id, key) -> KeyMappingHelper.registerKeyMapping(key));
    }

    public void registerKeyBinding(String id) {
        net.minecraft.client.KeyMapping keyBinding = new net.minecraft.client.KeyMapping(
                API.MODID + ".key." + id + ".desc",
                InputConstants.UNKNOWN.getValue(),
                KEYBINDING_CATEGORY
        );

        keyBindingMap.put(id, keyBinding);
    }

    public void init() {
        API.LOGGER.info(API.COMPATIBILITY_MARKER, "Registering compatibility functions...");
        API.registerFunctionHolder(new FunctionCompatibility());
        API.LOGGER.info(API.COMPATIBILITY_MARKER, "Registered compatibility functions.");

        registerKeyBindings();
        API.init(SharedConstants.getCurrentVersion().name());

        API.Events.onLoadComplete();
    }

    private void registerKeyBindings() {
        for (KeyMapping k : Minecraft.getInstance().options.keyMappings) {
            new KeyBinding(
                    () -> k.getTranslatedKeyMessage().getString(),
                    k.getName(),
                    k::isDown
            );
        }

        API.LOGGER.info(API.COMPATIBILITY_MARKER, "Registered {} Keybindings", KeyBinding.getKeyMap().size());
    }
}
