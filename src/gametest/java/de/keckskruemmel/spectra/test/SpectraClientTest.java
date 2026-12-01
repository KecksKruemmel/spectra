package de.keckskruemmel.spectra.test;

import net.minecraft.core.BlockPos;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;

import de.keckskruemmel.spectra.block.PhotonLampBlock;
import de.keckskruemmel.spectra.client.config.ClientConfig;
import de.keckskruemmel.spectra.client.gui.ClientConfigScreen;

public class SpectraClientTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			TestServerContext server = world.getServer();
			buildScene(server);
			context.waitTicks(100);
			checkLogic(context, server);
			look(context, server, "4.5 102 2.5", "12 100.5 0");
			context.takeScreenshot("bounce_high");

			context.runOnClient(client -> ClientConfig.BOUNCE_QUALITY.set(4));
			context.waitTicks(80);
			context.takeScreenshot("bounce_ultra");

			context.runOnClient(client -> ClientConfig.BOUNCE_QUALITY.set(0));
			context.waitTicks(40);
			context.takeScreenshot("bounce_off");
			context.runOnClient(client -> ClientConfig.BOUNCE_QUALITY.set(3));

			look(context, server, "7 102 17", "7 100.5 22");
			context.takeScreenshot("showcase");
			look(context, server, "6 103 14", "6 100.5 26");
			context.takeScreenshot("showcase_far");

			context.setScreen(() -> new ClientConfigScreen(null));
			context.waitTicks(10);
			context.takeScreenshot("config_screen");
			context.setScreen(() -> null);
		}
	}

	private static void checkLogic(ClientGameTestContext context, TestServerContext server) {
		expectLamp(context, server, 15, "lamp lights up from an emitter beam");
		server.runCommand("setblock 3 101 30 minecraft:redstone_block");
		context.waitTicks(40);
		expectLamp(context, server, 0, "powered light gate blocks the beam");
		server.runCommand("setblock 3 101 30 minecraft:air");
		context.waitTicks(40);
		expectLamp(context, server, 15, "gate opens again without power");
		server.runCommand("setblock 0 99 30 minecraft:stone");
		context.waitTicks(40);
		expectLamp(context, server, 0, "emitter without redstone is dark");
		server.runCommand("setblock 0 99 30 minecraft:redstone_block");
		context.waitTicks(40);
		expectLamp(context, server, 15, "emitter works again when powered");
	}

	private static void expectLamp(ClientGameTestContext context, TestServerContext server, int expected, String what) {
		context.waitTicks(20);
		int level = server.computeOnServer(minecraft -> minecraft.overworld().getBlockState(new BlockPos(6, 100, 30)).getValue(PhotonLampBlock.LEVEL));
		if (level != expected) {
			throw new AssertionError(what + ": expected lamp level " + expected + " but was " + level);
		}
	}

	private static void look(ClientGameTestContext context, TestServerContext server, String from, String at) {
		server.runCommand("tp @p " + from + " facing " + at);
		context.waitTicks(10);
	}

	private static void buildScene(TestServerContext server) {
		String[] commands = {
				"time set noon",
				"weather clear",
				"gamemode creative",
				"fill -12 99 -12 20 99 40 minecraft:stone",
				"fill -12 100 -12 20 112 40 minecraft:air",
				"fill 12 100 -6 12 104 6 minecraft:white_concrete",
				"fill 6 100 -4 12 104 -4 minecraft:lime_wool",
				"fill 6 100 4 12 104 4 minecraft:red_wool",
				"setblock 0 100 0 spectra:solar_collector[facing=east]",
				
				"setblock 0 100 20 spectra:spectral_emitter[facing=south,mode=ultraviolet]",
				"setblock 0 99 21 minecraft:redstone_block",
				"setblock 0 100 22 spectra:beam_splitter[rotation=1]",
				"setblock 1 100 22 spectra:dichroic_mirror[filter=infrared,rotation=2]",
				"setblock 2 100 22 spectra:beam_amplifier",
				"setblock 3 100 22 spectra:light_gate",
				"setblock 4 100 22 spectra:photon_lamp[level=15]",
				"setblock 5 100 22 spectra:grow_lamp[lit=true]",
				"setblock 6 100 22 spectra:brass_block",
				"setblock 7 100 22 spectra:optical_glass",
				"setblock 8 100 22 spectra:quartz_prism",
				"setblock 9 100 22 spectra:brass_mirror[rotation=1]",
				"setblock 10 100 22 spectra:spectral_lens[filter=infrared]",
				"setblock 11 100 22 spectra:optical_sensor[mode=ultraviolet]",
				"setblock 12 100 22 spectra:solar_collector",
				"setblock 0 100 30 spectra:spectral_emitter[facing=east,mode=white]",
				"setblock 0 99 30 minecraft:redstone_block",
				"setblock 3 100 30 spectra:light_gate",
				"setblock 6 100 30 spectra:photon_lamp",
		};
		for (String command : commands) {
			server.runCommand(command);
		}
	}
}
