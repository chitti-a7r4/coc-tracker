package org.clashledger.app;

/** IDs from the village export. Each defense has three independently timed modules. */
enum CraftedDefense {
    CANDLE("103000011", "Hot Candle", R.drawable.art_103000011, 102000033,
            "Hitpoints", "Damage per Second", "Total Seconds Active"),
    HUNTER("103000012", "Hero Hunter", R.drawable.art_103000012, 102000036,
            "Hitpoints", "Damage per Second", "Poison Spell Level"),
    CATAPULT("103000013", "Cake-A-Pult", R.drawable.art_103000013, 102000039,
            "Hitpoints", "Damage per Hit", "Explosion Damage");

    final String id, title;
    final int artwork, firstModule;
    final String[] modules;

    CraftedDefense(String id, String title, int artwork, int firstModule, String... modules) {
        this.id = id;
        this.title = title;
        this.artwork = artwork;
        this.firstModule = firstModule;
        this.modules = modules;
    }

    static CraftedDefense fromPath(String path) {
        if (path == null) return null;
        for (CraftedDefense defense : values()) {
            if (path.contains(":type:" + defense.id + ":module:")) return defense;
        }
        return null;
    }

    static void resolveLabel(Upgrade upgrade) {
        CraftedDefense defense = fromPath(upgrade.id);
        if (defense == null) return;
        String generated = "Crafted defense " + defense.id + " · Item " + upgrade.itemId;
        if (!generated.equals(upgrade.name)) return;
        for (int i = 0; i < defense.modules.length; i++) {
            if (String.valueOf(defense.firstModule + i).equals(upgrade.itemId)) {
                upgrade.name = defense.title + " · " + defense.modules[i];
                return;
            }
        }
    }
}
