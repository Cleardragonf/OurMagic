package com.ourmagic.client;
import java.util.List;
import com.ourmagic.client.GuideBookContent.*;
final class MetallurgyGuide {
 static List<Chapter> chapters(){return List.of(
new Chapter("Building the Crucible","Construction and inspection",List.of(new Page("First chamber","Construction and inspection",List.of("Use the Arcane Crucible controller, a sealed floor and perimeter walls with an open interior. Start with the 2 x 2 x 1 inspection preset.")),
new Page("Inspection shard","Construction and inspection",List.of("Right-click the controller with the Asuran Inspection Shard to toggle the construction preview. Face the intended interior. Sneak-click while active to cycle 2 x 2 x 1, 4 x 4 x 3 and 8 x 8 x 8 presets.")),
new Page("Capacity","Construction and inspection",List.of("Each interior block provides 1,000 mB of molten storage and one input slot, up to 512 slots. A 2 x 2 x 1 chamber has four slots and 4,000 mB.")))),
new Chapter("Heat and Smelting","Energy and input management",List.of(new Page("Magical heat","Energy and input management",List.of("Supply Fire and Arcane ME through the magic energy network. The crucible does not burn fuel or consume lava directly. Enable heating in a valid chamber.")),
new Page("Temperature ceiling","Energy and input management",List.of("Maximum temperature is 800 + 200 per heating core + 150 per stabilizer, capped at 3,500 degrees. Add cores or stabilizers for advanced alloys.")),
new Page("Smelting inputs","Energy and input management",List.of("Open the controller interface and place ore or ingots into the input inventory. Larger chambers provide more slots. Melting requires sufficient temperature, energy and free molten capacity.")),
new Page("Metal yields","Energy and input management",List.of("Raw copper, iron and gold and their normal or deepslate ores yield 288 mB each. Ingots yield 144 mB; metal blocks yield 1,296 mB. Supported runic parts can also be recovered.")))),
new Chapter("Metal Atlas","Seven molten metals",List.of(new Page("Copper and Gold","Seven molten metals",List.of("Copper melts at 500 degrees; gold at 650. Both are direct ore melts.")),
new Page("Iron and Bronze","Seven molten metals",List.of("Iron melts at 800 degrees; bronze at 950. Bronze is made with copper, iron and flint.")),
new Page("Mithril and Arcanite","Seven molten metals",List.of("Mithril requires 1,250 degrees; arcanite requires 1,500. Both require a catalyst and mixed molten metals.")),
new Page("Emberium","Seven molten metals",List.of("Emberium requires 1,800 degrees. Prepare copper, iron and blaze powder.")))),
new Chapter("Alloy Recipes","Catalyst-driven metallurgy",List.of(new Page("Bronze","Catalyst-driven metallurgy",List.of("950 degrees: 432 mB copper + 144 mB iron + flint yields 576 mB bronze.")),
new Page("Mithril","Catalyst-driven metallurgy",List.of("1,250 degrees: 288 mB iron + 144 mB gold + quartz yields 432 mB mithril.")),
new Page("Arcanite","Catalyst-driven metallurgy",List.of("1,500 degrees: 288 mB gold + 144 mB copper + amethyst shard yields 432 mB arcanite.")),
new Page("Emberium","Catalyst-driven metallurgy",List.of("1,800 degrees: 288 mB copper + 144 mB iron + blaze powder yields 432 mB emberium.")),
new Page("Making alloys","Catalyst-driven metallurgy",List.of("Insert the catalyst in its dedicated slot and use the alloy action. Keep heating enabled and provide both Fire and Arcane ME. Metal volume is conserved.")))),
new Chapter("Drains and Casting","Moving and shaping molten metal",List.of(new Page("Drain selection","Moving and shaping molten metal",List.of("Sneak-right-click the drain with an empty hand to cycle the selected metal. Place a faucet against the drain or connect via runic conduits.")),
new Page("Faucet operation","Moving and shaping molten metal",List.of("Place a casting table, basin or compatible fluid receiver directly below the faucet. Empty-hand right-click toggles pouring; redstone can also activate it.")),
new Page("Casting basin","Moving and shaping molten metal",List.of("Fill the basin with 1,296 mB of one metal to cast a block. Allow it to cool before collecting.")),
new Page("Casting table","Moving and shaping molten metal",List.of("Insert the appropriate component mold, select the metal at the drain, and open the faucet. Allow the component to cool before collecting it. Different parts require different amounts.")),
new Page("Reservoirs","Moving and shaping molten metal",List.of("Use molten reservoirs to store metal outside the crucible. A reservoir holds 16,000 mB of a single fluid.")))),
new Chapter("Troubleshooting","Common failures",List.of(new Page("No melting","Common failures",List.of("Check chamber validity, heating enabled, energy supply, melting temperature and available capacity.")),
new Page("No pouring","Common failures",List.of("Check the selected drain metal, faucet activation, receiver below, and available receiver capacity. Avoid networks connected to multiple drains.")),
new Page("No alloy","Common failures",List.of("Check exact molten amounts, catalyst, required temperature and both energy types.")))),
new Chapter("Workshop Recipes","Crafting reference",List.of(new Page("arcane crucible","Crafting recipe",List.of("Hover ingredients for details."),Visual.RECIPE,"arcane_crucible"),
new Page("asuran inspection shard","Crafting recipe",List.of("Hover ingredients for details."),Visual.RECIPE,"asuran_inspection_shard"),
new Page("arcane heating core","Crafting recipe",List.of("Hover ingredients for details."),Visual.RECIPE,"arcane_heating_core"),
new Page("runic stabilizer","Crafting recipe",List.of("Hover ingredients for details."),Visual.RECIPE,"runic_stabilizer"),
new Page("crucible drain","Crafting recipe",List.of("Hover ingredients for details."),Visual.RECIPE,"crucible_drain"),
new Page("runic faucet","Crafting recipe",List.of("Hover ingredients for details."),Visual.RECIPE,"runic_faucet"),
new Page("runic conduit","Crafting recipe",List.of("Hover ingredients for details."),Visual.RECIPE,"runic_conduit"),
new Page("molten reservoir","Crafting recipe",List.of("Hover ingredients for details."),Visual.RECIPE,"molten_reservoir"),
new Page("runic casting table","Crafting recipe",List.of("Hover ingredients for details."),Visual.RECIPE,"runic_casting_table"),
new Page("runic casting basin","Crafting recipe",List.of("Hover ingredients for details."),Visual.RECIPE,"runic_casting_basin")))
);}
}
