package dev.deanm.highlightmobs.client;

import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;

public final class HighlightMobsGameTest implements FabricClientGameTest {
	private static void check(boolean condition, String message) {
		if (!condition) {
			throw new AssertionError(message);
		}
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		HighlightMobsClient.CONFIG.clear();
		HighlightMobsClient.CONFIG.enabled = true;

		// Settings screen opens and renders every icon without a world.
		context.setScreen(() -> new HighlightMobsScreen(null));
		context.waitForScreen(HighlightMobsScreen.class);
		context.waitTicks(20);
		context.takeScreenshot("highlightmobs-settings");

		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			world.getServer().runCommand("summon minecraft:cow ~2 ~ ~");
			world.getServer().runCommand("summon minecraft:zombie ~-2 ~ ~");
			world.getServer().runCommand("summon minecraft:wolf ~ ~ ~2");
			context.setScreen(() -> null);
			context.waitTicks(20);

			HighlightMobsClient.CONFIG.select(java.util.List.of(type("cow")));
			boolean cow = glowing(context, type("cow"));
			boolean zombie = glowing(context, type("zombie"));
			check(cow, "Selected cow must glow through the Minecraft mixin");
			check(!zombie, "Unselected zombie must not glow");

			HighlightMobsClient.CONFIG.enabled = false;
			check(!glowing(context, type("cow")), "Disabled highlights must not glow");
			HighlightMobsClient.CONFIG.enabled = true;

			// Variant screen needs a world to list wolf variants.
			context.setScreen(() -> new HighlightMobsVariantScreen(null, type("wolf")));
			context.waitForScreen(HighlightMobsVariantScreen.class);
			context.waitTicks(20);
			context.takeScreenshot("highlightmobs-variants");
		}
		HighlightMobsClient.CONFIG.clear();
	}

	private static EntityType<?> type(String id) {
		return net.minecraft.core.registries.BuiltInRegistries.ENTITY_TYPE.getValue(net.minecraft.resources.Identifier.withDefaultNamespace(id));
	}

	private static boolean glowing(ClientGameTestContext context, EntityType<?> type) {
		return context.computeOnClient(client -> {
			for (Entity entity : client.level.entitiesForRendering()) {
				if (entity.getType() == type) {
					return client.shouldEntityAppearGlowing(entity);
				}
			}
			throw new AssertionError("No client entity of type " + type);
		});
	}
}