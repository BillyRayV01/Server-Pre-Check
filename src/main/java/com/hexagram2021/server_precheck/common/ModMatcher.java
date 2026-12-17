package com.hexagram2021.server_precheck.common;

import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.regex.Pattern;

public final class ModMatcher {
	public static final ModMatcher EMPTY = new ModMatcher(Set.of(), List.of());

	private final Set<String> exact;
	private final List<Pattern> globs;

	private ModMatcher(Set<String> exact, List<Pattern> globs) {
		this.exact = exact;
		this.globs = globs;
	}

	public static ModMatcher of(Collection<String> entries) {
		Set<String> exact = new HashSet<>();
		List<Pattern> globs = new ArrayList<>();
		for (String entry : entries) {
			String normalized = normalize(entry);
			if (normalized.isEmpty()) {
				continue;
			}
			if (isGlob(normalized)) {
				globs.add(Pattern.compile(globToRegex(normalized)));
			} else {
				exact.add(normalized);
			}
		}
		if (exact.isEmpty() && globs.isEmpty()) {
			return EMPTY;
		}
		return new ModMatcher(Set.copyOf(exact), List.copyOf(globs));
	}

	public static String normalize(String modId) {
		return modId == null ? "" : modId.trim().toLowerCase(Locale.ROOT);
	}

	public static boolean isGlob(String entry) {
		return entry.indexOf('*') >= 0 || entry.indexOf('?') >= 0;
	}

	public boolean isEmpty() {
		return this.exact.isEmpty() && this.globs.isEmpty();
	}

	public boolean matches(String modId) {
		if (this.exact.contains(modId)) {
			return true;
		}
		for (Pattern glob : this.globs) {
			if (glob.matcher(modId).matches()) {
				return true;
			}
		}
		return false;
	}

	public boolean matchesAny(Collection<String> modIds) {
		for (String modId : modIds) {
			if (this.matches(modId)) {
				return true;
			}
		}
		return false;
	}

	private static String globToRegex(String glob) {
		StringBuilder regex = new StringBuilder(glob.length() + 8);
		for (int i = 0; i < glob.length(); ++i) {
			char c = glob.charAt(i);
			switch (c) {
				case '*' -> regex.append(".*");
				case '?' -> regex.append('.');
				default -> {
					if (Character.isLetterOrDigit(c) || c == '_') {
						regex.append(c);
					} else {
						regex.append('\\').append(c);
					}
				}
			}
		}
		return regex.toString();
	}
}
