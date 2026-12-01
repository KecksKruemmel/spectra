package de.keckskruemmel.spectra.client;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;

import de.keckskruemmel.spectra.client.gui.ClientConfigScreen;

/** Opens the settings screen from the Mod Menu list. Only loaded when Mod Menu is installed. */
public class SpectraModMenu implements ModMenuApi {
	@Override
	public ConfigScreenFactory<?> getModConfigScreenFactory() {
		return ClientConfigScreen::new;
	}
}
