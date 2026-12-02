package de.keckskruemmel.spectra.test;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

import com.mojang.blaze3d.pipeline.RenderTarget;
import net.minecraft.client.Screenshot;
import net.minecraft.core.BlockPos;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.loader.api.FabricLoader;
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
			context.waitTicks(40);
			grab(context, "shader_default");

			context.runOnClient(client -> ClientConfig.SHADER_DEBUG.set(3));
			context.waitTicks(10);
			grab(context, "shader_debug_world");
			context.runOnClient(client -> ClientConfig.SHADER_DEBUG.set(2));
			context.waitTicks(10);
			grab(context, "shader_debug_depth");
			context.runOnClient(client -> ClientConfig.SHADER_DEBUG.set(0));

			context.runOnClient(client -> ClientConfig.SHADER_QUALITY.set(5));
			context.waitTicks(20);
			grab(context, "shader_ultra");
			context.runOnClient(client -> ClientConfig.SHADER_QUALITY.set(3));

			context.runOnClient(client -> ClientConfig.SHADER.set(false));
			context.waitTicks(80);
			context.takeScreenshot("overlay_fallback");
			context.runOnClient(client -> ClientConfig.SHADER.set(true));

			look(context, server, "7 102 17", "7 100.5 22");
			context.takeScreenshot("showcase");
			look(context, server, "6 103 14", "6 100.5 26");
			context.takeScreenshot("showcase_far");

			look(context, server, "6 103 14", "6 100.5 26");
			for (String preset : ClientConfigScreen.presetNames()) {
				ClientConfigScreen.applyPreset(preset);
				context.waitTicks(30);
				context.takeScreenshot("preset_" + preset);
			}
			ClientConfigScreen.applyPreset("cinematic");
			server.runCommand("time set 2200");
			look(context, server, "6 101 14", "40 118 14");
			context.waitTicks(20);
			context.takeScreenshot("fx_sun");
			server.runCommand("weather rain");
			look(context, server, "6 103 14", "6 100.5 26");
			context.waitTicks(160);
			context.takeScreenshot("fx_rain");
			look(context, server, "20 102 14", "10 101 14");
			context.takeScreenshot("fx_prism");
			server.runCommand("weather clear");
			server.runCommand("time set noon");
			ClientConfigScreen.applyPreset("spectra");
			for (int tab = 0; tab < ClientConfigScreen.tabCount(); tab++) {
				int index = tab;
				context.setScreen(() -> new ClientConfigScreen(null, index));
				if (tab == 3) {
					context.waitTicks(4);
					context.takeScreenshot("config_enter");
				}
				context.waitTicks(30);
				context.takeScreenshot("config_tab_" + tab);
			}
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
		context.waitTicks(100);
		boolean stoneLeft = server.computeOnServer(minecraft -> !minecraft.overworld().getBlockState(new BlockPos(6, 100, 34)).isAir());
		if (stoneLeft) {
			throw new AssertionError("amplified beam did not break the stone block");
		}
		boolean weakStoneLeft = server.computeOnServer(minecraft -> !minecraft.overworld().getBlockState(new BlockPos(6, 100, 38)).isAir());
		if (!weakStoneLeft) {
			throw new AssertionError("a single amplifier is too weak to cut stone");
		}
		boolean pigUnhurt = server.computeOnServer(minecraft -> minecraft.overworld().getEntitiesOfClass(net.minecraft.world.entity.LivingEntity.class,
				new net.minecraft.world.phys.AABB(4, 99, 33, 7, 102, 36)).stream().anyMatch(pig -> net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getKey(pig.getType()).getPath().equals("pig") && pig.getHealth() >= 20.0F));
		if (pigUnhurt) {
			throw new AssertionError("a tier 3 beam did not hurt the pig");
		}
		expectTimer(server, 5, 44, true, "timer behind an infrared filter fed with white light");
		expectTimer(server, 5, 47, false, "visible filter must stop an infrared beam");
		expectTimer(server, 2, 54, true, "fibre cable bends the beam to the timer");
		boolean cannonCut = server.computeOnServer(minecraft -> minecraft.overworld().getBlockState(new BlockPos(6, 100, 57)).isAir());
		if (!cannonCut) {
			throw new AssertionError("powered laser cannon did not cut the stone");
		}
		boolean control = server.computeOnServer(minecraft -> !minecraft.overworld().getBlockState(new BlockPos(6, 100, 36)).isAir());
		if (!control) {
			throw new AssertionError("block outside the beam disappeared");
		}
	}

	private static void expectTimer(TestServerContext server, int x, int z, boolean expected, String what) {
		boolean powered = server.computeOnServer(minecraft -> minecraft.overworld().getBlockState(new BlockPos(x, 100, z)).getValue(de.keckskruemmel.spectra.block.BeamTimerBlock.POWERED));
		if (powered != expected) {
			throw new AssertionError(what + ": timer powered=" + powered);
		}
	}

	private static void expectLamp(ClientGameTestContext context, TestServerContext server, int expected, String what) {
		context.waitTicks(20);
		int level = server.computeOnServer(minecraft -> minecraft.overworld().getBlockState(new BlockPos(6, 100, 30)).getValue(PhotonLampBlock.LEVEL));
		if (level != expected) {
			throw new AssertionError(what + ": expected lamp level " + expected + " but was " + level);
		}
	}

	// The regular screenshot is taken before post effects run, so read the main target after the frame instead.
	private static void grab(ClientGameTestContext context, String name) {
		context.runOnClient(client -> {
			//#if mc>=26.2
			RenderTarget target = client.gameRenderer.mainRenderTarget();
			//#else
			RenderTarget target = client.getMainRenderTarget();
			//#endif
			Path file = FabricLoader.getInstance().getGameDir().resolve("screenshots").resolve("post_" + name + ".png");
			Screenshot.takeScreenshot(target, image -> {
				try (image) {
					Files.createDirectories(file.getParent());
					image.writeToFile(file);
				} catch (IOException e) {
					throw new UncheckedIOException(e);
				}
			});
		});
		context.waitTicks(5);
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
				"setblock 3 100 30 spectra:light_gate[facing=east]",
				"setblock 6 100 30 spectra:photon_lamp[facing=west]",
				"setblock 0 100 34 spectra:spectral_emitter[facing=east,mode=white]",
				"setblock 0 99 34 minecraft:redstone_block",
				"setblock 2 100 34 spectra:beam_amplifier[facing=east]",
				"setblock 2 101 34 minecraft:redstone_block",
				"setblock 4 100 34 spectra:beam_amplifier[facing=east]",
				"setblock 4 101 34 minecraft:redstone_block",
				"summon minecraft:pig 5.5 100 34.5 {NoAI:1b,Health:20f}",
				"setblock 6 100 34 minecraft:stone",
				"setblock 0 100 38 spectra:spectral_emitter[facing=east,mode=white]",
				"setblock 0 99 38 minecraft:redstone_block",
				"setblock 2 100 38 spectra:beam_amplifier[facing=east]",
				"setblock 2 101 38 minecraft:redstone_block",
				"setblock 6 100 38 minecraft:stone",
				"setblock 6 100 36 minecraft:stone",
				"fill -12 99 41 20 99 60 minecraft:stone",
				"fill -12 100 41 20 112 60 minecraft:air",
				"setblock 0 100 44 spectra:spectral_emitter[facing=east,mode=white]",
				"setblock 0 99 44 minecraft:redstone_block",
				"setblock 2 100 44 spectra:filter_glass[filter=infrared]",
				"setblock 5 100 44 spectra:beam_timer[facing=west]",
				"setblock 0 100 47 spectra:spectral_emitter[facing=east,mode=infrared]",
				"setblock 0 99 47 minecraft:redstone_block",
				"setblock 2 100 47 spectra:filter_glass[filter=visible]",
				"setblock 5 100 47 spectra:beam_timer[facing=west]",
				"setblock 0 100 50 spectra:spectral_emitter[facing=east,mode=white]",
				"setblock 0 99 50 minecraft:redstone_block",
				"setblock 2 100 50 spectra:fibre_cable[facing=south]",
				"setblock 2 100 54 spectra:beam_timer[facing=north]",
				"setblock 0 100 57 spectra:spectral_emitter[facing=east,mode=white]",
				"setblock 0 99 57 minecraft:redstone_block",
				"setblock 2 100 57 spectra:laser_cannon[facing=east]",
				"setblock 2 101 57 minecraft:redstone_block",
				"setblock 6 100 57 minecraft:stone",
		};
		for (String command : commands) {
			server.runCommand(command);
		}
	}
}
