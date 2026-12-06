package org.NJ.hwamaihelper.mixin.client;
import org.NJ.hwamaihelper.client.LitematicaRestock;
import net.minecraft.client.Minecraft; import net.minecraft.core.BlockPos; import net.minecraft.world.item.ItemStack; import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin; import org.spongepowered.asm.mixin.Pseudo; import org.spongepowered.asm.mixin.injection.At; import org.spongepowered.asm.mixin.injection.Inject; import org.spongepowered.asm.mixin.injection.callback.CallbackInfo; import java.util.List;
@Pseudo @Mixin(targets="fi.dy.masa.litematica.util.InventoryUtils",remap=false)
public abstract class LitematicaRestockMixin {
 @Inject(method="schematicWorldPickBlock",at=@At("HEAD"),cancellable=true)
 private static void moris$restock(ItemStack stack,BlockPos pos,Level level,Minecraft mc,CallbackInfo ci){boolean handling=StackWalker.getInstance().walk(f->f.anyMatch(x->x.getClassName().contains("EasyPlaceUtils")||x.getClassName().contains("WorldUtils")));if(handling&&LitematicaRestock.requestMissing(List.of(stack),pos,"easy_place"))ci.cancel();}
}
