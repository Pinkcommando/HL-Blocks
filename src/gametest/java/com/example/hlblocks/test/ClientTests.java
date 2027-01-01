package com.example.hlblocks.test;

import static com.example.hlblocks.test.ServerTests.GROUPS;
import static com.example.hlblocks.test.ServerTests.SIMPLE;
import static com.example.hlblocks.test.ServerTests.VARIANTS;

import java.awt.image.BufferedImage;
import java.io.InputStream;
import java.lang.reflect.Field;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import javax.imageio.ImageIO;

import com.mojang.blaze3d.platform.InputConstants;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerConnection;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestDedicatedServerContext;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.renderer.v1.Renderer;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableMesh;
import net.fabricmc.fabric.api.client.renderer.v1.sprite.FabricTextureAtlas;
import net.fabricmc.fabric.api.client.renderer.v1.sprite.SpriteFinder;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.chunk.ChunkSectionLayer;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.geometry.ItemQuads;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.data.AtlasIds;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;

@SuppressWarnings("UnstableApiUsage")
public class ClientTests implements FabricClientGameTest {
	private static final int SLOT = 4;
	private static final int SHIFT = InputConstants.KEY_LSHIFT;
	private static final Map<String, String> NAMES = Map.ofEntries(
			Map.entry("ca1x_con2", "Ca1x Con2"), Map.entry("drkmtlt_flr01", "Dark Metal Floor 01"),
			Map.entry("crate09", "Crate 09"), Map.entry("blastdoor", "Blast Door"),
			Map.entry("freezerc2", "Freezer C2"), Map.entry("freezerc3", "Freezer C3"),
			Map.entry("fifties_cch1", "Fifties Cache 1"), Map.entry("fifties_ceil1", "Fifties Ceiling 1"),
			Map.entry("fifties_ceil5", "Fifties Ceiling 5"), Map.entry("crete2_wall01", "Crete 2 Wall 01"),
			Map.entry("crete3_ceil01", "Crete 3 Ceiling 01"), Map.entry("crete3_flr04", "Crete 3 Floor 04"),
			Map.entry("duct_wall01", "Duct Wall 01"), Map.entry("lab1_c4003", "Lab 1 C4003"),
			Map.entry("lab1_dr4d", "Lab 1 Door 4D"), Map.entry("lab1_floor4", "Lab 1 Floor 4"),
			Map.entry("lab1_flr4c", "Lab 1 Floor 4C"), Map.entry("tnnl_flr4b", "Tunnel Floor 4B"),
			Map.entry("tnnl_flr6", "Tunnel Floor 6"), Map.entry("tnnl_flr6b", "Tunnel Floor 6B"),
			Map.entry("tnnl_plt1a", "Tunnel Plate 1A"), Map.entry("generic015t", "Generic 015T"),
			Map.entry("generic015v", "Generic 015V"), Map.entry("generic80", "Generic 80"));

	private ClientGameTestContext context;
	private TestDedicatedServerContext server;
	private TestDedicatedServerConnection connection;

	@Override
	public void runTest(ClientGameTestContext context) {
		this.context = context;

		try (TestDedicatedServerContext server = context.worldBuilder().createServer();
				TestDedicatedServerConnection connection = server.connect()) {
			this.server = server;
			this.connection = connection;
			connection.waitForChunksRender();
			server.runCommand("gamemode survival @a");
			server.runCommand("time set day");
			server.runCommand("weather clear");
			context.waitTicks(10);

			assets();
			input();
			screenshots();
		}

		Checks.finish();
	}

	private static void expect(Object actual, Object expected, String what) {
		if (!java.util.Objects.equals(actual, expected)) {
			throw new AssertionError(what + ": expected " + expected + " but was " + actual);
		}
	}

	// ---- assets ----

	private record Vertex(float x, float y, float z, float u, float v) {
	}

	private record Quad(Direction face, String texture, Identifier sprite, ChunkSectionLayer layer, List<Vertex> vertices) {
	}

	private static String textureName(TextureAtlasSprite sprite) {
		var name = sprite.contents().name();
		String path = name.getPath();
		return name.getNamespace() + ":" + path.substring(path.lastIndexOf('/') + 1);
	}

	/** The quads the block's model really emits for a state at a position, including dynamic models. */
	private static List<Quad> quads(Minecraft mc, BlockState state, BlockPos pos) {
		MutableMesh mesh = Renderer.get().mutableMesh();
		mc.getModelManager().getBlockStateModelSet().get(state)
				.emitQuads(mesh.emitter(), mc.level, pos, state, RandomSource.create(42), face -> false);
		SpriteFinder finder = ((FabricTextureAtlas) mc.getAtlasManager().getAtlasOrThrow(AtlasIds.BLOCKS)).spriteFinder();
		List<Quad> result = new ArrayList<>();
		mesh.forEach(q -> {
			TextureAtlasSprite sprite = finder.find(q);
			List<Vertex> vertices = new ArrayList<>();

			for (int i = 0; i < 4; i++) {
				vertices.add(new Vertex(q.x(i), q.y(i), q.z(i),
						(q.u(i) - sprite.getU0()) / (sprite.getU1() - sprite.getU0()),
						(q.v(i) - sprite.getV0()) / (sprite.getV1() - sprite.getV0())));
			}

			result.add(new Quad(q.lightFace(), textureName(sprite), sprite.contents().name(), q.chunkLayer(), vertices));
		});
		return result;
	}

	private static <T extends Comparable<T>> BlockState with(BlockState state, Property<T> property, String value) {
		return state.setValue(property, property.getValue(value).orElseThrow(() -> new AssertionError("no value " + value)));
	}

	private static BlockState state(String block, String property, String value) {
		BlockState state = ServerTests.block(block).defaultBlockState();
		Property<?> found = state.getBlock().getStateDefinition().getProperty(property);

		if (found == null) {
			if (property.equals("variant") && VARIANTS.get(block).size() == 1) {
				return state;
			}

			throw new AssertionError(block + " has no property " + property);
		}

		return with(state, found, value);
	}

	private static void assertFaces(Minecraft mc, BlockState state, String horizontal, String vertical) {
		Set<Direction> seen = new java.util.HashSet<>();

		for (Quad quad : quads(mc, state, new BlockPos(0, 100, 0))) {
			String expected = "hlblocks:" + (quad.face().getAxis() == Direction.Axis.Y ? vertical : horizontal);
			expect(quad.texture(), expected, state + " " + quad.face());
			assertOriginalPixels(mc, quad.sprite());
			seen.add(quad.face());
		}

		expect(seen.size(), 6, state + " textured faces");
	}

	/** The texture in use must have the pixels of the original's image of the same name, copied to expected/. */
	private static void assertOriginalPixels(Minecraft mc, Identifier sprite) {
		Identifier file = Identifier.fromNamespaceAndPath(sprite.getNamespace(), "textures/" + sprite.getPath() + ".png");
		String name = sprite.getPath().substring(sprite.getPath().lastIndexOf('/') + 1);

		try (InputStream actual = mc.getResourceManager().getResourceOrThrow(file).open();
				InputStream original = ClientTests.class.getResourceAsStream("/expected/" + name + ".png")) {
			BufferedImage a = ImageIO.read(actual);
			BufferedImage b = ImageIO.read(original);
			expect(a.getWidth() + "x" + a.getHeight(), b.getWidth() + "x" + b.getHeight(), file + " size");
			expect(java.util.Arrays.equals(a.getRGB(0, 0, a.getWidth(), a.getHeight(), null, 0, a.getWidth()),
					b.getRGB(0, 0, b.getWidth(), b.getHeight(), null, 0, b.getWidth())), true, file + " has the original pixels");
		} catch (java.io.IOException e) {
			throw new java.io.UncheckedIOException(e);
		}
	}

	private static void assertTextures(Minecraft mc, String name) {
		switch (name) {
			case "crate09" -> {
				assertFaces(mc, state(name, "bottom", "false"), "crate09", "crate09_top");
				assertFaces(mc, state(name, "bottom", "true"), "crate09_bottom", "crate09_top");
			}
			case "ca1x_con2", "drkmtlt_flr01", "blastdoor" -> assertFaces(mc, ServerTests.block(name).defaultBlockState(), name, name);
			default -> VARIANTS.get(name).forEach(v -> assertFaces(mc, state(name, "variant", v), v, v));
		}
	}

	/** Reflection, because vanilla keeps the resolved item quads private. */
	private static List<BakedQuad> itemQuads(Minecraft mc, ItemStack stack) throws ReflectiveOperationException {
		ItemStackRenderState renderState = new ItemStackRenderState();
		mc.getItemModelResolver().updateForTopItem(renderState, stack, ItemDisplayContext.GUI, mc.level, null, 0);
		Field layersField = ItemStackRenderState.class.getDeclaredField("layers");
		Field countField = ItemStackRenderState.class.getDeclaredField("activeLayerCount");
		Field quadsField = ItemStackRenderState.LayerRenderState.class.getDeclaredField("quads");
		layersField.setAccessible(true);
		countField.setAccessible(true);
		quadsField.setAccessible(true);
		Object[] layers = (Object[]) layersField.get(renderState);
		List<BakedQuad> result = new ArrayList<>();

		for (int i = 0; i < countField.getInt(renderState); i++) {
			result.addAll(((ItemQuads) quadsField.get(layers[i])).all());
		}

		return result;
	}

	private void assets() {
		Checks.check("simple_block_names", () -> context.runOnClient(mc -> {
			for (String name : SIMPLE) {
				expect(ServerTests.block(name).getName().getString(), NAMES.get(name), name + " block name");
				expect(new ItemStack(ServerTests.item(name)).getHoverName().getString(), NAMES.get(name), name + " item name");
			}
		}));

		Checks.check("variant_display_names", () -> context.runOnClient(mc -> {
			for (String group : GROUPS) {
				List<ItemStack> stacks = ServerTests.variantStacks(mc.level, group);

				for (int i = 0; i < stacks.size(); i++) {
					String variant = VARIANTS.get(group).get(i);
					expect(stacks.get(i).getHoverName().getString(), NAMES.get(variant), variant + " name");
				}
			}
		}));

		for (String name : ServerTests.allNames()) {
			Checks.check("block_textures_" + name, () -> context.runOnClient(mc -> assertTextures(mc, name)));
		}

		Checks.check("crate_translucent_layer", () -> context.runOnClient(mc -> {
			for (String bottom : List.of("false", "true")) {
				BlockState state = state("crate09", "bottom", bottom);

				for (Quad quad : quads(mc, state, new BlockPos(0, 100, 0))) {
					expect(quad.layer(), ChunkSectionLayer.TRANSLUCENT, "bottom=" + bottom + " " + quad.face() + " layer");
				}

				expect(state.canOcclude() && state.isSolidRender() && state.getLightDampening() == 15, true, "crate is an opaque cube");

				for (Direction face : Direction.values()) {
					expect(Block.shouldRenderFace(Blocks.STONE.defaultBlockState(), state, face), false, "neighbour face culled " + face);
				}
			}
		}));

		Checks.check("item_models", () -> context.runOnClient(mc -> {
			List<ItemStack> stacks = ServerTests.tabStacks(mc.level);
			expect(stacks.size(), 24, "items");
			Map<String, Set<String>> expected = new java.util.LinkedHashMap<>();

			for (String name : SIMPLE) {
				expected.put(name, name.equals("crate09") ? Set.of("hlblocks:crate09", "hlblocks:crate09_top") : Set.of("hlblocks:" + name));
			}

			for (String name : SIMPLE) {
				ItemStack stack = new ItemStack(ServerTests.item(name));
				assertItem(mc, stack, expected.get(name));
			}

			for (String group : GROUPS) {
				List<ItemStack> variants = ServerTests.variantStacks(mc.level, group);

				for (int i = 0; i < variants.size(); i++) {
					assertItem(mc, variants.get(i), Set.of("hlblocks:" + VARIANTS.get(group).get(i)));
				}
			}
		}));

		Checks.check("blast_door_pattern", () -> context.runOnClient(mc -> {
			for (Direction face : Direction.values()) {
				assertPattern(mc, face);
			}
		}));

		Checks.check("blast_door_without_ctm", () -> context.runOnClient(mc -> {
			expect(FabricLoader.getInstance().isModLoaded("ctm") || FabricLoader.getInstance().isModLoaded("continuity"), false,
					"connected texture library present");
			assertTextures(mc, "blastdoor");
			List<BakedQuad> quads = itemQuads(mc, new ItemStack(ServerTests.item("blastdoor")));
			expect(quads.size(), 6, "blast door item faces");

			for (BakedQuad quad : quads) {
				TextureAtlasSprite sprite = quad.materialInfo().sprite();
				expect(textureName(sprite), "hlblocks:blastdoor", "item texture");
				float minU = 1, maxU = 0, minV = 1, maxV = 0;

				for (int i = 0; i < 4; i++) {
					float u = (UVPair.unpackU(quad.packedUV(i)) - sprite.getU0()) / (sprite.getU1() - sprite.getU0());
					float v = (UVPair.unpackV(quad.packedUV(i)) - sprite.getV0()) / (sprite.getV1() - sprite.getV0());
					minU = Math.min(minU, u);
					maxU = Math.max(maxU, u);
					minV = Math.min(minV, v);
					maxV = Math.max(maxV, v);
				}

				expect(minU < 0.02F && maxU > 0.98F && minV < 0.02F && maxV > 0.98F, true,
						"item face " + quad.direction() + " shows the whole atlas");
			}
		}));
	}

	private static void assertItem(Minecraft mc, ItemStack stack, Set<String> textures) throws ReflectiveOperationException {
		Set<String> actual = new TreeSet<>();
		itemQuads(mc, stack).forEach(q -> actual.add(textureName(q.materialInfo().sprite())));
		expect(actual, new TreeSet<>(textures), stack.getHoverName().getString() + " item textures");
	}

	// ---- blast door 2x2 pattern ----

	private static int along(Direction direction, BlockPos pos) {
		return pos.getX() * direction.getStepX() + pos.getY() * direction.getStepY() + pos.getZ() * direction.getStepZ();
	}

	private static float along(Direction direction, Vertex vertex) {
		return (vertex.x() - 0.5F) * direction.getStepX() + (vertex.y() - 0.5F) * direction.getStepY()
				+ (vertex.z() - 0.5F) * direction.getStepZ() + 0.5F;
	}

	/** Which quadrant of the door this face shows (x + 2y), seen with the given right and down directions, or -1. */
	private static int quadrant(List<Quad> faceQuads, Direction right, Direction down) {
		int result = -1;

		for (Quad quad : faceQuads) {
			for (Vertex vertex : quad.vertices()) {
				float x = vertex.u() * 2 - along(right, vertex);
				float y = vertex.v() * 2 - along(down, vertex);
				int qx = Math.round(x);
				int qy = Math.round(y);

				if (Math.abs(x - qx) > 0.05F || Math.abs(y - qy) > 0.05F || qx < 0 || qx > 1 || qy < 0 || qy > 1
						|| (result != -1 && result != qx + 2 * qy)) {
					return -1;
				}

				result = qx + 2 * qy;
			}
		}

		return result;
	}

	private static List<Quad> faceQuads(Minecraft mc, BlockPos pos, Direction face) {
		return quads(mc, ServerTests.block("blastdoor").defaultBlockState(), pos).stream().filter(q -> q.face() == face).toList();
	}

	/**
	 * Every block must show the quadrant that a 2x2 grid fixed in the world gives it. The grid's offset is free.
	 * Walls must be upright; floors and ceilings may have any rotation, but not be mirrored.
	 */
	private static void assertPattern(Minecraft mc, Direction face) {
		List<Direction[]> orientations = new ArrayList<>();

		if (face.getAxis() == Direction.Axis.Y) {
			Direction right = Direction.EAST;
			Direction down = face == Direction.UP ? Direction.SOUTH : Direction.NORTH;

			for (int i = 0; i < 4; i++) {
				orientations.add(new Direction[] {right, down});
				Direction next = down;
				down = right.getOpposite();
				right = next;
			}
		} else {
			orientations.add(new Direction[] {face.getCounterClockWise(), Direction.DOWN});
		}

		List<BlockPos> positions = new ArrayList<>();
		BlockPos.betweenClosed(new BlockPos(-3, 98, -3), new BlockPos(2, 101, 2)).forEach(p -> positions.add(p.immutable()));
		positions.add(new BlockPos(-1001, -37, -2002));
		List<List<Quad>> emitted = positions.stream().map(p -> faceQuads(mc, p, face)).toList();

		boolean matches = orientations.stream().anyMatch(o -> {
			Set<Integer> offsets = new java.util.HashSet<>();

			for (int i = 0; i < positions.size(); i++) {
				int q = emitted.get(i).isEmpty() ? -1 : quadrant(emitted.get(i), o[0], o[1]);

				if (q < 0) {
					return false;
				}

				int ox = Math.floorMod(q % 2 - along(o[0], positions.get(i)), 2);
				int oy = Math.floorMod(q / 2 - along(o[1], positions.get(i)), 2);
				offsets.add(ox + 2 * oy);
			}

			return offsets.size() == 1;
		});

		expect(matches, true, "blast door " + face + " faces form a 2x2 door on a world grid");
	}

	// ---- input and networking ----

	private static ServerPlayer player(MinecraftServer s) {
		return s.getPlayerList().getPlayers().getFirst();
	}

	private ItemStack variant(String group, int index) {
		return server.computeOnServer(s -> ServerTests.variantStacks(player(s).level(), group).get(index).copy());
	}

	/** Puts the stacks in hand, on a known hotbar slot, with nothing pressed and no screen open. */
	private void hold(ItemStack main, ItemStack off) {
		context.getInput().releaseKey(SHIFT);
		context.getInput().releaseKey(InputConstants.KEY_K);
		context.setScreen(() -> null);
		server.runOnServer(s -> {
			ServerPlayer p = player(s);
			p.getInventory().clearContent();
			p.getInventory().setItem(SLOT, main.copy());
			p.setItemInHand(InteractionHand.OFF_HAND, off.copy());
			p.containerMenu.broadcastChanges();
		});
		context.runOnClient(mc -> mc.player.getInventory().setSelectedSlot(SLOT));
		context.waitTicks(6);
		expect(server.computeOnServer(s -> player(s).getInventory().getSelectedSlot()), SLOT, "server selected slot");
	}

	private void scroll(double amount) {
		context.getInput().scroll(amount);
		context.waitTicks(6);
	}

	private void scrollWith(int key, double amount) {
		context.getInput().holdKey(key);
		context.waitTicks(2);
		scroll(amount);
		context.getInput().releaseKey(key);
		context.waitTicks(2);
	}

	private int selectedSlot() {
		return context.computeOnClient(mc -> mc.player.getInventory().getSelectedSlot());
	}

	/** Asserts the server's stack is the given variant with this count, and that the client agrees. */
	private void assertHeld(int slot, String group, int index, int count) {
		ItemStack expected = variant(group, index);
		ItemStack onServer = server.computeOnServer(s -> stackAt(player(s).getInventory(), player(s).getItemInHand(InteractionHand.OFF_HAND), slot).copy());
		ItemStack onClient = context.computeOnClient(mc -> stackAt(mc.player.getInventory(), mc.player.getItemInHand(InteractionHand.OFF_HAND), slot).copy());

		for (ItemStack actual : List.of(onServer, onClient)) {
			ItemStack plain = actual.copy();
			plain.remove(DataComponents.CUSTOM_NAME);
			String side = actual == onServer ? "server " : "client ";
			expect(ItemStack.isSameItemSameComponents(plain, expected), true,
					side + group + " should be " + VARIANTS.get(group).get(index) + ", components " + actual.getComponentsPatch() + " of " + actual);
			expect(actual.getCount(), count, side + "count");
		}
	}

	private static ItemStack stackAt(net.minecraft.world.entity.player.Inventory inventory, ItemStack off, int slot) {
		return slot == -1 ? off : inventory.getItem(slot);
	}

	private static KeyMapping cycleKey(Minecraft mc) {
		for (KeyMapping mapping : mc.options.keyMappings) {
			if (mapping.getName().equals("key.hlblocks.cycle")) {
				return mapping;
			}
		}

		throw new AssertionError("no key mapping key.hlblocks.cycle");
	}

	/** Reflection, because only the mod's own payload class can build packets that the real controls never send. */
	private void send(InteractionHand hand, int offset, int slot) {
		context.runOnClient(mc -> {
			try {
				Object payload = Class.forName("com.example.hlblocks.CycleVariantPayload")
						.getConstructor(InteractionHand.class, int.class, int.class)
						.newInstance(hand, offset, slot);
				ClientPlayNetworking.send((CustomPacketPayload) payload);
			} catch (ReflectiveOperationException e) {
				throw new AssertionError("cannot build the cycle payload", e);
			}
		});
		context.waitTicks(6);
	}

	private void input() {
		Checks.check("cycle_key_binding", () -> context.runOnClient(mc -> {
			KeyMapping key = cycleKey(mc);
			expect(Component.translatable(key.getName()).getString(), "Cycle Texture Variant", "key name");
			expect(key.getCategory().label().getString(), "HL Blocks", "category");
			expect(key.getDefaultKey(), InputConstants.Type.KEYBOARD.getOrCreate(SHIFT), "default key");
		}));

		Checks.check("shift_still_sneaks", () -> {
			hold(variant("lab", 0), ItemStack.EMPTY);
			context.runOnClient(mc -> cycleKey(mc));
			context.getInput().holdKey(SHIFT);

			try {
				context.waitTicks(8);
				expect(server.computeOnServer(s -> player(s).isShiftKeyDown()), true, "sneaking with Left Shift");
			} finally {
				context.getInput().releaseKey(SHIFT);
				context.waitTicks(4);
			}
		});

		Checks.check("rebinding_cycle_key", () -> {
			hold(variant("lab", 0), ItemStack.EMPTY);

			try {
				context.runOnClient(mc -> {
					cycleKey(mc).setKey(InputConstants.Type.KEYBOARD.getOrCreate(InputConstants.KEY_K));
					KeyMapping.resetMapping();
				});
				scrollWith(SHIFT, 1);
				assertHeld(SLOT, "lab", 0, 1);
				expect(selectedSlot(), SLOT - 1, "old key must scroll the hotbar");
				hold(variant("lab", 0), ItemStack.EMPTY);
				scrollWith(InputConstants.KEY_K, 1);
				assertHeld(SLOT, "lab", 1, 1);
				expect(selectedSlot(), SLOT, "slot with new key");
			} finally {
				context.runOnClient(mc -> {
					cycleKey(mc).setKey(cycleKey(mc).getDefaultKey());
					KeyMapping.resetMapping();
				});
			}
		});

		Checks.check("scroll_cycles_both_ways", () -> {
			for (String group : GROUPS) {
				int size = VARIANTS.get(group).size();
				hold(variant(group, 0), ItemStack.EMPTY);
				context.getInput().holdKey(SHIFT);
				context.waitTicks(2);

				for (int i = 1; i <= size; i++) {
					scroll(1);
					assertHeld(SLOT, group, i % size, 1);
				}

				for (int i = size - 1; i >= 0; i--) {
					scroll(-1);
					assertHeld(SLOT, group, i, 1);
				}

				context.getInput().releaseKey(SHIFT);
			}

			// One step per wheel event, whatever the amount.
			hold(variant("lab", 0), ItemStack.EMPTY);
			scrollWith(SHIFT, 3);
			assertHeld(SLOT, "lab", 1, 1);
		});

		Checks.check("cycling_keeps_stack", () -> {
			for (String mode : List.of("survival", "creative")) {
				server.runCommand("gamemode " + mode + " @a");
				ItemStack stack = variant("lab", 0);
				stack.setCount(37);
				stack.set(DataComponents.CUSTOM_NAME, Component.literal("Keep me"));

				try {
					hold(stack, ItemStack.EMPTY);
					scrollWith(SHIFT, 1);
					assertHeld(SLOT, "lab", 1, 37);
					expect(server.computeOnServer(s -> player(s).getInventory().getItem(SLOT).get(DataComponents.CUSTOM_NAME)),
							Component.literal("Keep me"), mode + " custom name");
					expect(server.computeOnServer(s -> player(s).getInventory().getNonEquipmentItems().stream().filter(i -> !i.isEmpty()).count()),
							1L, mode + " occupied slots");
				} finally {
					server.runCommand("gamemode survival @a");
					context.waitTicks(4);
				}
			}
		});

		Checks.check("cycling_hand_priority", () -> {
			hold(variant("lab", 0), ItemStack.EMPTY);
			scrollWith(SHIFT, 1);
			assertHeld(SLOT, "lab", 1, 1);

			for (ItemStack main : List.of(ItemStack.EMPTY, new ItemStack(Items.STONE), new ItemStack(ServerTests.item("ca1x_con2")))) {
				hold(main, variant("tunnel", 0));
				scrollWith(SHIFT, -1);
				assertHeld(-1, "tunnel", 3, 1);
			}

			hold(variant("lab", 0), variant("tunnel", 0));
			scrollWith(SHIFT, 1);
			assertHeld(SLOT, "lab", 1, 1);
			assertHeld(-1, "tunnel", 0, 1);
		});

		Checks.check("hotbar_scroll_suppressed", () -> {
			List<ItemStack[]> cases = List.of(
					new ItemStack[] {variant("lab", 0), ItemStack.EMPTY},
					new ItemStack[] {variant("duct", 0), ItemStack.EMPTY},
					new ItemStack[] {ItemStack.EMPTY, variant("lab", 0)},
					new ItemStack[] {new ItemStack(Items.STONE), variant("duct", 0)});

			for (ItemStack[] held : cases) {
				for (int amount : new int[] {1, -1}) {
					hold(held[0], held[1]);
					scrollWith(SHIFT, amount);
					expect(selectedSlot(), SLOT, "selected slot holding " + held[0] + " / " + held[1]);
				}
			}
		});

		Checks.check("normal_scroll_otherwise", () -> {
			// Fails on a mod without the group items, so vanilla scrolling alone is not enough to pass.
			hold(variant("lab", 0), ItemStack.EMPTY);
			scroll(1);
			expect(selectedSlot(), SLOT - 1, "slot without the key");
			assertHeld(SLOT, "lab", 0, 1);

			List<ItemStack> others = new ArrayList<>(List.of(ItemStack.EMPTY, new ItemStack(Items.STONE)));

			for (String name : SIMPLE) {
				others.add(new ItemStack(ServerTests.item(name)));
			}

			for (ItemStack other : others) {
				hold(other, ItemStack.EMPTY);
				scrollWith(SHIFT, 1);
				expect(selectedSlot(), SLOT - 1, "slot holding " + other);
				expect(server.computeOnServer(s -> ItemStack.matches(player(s).getInventory().getItem(SLOT), other)), true, other + " unchanged");
			}

			hold(variant("lab", 0), variant("tunnel", 0));

			try {
				context.setScreen(() -> new InventoryScreen(Minecraft.getInstance().player));
				context.waitTicks(3);
				scrollWith(SHIFT, 1);
				assertHeld(SLOT, "lab", 0, 1);
				assertHeld(-1, "tunnel", 0, 1);
				expect(selectedSlot(), SLOT, "slot with a screen open");
			} finally {
				context.setScreen(() -> null);
			}
		});

		Checks.check("single_variant_no_op", () -> {
			ItemStack duct = variant("duct", 0);
			hold(duct, ItemStack.EMPTY);

			for (int offset : new int[] {1, -1}) {
				send(InteractionHand.MAIN_HAND, offset, SLOT);
				assertHeld(SLOT, "duct", 0, 1);
			}

			scrollWith(SHIFT, 1);
			assertHeld(SLOT, "duct", 0, 1);
		});

		Checks.check("cycle_request_validation", () -> {
			hold(variant("crete", 0), variant("crete", 0));
			send(InteractionHand.MAIN_HAND, 1, SLOT - 1);
			send(InteractionHand.MAIN_HAND, 1, -1);
			send(InteractionHand.OFF_HAND, 1, SLOT);
			assertHeld(SLOT, "crete", 0, 1);
			assertHeld(-1, "crete", 0, 1);
			send(InteractionHand.MAIN_HAND, 127, SLOT);
			assertHeld(SLOT, "crete", 1, 1);
			send(InteractionHand.MAIN_HAND, -128, SLOT);
			assertHeld(SLOT, "crete", 2, 1);
			send(InteractionHand.OFF_HAND, 1, -1);
			assertHeld(-1, "crete", 1, 1);

			for (ItemStack other : List.of(ItemStack.EMPTY, new ItemStack(Items.STONE, 5), new ItemStack(ServerTests.item("ca1x_con2")))) {
				hold(other, ItemStack.EMPTY);
				send(InteractionHand.MAIN_HAND, 1, SLOT);
				send(InteractionHand.OFF_HAND, 1, -1);
				expect(server.computeOnServer(s -> ItemStack.matches(player(s).getInventory().getItem(SLOT), other)
						&& player(s).getItemInHand(InteractionHand.OFF_HAND).isEmpty()), true, "request ignored for " + other);
			}

			// The connection must have survived all of it.
			hold(variant("crete", 0), ItemStack.EMPTY);
			send(InteractionHand.MAIN_HAND, 1, SLOT);
			assertHeld(SLOT, "crete", 1, 1);
		});
	}

	// ---- screenshots ----

	/** Builds the blocks in front of an empty sky and takes a picture from the south, looking north. */
	private void picture(String name, Map<BlockPos, BlockState> blocks, double x, double eyeY, double z, float yaw, float pitch) {
		server.runOnServer(s -> {
			var level = player(s).level();

			for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(-12, 140, -12), new BlockPos(12, 160, 12))) {
				level.setBlock(pos, Blocks.AIR.defaultBlockState(), 2);
			}

			blocks.forEach((pos, state) -> level.setBlock(pos, state, 2));
			player(s).getInventory().clearContent();
			player(s).containerMenu.broadcastChanges();
		});
		server.runCommand("gamemode spectator @a");
		server.runCommand("time set day");
		server.runCommand("tp @a " + x + " " + (eyeY - 1.62) + " " + z + " " + yaw + " " + pitch);
		context.waitTicks(20);
		connection.waitForChunksRender();

		boolean hide = context.computeOnClient(mc -> !mc.gui.hud.isHidden());

		if (hide) {
			context.runOnClient(mc -> mc.gui.hud.toggle());
		}

		context.waitTicks(5);
		context.takeScreenshot(name);
	}

	private void screenshots() {
		Checks.check("screenshot_all_blocks", () -> {
			Map<BlockPos, BlockState> blocks = context.computeOnClient(mc -> {
				List<BlockState> states = new ArrayList<>();

				for (String name : SIMPLE) {
					states.add(ServerTests.block(name).defaultBlockState());
				}

				for (String group : GROUPS) {
					VARIANTS.get(group).forEach(v -> states.add(state(group, "variant", v)));
				}

				Map<BlockPos, BlockState> result = new java.util.HashMap<>();

				for (int i = 0; i < states.size(); i++) {
					// Rows of eight, top row first, left to right, with gaps between the blocks.
					result.put(new BlockPos(i % 8 * 2 - 7, 154 - i / 8 * 2, 0), states.get(i));
				}

				return result;
			});
			picture("all_blocks", blocks, 0.5, 152.5, 8.0, 180, 0);
		});

		Checks.check("screenshot_blast_door", () -> {
			// Find a block that shows the top left quadrant on its south face, then build two by two doors from it.
			BlockPos origin = context.computeOnClient(mc -> {
				for (BlockPos pos : BlockPos.betweenClosed(new BlockPos(-2, 153, 0), new BlockPos(-1, 154, 0))) {
					if (quadrant(faceQuads(mc, pos, Direction.SOUTH), Direction.EAST, Direction.DOWN) == 0) {
						return pos.immutable();
					}
				}

				return new BlockPos(-2, 154, 0);
			});
			Map<BlockPos, BlockState> blocks = new java.util.HashMap<>();

			for (int x = 0; x < 4; x++) {
				for (int y = 0; y < 4; y++) {
					blocks.put(origin.offset(x, -y, 0), ServerTests.block("blastdoor").defaultBlockState());
				}
			}

			picture("blast_door_wall", blocks, origin.getX() + 2, origin.getY() - 1, 4.8, 180, 0);
		});

		Checks.check("screenshot_crates", () -> {
			Map<BlockPos, BlockState> blocks = context.computeOnClient(mc -> Map.of(
					new BlockPos(-2, 150, 0), state("crate09", "bottom", "false"),
					new BlockPos(0, 150, 0), state("crate09", "bottom", "true"),
					new BlockPos(0, 151, 0), state("crate09", "bottom", "false"),
					new BlockPos(2, 150, 0), state("crate09", "bottom", "true"),
					new BlockPos(2, 151, 0), state("crate09", "bottom", "true"),
					new BlockPos(2, 152, 0), state("crate09", "bottom", "false")));
			picture("crates", blocks, 2.1, 153.4, 5.0, 160, 20);
		});
	}
}
