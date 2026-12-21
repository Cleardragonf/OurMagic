package com.ourmagic.client;

import java.util.List;
import com.ourmagic.client.GuideBookContent.Chapter;
import com.ourmagic.client.GuideBookContent.Page;
import com.ourmagic.client.GuideBookContent.Visual;
import java.util.ArrayList;

/** Central volume catalog. Existing chapters remain the single source of page content. */
final class GuideVolumes {
    record Volume(String numeral, String title, List<Chapter> chapters) {
        Volume {
            var pages = new ArrayList<Page>();
            if (!numeral.equals("I")) pages.add(new Page("Volume I - Foundations of Magic", "Crafting recipe", List.of("Craft this separate handbook to read its chapters."), Visual.RECIPE, "guide_book"));
            if (!numeral.equals("II")) pages.add(new Page("Volume II - Arcane Equipment", "Crafting recipe", List.of("Craft this separate handbook to read its chapters."), Visual.RECIPE, "guide_book_2"));
            if (!numeral.equals("III")) pages.add(new Page("Volume III - Rituals & Realmcraft", "Crafting recipe", List.of("Craft this separate handbook to read its chapters."), Visual.RECIPE, "guide_book_3"));
            if (!numeral.equals("IV")) pages.add(new Page("Volume IV - Mastery of the Arcane", "Crafting recipe", List.of("Craft this separate handbook to read its chapters."), Visual.RECIPE, "guide_book_4"));
            if (!numeral.equals("V")) pages.add(new Page("Volume V - Encyclopedia of Spells", "Crafting recipe", List.of("Craft this separate handbook to read its chapters."), Visual.RECIPE, "guide_book_5"));
            if (!numeral.equals("VI")) pages.add(new Page("Volume VI - Applied Magic", "Crafting recipe", List.of("Craft this separate handbook to read its chapters."), Visual.RECIPE, "guide_book_6"));
            if (!numeral.equals("VII")) pages.add(new Page("Volume VII - Runic Metallurgy", "Crafting recipe", List.of("The dedicated crucible and metals handbook."), Visual.RECIPE, "guide_book_7"));
            var expanded = new ArrayList<>(chapters);
            expanded.add(new Chapter("Other Guide Volumes", "Craft the other handbooks", List.copyOf(pages)));
            chapters = List.copyOf(expanded);
        }
        String label() { return "Volume " + numeral + " - " + title; }
    }
    static final List<Volume> ALL = List.of(
        new Volume("I", "Foundations of Magic", chapters("Welcome", "Mana & Levels", "Wands", "Casting", "Learning", "World", "Commands & Help")),
        new Volume("II", "Arcane Equipment", chapters("Magic Energy", "Accumulators", "Blocks of Mana", "Magic Battery", "Magic Relay", "Magic Linker", "Magic Flow Converter", "Ward Core", "Ward Modules", "Machines")),
        new Volume("III", "Rituals & Realmcraft", chapters("Ritual Magic")),
        new Volume("IV", "Mastery of the Arcane", chapters("Upgrades")),
        new Volume("V", "Encyclopedia of Spells", chapters("Spellcraft", "Live Spell Examples", "Recipes")),
        new Volume("VI", "Applied Magic", chapters("Creation Magic", "Utility Magic")),
        new Volume("VII", "Runic Metallurgy", MetallurgyGuide.chapters())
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
