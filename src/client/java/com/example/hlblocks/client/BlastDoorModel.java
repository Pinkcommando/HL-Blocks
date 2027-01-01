package com.example.hlblocks.client;

import java.util.function.Predicate;

import com.mojang.serialization.MapCodec;
import org.jspecify.annotations.Nullable;

import net.minecraft.client.renderer.block.BlockAndTintGetter;
import net.minecraft.client.renderer.block.dispatch.BlockStateModel;
import net.minecraft.client.renderer.block.dispatch.SingleVariant;
import net.minecraft.client.renderer.block.dispatch.Variant;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.ModelBaker;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.block.state.BlockState;

import net.fabricmc.fabric.api.client.model.loading.v1.CustomUnbakedBlockStateModel;
import net.fabricmc.fabric.api.client.model.loading.v1.wrapper.WrapperBlockStateModel;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.MutableQuadView;
import net.fabricmc.fabric.api.client.renderer.v1.mesh.QuadEmitter;

/**
 * Draws a 2x2 door out of single blocks: in the level, each face shows the quarter of the wrapped model's
 * texture that belongs to the block's position. Doors line up with even block coordinates on every axis,
 * so the two sides of a wall agree. Without a position (items, particles) the whole texture is used.
 */
public class BlastDoorModel extends WrapperBlockStateModel {
	private BlastDoorModel(BlockStateModel wholeDoor) {
		super(wholeDoor);
	}

	@Override
	public void emitQuads(QuadEmitter emitter, BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random, Predicate<@Nullable Direction> cullTest) {
		TextureAtlasSprite sprite = particleMaterial().sprite();

		emitter.pushTransform(quad -> {
			showQuarter(quad, sprite, pos);
			return true;
		});
		super.emitQuads(emitter, level, pos, state, random, cullTest);
		emitter.popTransform();
	}

	@Override
	public Object createGeometryKey(BlockAndTintGetter level, BlockPos pos, BlockState state, RandomSource random) {
		return new GeometryKey(this, pos.getX() & 1, pos.getY() & 1, pos.getZ() & 1);
	}

	private static void showQuarter(MutableQuadView quad, TextureAtlasSprite sprite, BlockPos pos) {
		Direction face = quad.lightFace();
		// Column 0 is the left half of the picture and row 0 the top half, as seen by someone facing the side.
		// Where the picture runs against an axis, the coordinate is inverted (~n is -n - 1). Taking the lowest
		// bit works for negative coordinates too.
		int column = switch (face) {
			case SOUTH, UP, DOWN -> pos.getX();
			case NORTH -> ~pos.getX();
			case WEST -> pos.getZ();
			case EAST -> ~pos.getZ();
		} & 1;
		int row = switch (face) {
			case NORTH, SOUTH, WEST, EAST -> ~pos.getY();
			case UP -> pos.getZ();
			case DOWN -> ~pos.getZ();
		} & 1;

		float uOffset = column * (sprite.getU1() - sprite.getU0());
		float vOffset = row * (sprite.getV1() - sprite.getV0());

		for (int i = 0; i < 4; i++) {
			quad.uv(i,
					sprite.getU0() + (quad.u(i) - sprite.getU0() + uOffset) / 2,
					sprite.getV0() + (quad.v(i) - sprite.getV0() + vOffset) / 2);
		}
	}

	private record GeometryKey(BlastDoorModel model, int x, int y, int z) {
	}

	/** The {@code hlblocks:blast_door} block state model type. */
	public record Unbaked(Variant wholeDoor) implements CustomUnbakedBlockStateModel {
		public static final MapCodec<Unbaked> CODEC = Variant.MAP_CODEC.xmap(Unbaked::new, Unbaked::wholeDoor);

		@Override
		public BlockStateModel bake(ModelBaker modelBaker) {
			return new BlastDoorModel(new SingleVariant.Unbaked(wholeDoor).bake(modelBaker));
		}

		@Override
		public void resolveDependencies(Resolver resolver) {
			wholeDoor.resolveDependencies(resolver);
		}

		@Override
		public MapCodec<Unbaked> codec() {
			return CODEC;
		}
	}
}
