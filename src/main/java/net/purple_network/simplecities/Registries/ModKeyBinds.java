package net.purple_network.simplecities.Registries;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.network.PacketDistributor;
import net.purple_network.simplecities.Simplecities;
import net.purple_network.simplecities.network.guild_packet.AskForGuiPacket;
import org.lwjgl.glfw.GLFW;

@EventBusSubscriber(modid = Simplecities.MOD_ID, value = Dist.CLIENT)
public class ModKeyBinds {

    public static final KeyMapping OPEN_CITY_GUI = new KeyMapping(
            "key.scities.open_city_gui",
            GLFW.GLFW_KEY_C,
            "key.categories.scities"
    );

    @SubscribeEvent
    public static void onRegisterKeyBind(RegisterKeyMappingsEvent event){
        //event.register();
        event.register(OPEN_CITY_GUI);
    }

    @SubscribeEvent
    public static void onKeyInput(InputEvent.Key event) {
        if (Minecraft.getInstance().level == null) return;
        if(OPEN_CITY_GUI.consumeClick()){
                    PacketDistributor.sendToServer(new AskForGuiPacket("city"));
        }

        }
}

