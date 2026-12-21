package com.ourmagic.runic;

import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/** Scriptorium study controller and physical engraving workstation. */
public final class RuneEngraverBlock extends net.minecraft.world.level.block.BaseEntityBlock {
    public RuneEngraverBlock(Properties properties){super(properties);}
    @Override public net.minecraft.world.level.block.entity.BlockEntity newBlockEntity(BlockPos p,BlockState s){return new RuneEngraverEntity(p,s);}
    @Override public net.minecraft.world.level.block.RenderShape getRenderShape(BlockState s){return net.minecraft.world.level.block.RenderShape.MODEL;}
    @Override public <T extends net.minecraft.world.level.block.entity.BlockEntity> net.minecraft.world.level.block.entity.BlockEntityTicker<T> getTicker(Level l,BlockState s,net.minecraft.world.level.block.entity.BlockEntityType<T> t){
        return l.isClientSide?null:(level,pos,state,e)->{if(e instanceof RuneEngraverEntity engraver)engraver.tickServer();};
    }
    @Override public void onRemove(BlockState s,Level l,BlockPos p,BlockState next,boolean moving){
        if(!s.is(next.getBlock())&&!l.isClientSide&&l.getBlockEntity(p) instanceof RuneEngraverEntity engraver)engraver.dropEquipment();
        super.onRemove(s,l,p,next,moving);
    }
    @Override public InteractionResult use(BlockState state,Level level,BlockPos pos,Player player,
            InteractionHand hand,BlockHitResult hit) {
        if(hand!=InteractionHand.MAIN_HAND)return InteractionResult.PASS;
        if(AsuraConstructionGuide.handle(level,pos,player,hand,AsuraConstructionGuide.Kind.ENGRAVER))return InteractionResult.sidedSuccess(level.isClientSide);
        if(player.getMainHandItem().isEmpty()&&!player.isShiftKeyDown()&&!player.getOffhandItem().is(com.ourmagic.registry.ModItems.GRIMOIRE.get())){
            if(player instanceof net.minecraft.server.level.ServerPlayer server)
                net.minecraftforge.network.NetworkHooks.openScreen(server,new net.minecraft.world.SimpleMenuProvider(
                    (id,inv,p)->new com.ourmagic.ui.RuneEngraverMenu(id,inv,pos),Component.literal("Rune Engraver")),pos);
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        return operate(state,level,pos,player,hand,hit,player.isShiftKeyDown());
    }
    public InteractionResult operate(BlockState state,Level level,BlockPos pos,Player player,InteractionHand hand,BlockHitResult hit,boolean sneak){
        if(level.getBlockEntity(pos) instanceof RuneEngraverEntity engraver&&engraver.occupied()){
            if(!level.isClientSide){
                if(engraver.active())player.displayClientMessage(Component.literal("Engraving underway"),true);
                else if(player.getMainHandItem().isEmpty())engraver.collect(player);
                else player.displayClientMessage(Component.literal("Collect the engraved equipment with an empty hand"),true);
            }
            return InteractionResult.sidedSuccess(level.isClientSide);
        }
        if(level.isClientSide && player.getMainHandItem().isEmpty() && !sneak
            &&player.getOffhandItem().is(com.ourmagic.registry.ModItems.GRIMOIRE.get())){
            net.minecraftforge.fml.DistExecutor.unsafeRunWhenOn(net.minecraftforge.api.distmarker.Dist.CLIENT,
                ()->()->com.ourmagic.client.AsuranWritingScreen.open(pos,player.getOffhandItem()));
            return InteractionResult.SUCCESS;
        }
        if(!level.isClientSide) {
            if(!(level.getBlockEntity(pos) instanceof RuneEngraverEntity engraver))return InteractionResult.CONSUME;
            var result=RunicScriptoriumPattern.validate(level,pos);
            int tier=result.complete()?result.study().tier():0;
            var held=player.getMainHandItem();
            var book=player.getOffhandItem();
            if(book.is(com.ourmagic.registry.ModItems.GRIMOIRE.get())){
                var reference=AsuranLibrary.reference(level,result,book);
                if(held.getItem() instanceof AsuranDictionaryItem){
                    if(!result.complete())player.displayClientMessage(Component.literal("A complete Scriptorium is required to transcribe dictionaries"),false);
                    else if(AsuranDictionaryItem.copyFrom(held,book)){
                        player.getInventory().setChanged();player.displayClientMessage(Component.literal("Completed personal translations copied into dictionary"),false);
                    }else player.displayClientMessage(Component.literal("No new completed personal translations to copy"),false);
                    return InteractionResult.CONSUME;
                }
                var manuscript=AsuranManuscriptItem.word(held);
                if(manuscript!=null){
                    if(tier<manuscript.tier())player.displayClientMessage(Component.literal("Translation requires Scriptorium tier "+manuscript.tier()),false);
                    else if(AsuranLanguage.study(book,manuscript)){
                        held.shrink(1);player.getInventory().setChanged();
                        player.displayClientMessage(Component.literal("Translated fragment: "+AsuranManuscriptItem.translate(book,manuscript)),false);
                    }else player.displayClientMessage(Component.literal("Already translated: "+manuscript.meaning),false);
                    return InteractionResult.CONSUME;
                }
                // Sneak with a research sample studies Asuran; ordinary click still studies symbols.
                if(sneak&&!held.isEmpty()){
                    for(var word:AsuranLanguage.Word.values())if(held.is(word.sample)){
                        if(tier<word.tier()){player.displayClientMessage(Component.literal("Asuran study requires library tier "+word.tier()),false);return InteractionResult.CONSUME;}
                        if(AsuranLanguage.study(book,word)){held.shrink(1);player.getInventory().setChanged();}
                        player.displayClientMessage(Component.literal(word.name()+" — "+word.meaning+" | Research "+com.ourmagic.magic.GrimoireKnowledge.stage(book,word.key())+"/3"),false);
                        return InteractionResult.CONSUME;
                    }
                }
                if(held.isEmpty()&&!sneak)return InteractionResult.CONSUME;
                if(RunicInscriptions.kind(held)!=null&&!sneak){
                    int batch=RunicInscriptions.kind(held)==RunicAssembly.ARROW?held.getCount():1;
                    var recipe=AsuranSpellRecipe.parse(book.getOrCreateTag().getString("SelectedAsuranRecipe")).orElse(null);
                    if(recipe!=null){
                        if(!result.complete()){player.displayClientMessage(Component.literal("Scriptorium required"),false);return InteractionResult.CONSUME;}
                        if(!com.ourmagic.magic.SpellIngredients.hasBatch(player.getInventory(),recipe.recipe(),batch)){
                            player.displayClientMessage(Component.literal("Missing complete spell ingredients: "+recipe.recipe()),false);return InteractionResult.CONSUME;
                        }
                        var engraved=held.copyWithCount(1);
                        String message=RunicInscriptions.engraveRecipe(engraved,reference,recipe,tier);
                        if(message.startsWith("Inscribed dormant ")){
                            engraver.begin(held,engraved,recipe.text(),recipe.element().color());
                            com.ourmagic.magic.SpellIngredients.consumeBatch(player.getInventory(),recipe.recipe(),batch);player.getInventory().setChanged();
                            message="Engraving started";
                        }
                        player.displayClientMessage(Component.literal(message),false);return InteractionResult.CONSUME;
                    }
                    var expression=AsuranLanguage.parse(book.getOrCreateTag().getString("SelectedAsuran")).orElse(null);
                    if(expression!=null){
                        if(!result.complete()){player.displayClientMessage(Component.literal("Scriptorium required"),false);return InteractionResult.CONSUME;}
                        if(expression.action()!=null){
                            var binding=RunicSpellBindings.resolve(expression,RunicInscriptions.kind(held));
                            if(binding==null){player.displayClientMessage(Component.literal("No compatible equipment spell"),false);return InteractionResult.CONSUME;}
                            if(!com.ourmagic.magic.SpellIngredients.hasBatch(player.getInventory(),binding.recipe(),batch)){
                                player.displayClientMessage(Component.literal("Missing original spell ingredients: "+binding.recipe()),false);return InteractionResult.CONSUME;
                            }
                            var engraved=held.copyWithCount(1);
                            String message=RunicInscriptions.engraveExpression(engraved,reference,expression.text(),tier);
                            if(message.startsWith("Inscribed dormant ")){
                                engraver.begin(held,engraved,expression.text(),expression.energyType().color());
                                com.ourmagic.magic.SpellIngredients.consumeBatch(player.getInventory(),binding.recipe(),batch);player.getInventory().setChanged();
                                message="Engraving started";
                            }
                            player.displayClientMessage(Component.literal(message),false);return InteractionResult.CONSUME;
                        }
                        int cost=expression.tier()*batch;int count=0;
                        for(var sample:player.getInventory().items)if(sample.is(expression.element().sample))count+=sample.getCount();
                        if(count<cost){player.displayClientMessage(Component.literal("Missing "+cost+" elemental engraving samples"),false);return InteractionResult.CONSUME;}
                        var engraved=held.copyWithCount(1);
                        String message=RunicInscriptions.engraveExpression(engraved,reference,expression.text(),tier);
                        if(message.startsWith("Inscribed dormant ")){
                            engraver.begin(held,engraved,expression.text(),expression.energyType().color());
                            message="Engraving started";
                            int remaining=cost;
                            for(var sample:player.getInventory().items)if(sample.is(expression.element().sample)&&remaining>0){int take=Math.min(remaining,sample.getCount());sample.shrink(take);remaining-=take;}
                            player.getInventory().setChanged();
                        }
                        player.displayClientMessage(Component.literal(message),false);return InteractionResult.CONSUME;
                    }
                }
                if(sneak&&held.isEmpty()){
                    var known=java.util.Arrays.stream(RunicRune.values()).filter(r->com.ourmagic.magic.GrimoireKnowledge.stage(book,RunicInscriptions.knowledgeKey(r))>=3).toList();
                    if(known.isEmpty())player.displayClientMessage(Component.literal("No discovered runes"),false);
                    else {
                        String old=book.getOrCreateTag().getString("SelectedRunicRune");int index=-1;
                        for(int i=0;i<known.size();i++)if(known.get(i).id.equals(old))index=i;
                        var chosen=known.get((index+1)%known.size());book.getOrCreateTag().putString("SelectedRunicRune",chosen.id);
                        player.getInventory().setChanged();player.displayClientMessage(Component.literal("Selected rune: "+chosen.id),false);
                    }
                    return InteractionResult.CONSUME;
                }
                for(var rune:RunicRune.values())if(held.is(rune.catalyst)){
                    if(tier<rune.tier&&rune.tier>1){player.displayClientMessage(Component.literal("Research requires library tier "+rune.tier),false);return InteractionResult.CONSUME;}
                    String key=RunicInscriptions.knowledgeKey(rune);
                    int old=com.ourmagic.magic.GrimoireKnowledge.stage(book,key);
                    if(old<3&&com.ourmagic.magic.GrimoireKnowledge.learn(book,key,old+1)){
                        held.shrink(1);player.getInventory().setChanged();
                        player.displayClientMessage(Component.literal("Research "+rune.id+": "+(old+1)+"/3"),false);
                    }else player.displayClientMessage(Component.literal("Rune already discovered: "+rune.id),false);
                    return InteractionResult.CONSUME;
                }
                if(RunicInscriptions.kind(held)!=null&&sneak){
                    var rune=RunicRune.byId(book.getOrCreateTag().getString("SelectedRunicRune"));
                    if(rune==null){player.displayClientMessage(Component.literal("Select a discovered rune with empty main hand"),false);return InteractionResult.CONSUME;}
                    int batch=RunicInscriptions.kind(held)==RunicAssembly.ARROW?held.getCount():1;
                    int catalysts=0;
                    for(var sample:player.getInventory().items)if(sample.is(rune.catalyst))catalysts+=sample.getCount();
                    if(catalysts<batch){player.displayClientMessage(Component.literal("Missing engraving catalyst: "+rune.catalyst.getDescription().getString()),false);return InteractionResult.CONSUME;}
                    var engraved=held.copyWithCount(1);
                    String message=RunicInscriptions.engrave(engraved,book,rune,Math.max(1,tier));
                    if(message.startsWith("Inscribed dormant ")){
                        engraver.begin(held,engraved,rune.id.toUpperCase(java.util.Locale.ROOT),rune.element.color());
                        int remaining=batch;
                        for(var sample:player.getInventory().items)if(sample.is(rune.catalyst)&&remaining>0){int take=Math.min(remaining,sample.getCount());sample.shrink(take);remaining-=take;}
                        player.getInventory().setChanged();message="Engraving started";
                    }
                    player.displayClientMessage(Component.literal(message),false);return InteractionResult.CONSUME;
                }
            }
            if(!result.complete())player.displayClientMessage(Component.literal("Standalone Rune Engraver | Optional Scriptorium: "+result.error()),false);
            else {
                var study=result.study();
                player.displayClientMessage(Component.literal("Runic Scriptorium | Tier "+study.tier()
                    +" | Workspace: "+study.volume()+" | Shelves: "+study.shelves()
                    +" | Books: "+study.occupied()+" | Magical texts: "+study.magical()),false);
                var parents=AsuraWorkshopIntegration.parents(level,pos,true);
                if(parents.size()==1)player.displayClientMessage(Component.literal("Attached Asura Workshop at "+parents.get(0).center().toShortString()),false);
            }
            {
                for(var kind:RunicAssembly.values()) {
                    if(held.is(com.ourmagic.registry.ModItems.RUNIC_EQUIPMENT.get(kind).get())&&kind.valid(held)) {
                        var stats=RunicEquipmentStats.of(kind,held);
                        player.displayClientMessage(Component.literal("Equipment rune capacity: "+stats.capacity()
                            +" | Conductivity: "+String.format(java.util.Locale.ROOT,"%.1f",stats.conductivity())),false);
                        break;
                    }
                }
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide);
    }
}
