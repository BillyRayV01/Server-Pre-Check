package com.hexagram2021.server_precheck.server.config;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

import com.hexagram2021.server_precheck.common.ModMatcher;

/** Immutable, pre-compiled validation rules. Safe to share between login threads. */
public final class RuleSet {
	private final boolean whitelistOnly;
	private final List<String> necessaryEntries;
	private final ModMatcher necessary;
	private final ModMatcher whitelist;
	private final ModMatcher blacklist;
	private final Set<UUID> exempt;

	public RuleSet(boolean whitelistOnly, Collection<String> necessary, Collection<String> whitelist,
			Collection<String> blacklist, Collection<UUID> exempt) {
		this.whitelistOnly = whitelistOnly;
		this.necessaryEntries = necessary.stream().map(ModMatcher::normalize).filter(s -> !s.isEmpty()).distinct().toList();
		this.necessary = ModMatcher.of(this.necessaryEntries);
		this.whitelist = ModMatcher.of(whitelist);
		this.blacklist = ModMatcher.of(blacklist);
		this.exempt = Set.copyOf(exempt);
	}

	public boolean isWhitelistOnly() {
		return this.whitelistOnly;
	}

	public boolean isExempt(UUID uuid) {
		return this.exempt.contains(uuid);
	}

	/**
	 * @param clientMods normalized (lower-case) mod ids reported by the client
	 * @return everything that is wrong with the client's mod list; empty if the client may join
	 */
	public List<Mismatch> evaluate(Collection<String> clientMods) {
		Set<String> present = new TreeSet<>(clientMods);
		List<Mismatch> result = new ArrayList<>();

		for (String required : this.necessaryEntries) {
			boolean found = ModMatcher.isGlob(required)
					? ModMatcher.of(List.of(required)).matchesAny(present)
					: present.contains(required);
			if (!found) {
				result.add(new Mismatch(required, MismatchType.UNINSTALLED_BUT_SHOULD_INSTALL));
			}
		}

		for (String mod : present) {
			boolean forbidden;
			if (this.whitelistOnly) {
				// Required mods are implicitly allowed, otherwise a config could never be satisfied.
				forbidden = !this.whitelist.matches(mod) && !this.necessary.matches(mod);
			} else {
				forbidden = this.blacklist.matches(mod);
			}
			if (forbidden) {
				result.add(new Mismatch(mod, MismatchType.INSTALLED_BUT_SHOULD_NOT_INSTALL));
			}
		}
		return result;
	}
}
