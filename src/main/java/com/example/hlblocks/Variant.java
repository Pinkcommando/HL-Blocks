package com.example.hlblocks;

import net.minecraft.util.StringRepresentable;

/** The textures that the group blocks offer as variants. */
public enum Variant implements StringRepresentable {
	FREEZERC2("freezerc2"),
	FREEZERC3("freezerc3"),
	FIFTIES_CCH1("fifties_cch1"),
	FIFTIES_CEIL1("fifties_ceil1"),
	FIFTIES_CEIL5("fifties_ceil5"),
	CRETE2_WALL01("crete2_wall01"),
	CRETE3_CEIL01("crete3_ceil01"),
	CRETE3_FLR04("crete3_flr04"),
	DUCT_WALL01("duct_wall01"),
	LAB1_C4003("lab1_c4003"),
	LAB1_DR4D("lab1_dr4d"),
	LAB1_FLOOR4("lab1_floor4"),
	LAB1_FLR4C("lab1_flr4c"),
	TNNL_FLR4B("tnnl_flr4b"),
	TNNL_FLR6("tnnl_flr6"),
	TNNL_FLR6B("tnnl_flr6b"),
	TNNL_PLT1A("tnnl_plt1a"),
	GENERIC015T("generic015t"),
	GENERIC015V("generic015v"),
	GENERIC80("generic80");

	private final String name;

	Variant(String name) {
		this.name = name;
	}

	@Override
	public String getSerializedName() {
		return name;
	}
}
