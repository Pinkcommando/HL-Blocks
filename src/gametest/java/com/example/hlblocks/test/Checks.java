package com.example.hlblocks.test;

import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;

import net.fabricmc.loader.api.FabricLoader;

/** Runs named client checks. One failure is recorded and the remaining checks still run. */
public final class Checks {
	public interface Body {
		void run() throws Throwable;
	}

	private static int failed;

	private Checks() {
	}

	/** The name must be unique, in the form lower_case_with_underscores. */
	public static void check(String name, Body body) {
		String problem = null;
		try {
			body.run();
		} catch (Throwable t) {
			t.printStackTrace();
			failed++;
			problem = t.toString().replaceAll("\\s+", " ");
		}
		try {
			Path file = FabricLoader.getInstance().getGameDir().resolve("checks.tsv");
			Files.writeString(file, name + "\t" + (problem == null ? "pass\t" : "fail\t" + problem) + "\n",
					StandardOpenOption.CREATE, StandardOpenOption.APPEND);
		} catch (java.io.IOException e) {
			throw new java.io.UncheckedIOException(e);
		}
	}

	/** Call once, at the end of the last client test. */
	public static void finish() {
		if (failed > 0) {
			throw new AssertionError(failed + " client checks failed");
		}
	}
}
