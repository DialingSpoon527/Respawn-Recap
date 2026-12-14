package net.dialingspoon.respawnrecap.fabric;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import net.dialingspoon.respawnrecap.client.RespawnRecapConfigScreen;

public final class ModMenuCompat implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return RespawnRecapConfigScreen::new;
    }
}
