package com.ourmagic.client;

import java.util.List;
import com.ourmagic.client.GuideBookContent.Chapter;

/** Central volume catalog. Existing chapters remain the single source of page content. */
final class GuideVolumes {
    record Volume(String numeral, String title, List<Chapter> chapters) {
        String label() { return "Volume " + numeral + " - " + title; }
    }
    static final List<Volume> ALL = List.of(
        new Volume("I", "Foundations of Magic", chapters("Welcome", "Mana & Levels", "Wands", "Casting", "Learning", "World", "Commands & Help")),
        new Volume("II", "Arcane Equipment", chapters("Magic Energy", "Ward Core", "Ward Modules", "Machines")),
        new Volume("III", "Rituals & Realmcraft", chapters("Ritual Magic")),
        new Volume("IV", "Mastery of the Arcane", chapters("Upgrades")),
        new Volume("V", "Encyclopedia of Spells", chapters("Spellcraft", "Live Spell Examples", "Reagents", "Recipes")),
        new Volume("VI", "Applied Magic", chapters("Creation Magic", "Utility Magic"))
    );
    private static List<Chapter> chapters(String... titles) {
        return java.util.Arrays.stream(titles)
                .map(title -> GuideBookContent.CHAPTERS.stream()
                        .filter(chapter -> chapter.title().equals(title))
                        .findFirst().orElseThrow(() -> new IllegalStateException("Missing guide chapter: " + title)))
                .toList();
    }
    private GuideVolumes() {}
}
