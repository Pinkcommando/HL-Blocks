package com.example.hlblocks.test;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import net.fabricmc.fabric.api.gametest.v1.GameTest;
import net.fabricmc.fabric.api.registry.FlammableBlockRegistry;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.NbtUtils;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.context.ContextMap;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.display.RecipeDisplay;
import net.minecraft.world.item.crafting.display.SlotDisplayContext;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.sounds.BlockSoundSet;
import net.minecraft.world.level.block.sounds.BlockSoundSets;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.Property;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.phys.shapes.Shapes;

/** Expected values come from the specification of the original mod. */
public class ServerTests {
	static final String[] SIMPLE = {"ca1x_con2", "drkmtlt_flr01", "crate09", "blastdoor"};
	static final String[] GROUPS = {"freezer", "fifties", "crete", "duct", "lab", "tunnel", "generic"};
	static final Map<String, List<String>> VARIANTS = Map.of(
			"freezer", List.of("freezerc2", "freezerc3"),
			"fifties", List.of("fifties_cch1", "fifties_ceil1", "fifties_ceil5"),
			"crete", List.of("crete2_wall01", "crete3_ceil01", "crete3_flr04"),
			"duct", List.of("duct_wall01"),
			"lab", List.of("lab1_c4003", "lab1_dr4d", "lab1_floor4", "lab1_flr4c"),
			"tunnel", List.of("tnnl_flr4b", "tnnl_flr6", "tnnl_flr6b", "tnnl_plt1a"),
			"generic", List.of("generic015t", "generic015v", "generic80"));
	private static final List<String> METAL = List.of("drkmtlt_flr01", "blastdoor", "duct");
	private static final BlockPos POS = new BlockPos(3, 3, 3);

	// ---- shared lookups ----

	static Identifier id(String name) {
		return Identifier.fromNamespaceAndPath("hlblocks", name);
	}

	static Block block(String name) {
		return BuiltInRegistries.BLOCK.getOptional(id(name))
				.orElseThrow(() -> new IllegalStateException("block hlblocks:" + name + " is not registered"));
	}

	static Item item(String name) {
		return BuiltInRegistries.ITEM.getOptional(id(name))
				.orElseThrow(() -> new IllegalStateException("item hlblocks:" + name + " is not registered"));
	}

	static List<String> allNames() {
		List<String> names = new ArrayList<>(List.of(SIMPLE));
		names.addAll(List.of(GROUPS));
		return names;
	}

	/** The mod's entries in the Building Blocks tab, in tab order. */
	static List<ItemStack> tabStacks(Level level) {
		CreativeModeTabs.tryRebuildTabContents(level.enabledFeatures(), true, level.registryAccess());
		return BuiltInRegistries.CREATIVE_MODE_TAB.getValueOrThrow(CreativeModeTabs.BUILDING_BLOCKS).getDisplayItems().stream()
				.filter(s -> BuiltInRegistries.ITEM.getKey(s.getItem()).getNamespace().equals("hlblocks"))
				.map(ItemStack::copy)
				.toList();
	}

	/** One stack per variant, taken from the creative tab so the item's encoding of the variant does not matter. */
	static List<ItemStack> variantStacks(Level level, String group) {
		Item item = item(group);
		List<ItemStack> stacks = tabStacks(level).stream().filter(s -> s.is(item)).toList();

		if (stacks.size() != VARIANTS.get(group).size()) {
			throw new IllegalStateException(group + ": expected " + VARIANTS.get(group).size() + " tab entries, got " + stacks.size());
		}

		return stacks;
	}

	static String value(BlockState state, String property) {
		Property<?> found = state.getBlock().getStateDefinition().getProperty(property);

		if (found == null) {
			throw new IllegalStateException(state + " has no property " + property);
		}

		return valueName(state, found);
	}

	private static <T extends Comparable<T>> String valueName(BlockState state, Property<T> property) {
		return property.getName(state.getValue(property));
	}

	// ---- helpers ----

	private static ServerPlayer player(GameTestHelper helper, GameType type) {
		return (ServerPlayer) helper.makeMockServerPlayer(type);
	}

	/** Uses the item on an empty position, as a player placing it would. */
	private static BlockState place(GameTestHelper helper, ItemStack stack, BlockPos pos, Direction face, float yaw) {
		ServerPlayer player = player(helper, GameType.SURVIVAL);
		player.setYRot(yaw);
		ItemStack held = stack.copy();
		player.setItemInHand(InteractionHand.MAIN_HAND, held);
		BlockPos abs = helper.absolutePos(pos);
		held.useOn(new UseOnContext(player, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(abs), face, abs, false)));
		return helper.getBlockState(pos);
	}

	private static BlockState place(GameTestHelper helper, ItemStack stack, BlockPos pos) {
		return place(helper, stack, pos, Direction.UP, 0);
	}

	/** Breaks the block as a survival player holding the tool and returns what dropped. */
	private static List<ItemStack> mine(GameTestHelper helper, BlockPos pos, Item tool) {
		ServerPlayer player = player(helper, GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(tool));
		BlockPos abs = helper.absolutePos(pos);
		AABB area = new AABB(abs).inflate(1.5);
		helper.getLevel().getEntitiesOfClass(ItemEntity.class, area).forEach(ItemEntity::discard);
		player.gameMode.destroyBlock(abs);
		List<ItemEntity> entities = helper.getLevel().getEntitiesOfClass(ItemEntity.class, area);
		List<ItemStack> drops = entities.stream().map(e -> e.getItem().copy()).toList();
		entities.forEach(ItemEntity::discard);
		return drops;
	}

	private static float speed(GameTestHelper helper, BlockState state, Item tool) {
		ServerPlayer player = player(helper, GameType.SURVIVAL);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(tool));
		return state.getDestroyProgress(player, helper.getLevel(), helper.absolutePos(POS));
	}

	private static void checkCube(GameTestHelper helper, BlockState state, ResourceKey<BlockSoundSet> sound) {
		ServerLevel level = helper.getLevel();
		BlockPos abs = helper.absolutePos(POS);
		helper.assertTrue(state.getShape(level, abs) == Shapes.block() && state.getCollisionShape(level, abs) == Shapes.block(), state + " is not a full cube");
		helper.assertTrue(state.canOcclude() && state.isSolidRender() && state.getLightDampening() == 15, state + " is not opaque");
		helper.assertTrue(state.getSoundsAsHolder(level).map(h -> h.is(sound)).orElse(false), state + " should use sounds " + sound.identifier());
	}

	private static void simpleBlock(GameTestHelper helper, String name, ResourceKey<BlockSoundSet> sound) {
		BlockState placed = place(helper, new ItemStack(item(name)), POS);
		helper.assertTrue(placed.is(block(name)), "placing the item should place " + name + ", got " + placed);
		helper.assertValueEqual(placed.getBlock().getStateDefinition().getPossibleStates().size(), name.equals("crate09") ? 2 : 1, name + " state count");
		helper.assertValueEqual(new ItemStack(item(name)).getMaxStackSize(), 64, "stack size");
		checkCube(helper, placed, sound);
	}

	private static void group(GameTestHelper helper, String name, ResourceKey<BlockSoundSet> sound) {
		Block block = block(name);
		List<String> expected = VARIANTS.get(name);
		List<ItemStack> stacks = variantStacks(helper.getLevel(), name);

		if (expected.size() > 1) {
			Property<?> property = block.getStateDefinition().getProperty("variant");
			helper.assertTrue(property != null, name + " has no variant property");
			helper.assertValueEqual(block.getStateDefinition().getPossibleStates().stream().map(s -> value(s, "variant")).toList(), expected, name + " variants in order");
			helper.assertValueEqual(value(block.defaultBlockState(), "variant"), expected.getFirst(), "default variant");
		} else {
			helper.assertValueEqual(block.getStateDefinition().getPossibleStates().size(), 1, name + " state count");
		}

		for (int i = 0; i < expected.size(); i++) {
			helper.setBlock(POS, Blocks.AIR);
			BlockState placed = place(helper, stacks.get(i), POS);
			helper.assertTrue(placed.is(block), "expected " + name + ", got " + placed);

			if (expected.size() > 1) {
				helper.assertValueEqual(value(placed, "variant"), expected.get(i), name + " placed variant");
			}

			checkCube(helper, placed, sound);
		}

		helper.succeed();
	}

	// ---- blocks ----

	@GameTest
	public void caOneConBlock(GameTestHelper helper) {
		simpleBlock(helper, "ca1x_con2", BlockSoundSets.STONE);
		helper.succeed();
	}

	@GameTest
	public void darkMetalFloorBlock(GameTestHelper helper) {
		simpleBlock(helper, "drkmtlt_flr01", BlockSoundSets.METAL);
		helper.succeed();
	}

	@GameTest
	public void blastDoorIsDecorative(GameTestHelper helper) {
		simpleBlock(helper, "blastdoor", BlockSoundSets.METAL);
		BlockState before = helper.getBlockState(POS);
		ServerPlayer player = player(helper, GameType.SURVIVAL);
		helper.useBlock(POS, player);
		helper.assertTrue(helper.getBlockState(POS) == before, "right click changed the blast door");
		helper.setBlock(POS.east(), Blocks.REDSTONE_BLOCK);
		helper.runAfterDelay(5, () -> {
			helper.assertTrue(helper.getBlockState(POS) == before, "redstone changed the blast door");
			helper.succeed();
		});
	}

	@GameTest
	public void singleCrate(GameTestHelper helper) {
		simpleBlock(helper, "crate09", BlockSoundSets.WOOD);
		helper.assertValueEqual(value(helper.getBlockState(POS), "bottom"), "false", "bottom");
		helper.assertValueEqual(value(block("crate09").defaultBlockState(), "bottom"), "false", "default bottom");
		helper.succeed();
	}

	@GameTest
	public void freezerGroup(GameTestHelper helper) {
		group(helper, "freezer", BlockSoundSets.STONE);
	}

	@GameTest
	public void fiftiesGroup(GameTestHelper helper) {
		group(helper, "fifties", BlockSoundSets.STONE);
	}

	@GameTest
	public void creteGroup(GameTestHelper helper) {
		group(helper, "crete", BlockSoundSets.STONE);
	}

	@GameTest
	public void ductGroup(GameTestHelper helper) {
		group(helper, "duct", BlockSoundSets.METAL);
	}

	@GameTest
	public void labGroup(GameTestHelper helper) {
		group(helper, "lab", BlockSoundSets.STONE);
	}

	@GameTest
	public void tunnelGroup(GameTestHelper helper) {
		group(helper, "tunnel", BlockSoundSets.STONE);
	}

	@GameTest
	public void genericGroup(GameTestHelper helper) {
		group(helper, "generic", BlockSoundSets.STONE);
	}

	private static void strength(GameTestHelper helper, boolean metal) {
		for (String name : allNames()) {
			if (METAL.contains(name) == metal) {
				for (BlockState state : block(name).getStateDefinition().getPossibleStates()) {
					helper.assertValueEqual(state.getDestroySpeed(helper.getLevel(), helper.absolutePos(POS)), metal ? 4.0F : 2.0F, name + " hardness");
				}

				float resistance = block(name).getExplosionResistance();
				helper.assertTrue(Math.abs(resistance - (metal ? 7.2F : 3.6F)) < 0.001F, name + " explosion resistance " + resistance);
			}
		}

		helper.succeed();
	}

	@GameTest
	public void metalStrength(GameTestHelper helper) {
		strength(helper, true);
	}

	@GameTest
	public void nonMetalStrength(GameTestHelper helper) {
		strength(helper, false);
	}

	// ---- harvesting ----

	@GameTest
	public void pickaxeRequired(GameTestHelper helper) {
		for (String name : allNames()) {
			if (name.equals("crate09")) {
				continue;
			}

			Block block = block(name);

			for (Item tool : List.of(Items.AIR, Items.WOODEN_AXE, Items.WOODEN_SHOVEL)) {
				helper.setBlock(POS, block);
				List<ItemStack> drops = mine(helper, POS, tool);
				helper.assertBlockPresent(Blocks.AIR, POS);
				helper.assertTrue(drops.isEmpty(), name + " broken with " + tool + " dropped " + drops);
			}

			for (Item tool : List.of(Items.WOODEN_PICKAXE, Items.NETHERITE_PICKAXE)) {
				helper.setBlock(POS, block);
				List<ItemStack> drops = mine(helper, POS, tool);
				helper.assertTrue(drops.size() == 1 && drops.getFirst().is(item(name)) && drops.getFirst().getCount() == 1,
						name + " broken with " + tool + " dropped " + drops);
			}

			BlockState state = block.defaultBlockState();
			helper.assertTrue(speed(helper, state, Items.WOODEN_PICKAXE) > speed(helper, state, Items.AIR), "a pickaxe should mine " + name + " faster");
		}

		helper.succeed();
	}

	@GameTest
	public void crateHandHarvest(GameTestHelper helper) {
		for (Item tool : List.of(Items.AIR, Items.WOODEN_AXE, Items.WOODEN_PICKAXE)) {
			helper.setBlock(POS, block("crate09"));
			List<ItemStack> drops = mine(helper, POS, tool);
			helper.assertTrue(drops.size() == 1 && drops.getFirst().is(item("crate09")) && drops.getFirst().getCount() == 1,
					"crate broken with " + tool + " dropped " + drops);
		}

		BlockState state = block("crate09").defaultBlockState();
		helper.assertTrue(speed(helper, state, Items.WOODEN_AXE) > speed(helper, state, Items.AIR), "an axe should mine the crate faster");
		helper.succeed();
	}

	@GameTest
	public void crateFuelAndFire(GameTestHelper helper) {
		ItemStack crate = new ItemStack(item("crate09"));
		FlammableBlockRegistry.Entry fire = FlammableBlockRegistry.getDefaultInstance().get(block("crate09"));
		helper.assertTrue(fire == null || (fire.getBurnOdds() == 0 && fire.getIgniteOdds() == 0), "fire must not consume the crate");
		helper.setBlock(POS, Blocks.FURNACE);
		net.minecraft.world.level.block.entity.FurnaceBlockEntity furnace = helper.getBlockEntity(POS, net.minecraft.world.level.block.entity.FurnaceBlockEntity.class);
		furnace.setItem(0, new ItemStack(Items.RAW_IRON));
		furnace.setItem(1, crate);
		helper.runAfterDelay(3, () -> {
			int burn = furnace.saveWithoutMetadata(helper.getLevel().registryAccess()).getIntOr("lit_total_time", 0);
			helper.assertValueEqual(burn, 300, "crate burn time");
			helper.succeed();
		});
	}

	// ---- crate stacking ----

	private static void assertBottom(GameTestHelper helper, BlockPos pos, boolean bottom) {
		helper.assertBlockPresent(block("crate09"), pos);
		helper.assertValueEqual(value(helper.getBlockState(pos), "bottom"), Boolean.toString(bottom), "bottom at " + pos);
	}

	@GameTest
	public void crateStackingOnTop(GameTestHelper helper) {
		ItemStack crate = new ItemStack(item("crate09"));
		BlockPos low = new BlockPos(2, 1, 2);
		place(helper, crate, low);
		place(helper, crate, low.above());
		assertBottom(helper, low, true);
		assertBottom(helper, low.above(), false);
		place(helper, crate, low.above(2));
		assertBottom(helper, low, true);
		assertBottom(helper, low.above(), true);
		assertBottom(helper, low.above(2), false);
		helper.succeed();
	}

	@GameTest
	public void cratePlacedUnderneath(GameTestHelper helper) {
		ItemStack crate = new ItemStack(item("crate09"));
		BlockPos top = new BlockPos(2, 4, 2);
		place(helper, crate, top, Direction.NORTH, 0);
		assertBottom(helper, top, false);
		place(helper, crate, top.below(), Direction.DOWN, 0);
		assertBottom(helper, top.below(), true);
		assertBottom(helper, top, false);
		helper.succeed();
	}

	@GameTest
	public void crateUnstackingReverts(GameTestHelper helper) {
		ItemStack crate = new ItemStack(item("crate09"));
		BlockPos low = new BlockPos(2, 1, 2);
		place(helper, crate, low);
		place(helper, crate, low.above());
		assertBottom(helper, low, true);
		mine(helper, low.above(), Items.AIR);
		assertBottom(helper, low, false);
		place(helper, crate, low.above());
		assertBottom(helper, low, true);
		helper.setBlock(low.above(), Blocks.STONE);
		assertBottom(helper, low, false);
		helper.setBlock(low.above(), Blocks.AIR);
		place(helper, new ItemStack(Items.STONE), low.above());
		assertBottom(helper, low, false);
		helper.succeed();
	}

	@GameTest
	public void crateDropsOneItemType(GameTestHelper helper) {
		ItemStack crate = new ItemStack(item("crate09"));
		BlockPos low = new BlockPos(2, 1, 2);
		place(helper, crate, low);
		place(helper, crate, low.above());
		assertBottom(helper, low, true);
		BlockState stacked = helper.getBlockState(low);

		for (boolean data : new boolean[] {false, true}) {
			ItemStack picked = stacked.getCloneItemStack(helper.getLevel(), helper.absolutePos(low), data);
			helper.assertTrue(ItemStack.matches(picked, crate), "pick block of a bottom crate gave " + picked);
		}

		List<ItemStack> bottomDrop = mine(helper, low, Items.AIR);
		List<ItemStack> topDrop = mine(helper, low.above(), Items.AIR);
		helper.assertTrue(bottomDrop.size() == 1 && topDrop.size() == 1 && ItemStack.matches(bottomDrop.getFirst(), topDrop.getFirst())
				&& ItemStack.matches(bottomDrop.getFirst(), crate), "drops differ: " + bottomDrop + " / " + topDrop);
		place(helper, bottomDrop.getFirst(), low);
		assertBottom(helper, low, false);
		helper.succeed();
	}

	// ---- variants ----

	private static void assertVariant(GameTestHelper helper, String group, String variant, BlockState state) {
		helper.assertTrue(state.is(block(group)), "expected " + group + ", got " + state);

		if (VARIANTS.get(group).size() > 1) {
			helper.assertValueEqual(value(state, "variant"), variant, group + " variant");
		}
	}

	@GameTest
	public void variantPlacementAndReload(GameTestHelper helper) {
		for (String group : GROUPS) {
			List<ItemStack> stacks = variantStacks(helper.getLevel(), group);

			for (int i = 0; i < stacks.size(); i++) {
				String variant = VARIANTS.get(group).get(i);

				for (Direction face : Direction.values()) {
					helper.setBlock(POS, Blocks.AIR);
					BlockState placed = place(helper, stacks.get(i), POS, face, face.get3DDataValue() * 60.0F);
					assertVariant(helper, group, variant, placed);
					BlockState loaded = NbtUtils.readBlockState(BuiltInRegistries.BLOCK, NbtUtils.writeBlockState(placed));
					helper.assertTrue(loaded == placed, "reload changed " + placed + " into " + loaded);
				}
			}
		}

		helper.succeed();
	}

	@GameTest
	public void variantDropAndPick(GameTestHelper helper) {
		for (String group : GROUPS) {
			List<ItemStack> stacks = variantStacks(helper.getLevel(), group);

			for (int i = 0; i < stacks.size(); i++) {
				String variant = VARIANTS.get(group).get(i);
				helper.setBlock(POS, Blocks.AIR);
				BlockState placed = place(helper, stacks.get(i), POS);
				assertVariant(helper, group, variant, placed);
				ItemStack picked = placed.getCloneItemStack(helper.getLevel(), helper.absolutePos(POS), false);
				helper.assertTrue(ItemStack.isSameItemSameComponents(picked, stacks.get(i)), variant + ": picked " + picked.getComponentsPatch());
				List<ItemStack> drops = mine(helper, POS, Items.IRON_PICKAXE);
				helper.assertTrue(drops.size() == 1 && drops.getFirst().getCount() == 1
						&& ItemStack.isSameItemSameComponents(drops.getFirst(), stacks.get(i)), variant + ": dropped " + drops);
				assertVariant(helper, group, variant, place(helper, drops.getFirst(), POS));
			}
		}

		helper.succeed();
	}

	// ---- inventory, recipes ----

	@GameTest
	public void creativeTabEntries(GameTestHelper helper) {
		List<ItemStack> stacks = tabStacks(helper.getLevel());
		helper.assertValueEqual(stacks.size(), 24, "mod entries in the Building Blocks tab");

		for (String name : SIMPLE) {
			helper.assertValueEqual((int) stacks.stream().filter(s -> s.is(item(name))).count(), 1, name + " entries");
		}

		for (String group : GROUPS) {
			List<ItemStack> variants = variantStacks(helper.getLevel(), group);
			int first = 0;

			while (!stacks.get(first).is(item(group))) {
				first++;
			}

			for (int i = 0; i < variants.size(); i++) {
				helper.assertTrue(stacks.get(first + i).is(item(group)), group + " entries are not together");
				helper.setBlock(POS, Blocks.AIR);
				assertVariant(helper, group, VARIANTS.get(group).get(i), place(helper, stacks.get(first + i), POS));
			}
		}

		for (var tab : BuiltInRegistries.CREATIVE_MODE_TAB.keySet()) {
			helper.assertTrue(!tab.getNamespace().equals("hlblocks"), "the mod must not add its own tab");
		}

		helper.succeed();
	}

	@GameTest
	public void noRecipesOrWorldgen(GameTestHelper helper) {
		ServerLevel level = helper.getLevel();
		ContextMap context = SlotDisplayContext.fromLevel(level);

		for (RecipeHolder<?> recipe : level.recipeAccess().getRecipes()) {
			helper.assertTrue(!recipe.id().identifier().getNamespace().equals("hlblocks"), "recipe " + recipe.id().identifier());

			for (RecipeDisplay display : recipe.value().display()) {
				ItemStack result = display.result().resolveForFirstStack(context);
				helper.assertTrue(!BuiltInRegistries.ITEM.getKey(result.getItem()).getNamespace().equals("hlblocks"),
						"recipe " + recipe.id().identifier() + " makes " + result);
			}
		}

		for (var registry : List.of(Registries.FEATURE, Registries.PLACED_FEATURE)) {
			for (Identifier key : level.registryAccess().lookupOrThrow(registry).keySet()) {
				helper.assertTrue(!key.getNamespace().equals("hlblocks"), "world generation entry " + key);
			}
		}

		helper.succeed();
	}
}
