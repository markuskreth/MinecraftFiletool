package de.kreth.minecraft.filetool;

import java.io.InputStream;
import java.net.URL;
import java.util.Properties;

public class Messages {
	private static final String BUNDLE_NAME = "/messages.properties";

	private static final Properties RESOURCE_BUNDLE;
	static {
		RESOURCE_BUNDLE = new Properties();
		URL resource = Messages.class.getResource(BUNDLE_NAME);
		try (InputStream stream = resource.openStream()) {
			RESOURCE_BUNDLE.load(stream);
		} catch (Exception e) {
			throw new IllegalStateException("Could not load resource bundle " + BUNDLE_NAME, e);
		}
	}

	private Messages() {
	}

	public static String getString(String key) {
		return RESOURCE_BUNDLE.getProperty(key);
	}
}
