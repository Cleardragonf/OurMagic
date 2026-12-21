package com.ourmagic.client;

import java.util.List;
import com.ourmagic.client.GuideBookContent.Chapter;
import com.ourmagic.client.GuideBookContent.Page;
import com.ourmagic.client.GuideBookContent.Visual;
import java.util.ArrayList;

/** Central volume catalog. Existing chapters remain the single source of page content. */
final class GuideVolumes {
    record Volume(String numeral, String title, List<Chapter> chapters) {
        String label() { return "Volume " + numeral + " - " + title; }
    }
    private static final List<Volume> BASE = List.of(
        new Volume("I", "Foundations of Magic", chapters("Welcome", "Mana & Levels", "Wands", "Casting", "Learning", "World", "Commands & Help")),
        new Volume("II", "Arcane Equipment", chapters("Magic Energy", "Accumulators", "Blocks of Mana", "Magic Battery", "Magic Relay", "Magic Linker", "Magic Flow Converter", "Ward Core", "Ward Modules", "Machines")),
        new Volume("III", "Rituals & Realmcraft", chapters("Ritual Magic")),
        new Volume("IV", "Mastery of the Arcane", chapters("Upgrades")),
        new Volume("V", "Encyclopedia of Spells", chapters("Spellcraft", "Live Spell Examples", "Recipes")),
        new Volume("VI", "Applied Magic", chapters("Creation Magic", "Utility Magic")),
        new Volume("VII", "Runic Metallurgy", MetallurgyGuide.chapters())
    );
    // Generate the library index from the catalog rather than maintaining a second list.
    static final List<Volume> ALL = java.util.stream.IntStream.range(0, BASE.size()).mapToObj(index -> {
        Volume volume=BASE.get(index);
        var pages=new ArrayList<Page>();
        for(int i=0;i<BASE.size();i++){
            if(i==index)continue;
            var other=BASE.get(i);
            pages.add(new Page(other.label(),"Crafting recipe",List.of("Craft this separate handbook to read its chapters."),Visual.RECIPE,i==0?"guide_book":"guide_book_"+(i+1)));
        }
        var expanded=new ArrayList<>(volume.chapters());
        expanded.add(new Chapter("Library Index","Explore other disciplines",List.copyOf(pages)));
        return new Volume(volume.numeral(),volume.title(),List.copyOf(expanded));
    }).toList();
    private static List<Chapter> chapters(String... titles) {
        return java.util.Arrays.stream(titles)
                .map(title -> GuideBookContent.CHAPTERS.stream()
                        .filter(chapter -> chapter.title().equals(title))
                        .findFirst().orElseThrow(() -> new IllegalStateException("Missing guide chapter: " + title)))
                .toList();
    }
    private GuideVolumes() {}
}
