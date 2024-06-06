package de.kreth.minecraft.filetool;

import java.nio.file.Path;

import lombok.Builder;

@Builder
public record MinecraftDataProfile(String name, Path path) {
	public MinecraftDataProfile {
		if (name.contains(",") || path.toString().contains(",")) {
			throw new IllegalArgumentException(
					"Name and Path must not contain \",\". Name=" + name + ", Path=" + path.toString());
		}
	}

	public String serialize() {
		return new StringBuilder().append(name).append(",").append(path.toString()).toString();
	}

	public static MinecraftDataProfile deserialize(String line) {
		int indexOfSeparator = line.indexOf(',');
		String name = line.substring(0, indexOfSeparator);
		String path = line.substring(indexOfSeparator + 1);
		return new MinecraftDataProfile(name, Path.of(path));
	}
}
