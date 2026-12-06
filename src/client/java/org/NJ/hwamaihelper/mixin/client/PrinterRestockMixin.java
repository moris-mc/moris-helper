package org.NJ.hwamaihelper.mixin.client;
import org.NJ.hwamaihelper.client.LitematicaRestock; import net.minecraft.client.player.LocalPlayer; import net.minecraft.core.BlockPos; import net.minecraft.world.item.ItemStack; import org.spongepowered.asm.mixin.Mixin; import org.spongepowered.asm.mixin.Pseudo; import org.spongepowered.asm.mixin.Shadow; import org.spongepowered.asm.mixin.injection.At; import org.spongepowered.asm.mixin.injection.Inject; import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable; import java.lang.reflect.Field; import java.util.List; import java.util.Optional;
@Pseudo @Mixin(targets="me.aleksilassila.litematica.printer.guides.Guide",remap=false)
public abstract class PrinterRestockMixin {
 @Shadow protected abstract List<ItemStack> getRequiredItems();
 @Inject(method="getRequiredItem",at=@At("RETURN")) private void moris$restock(LocalPlayer player,CallbackInfoReturnable<Optional<ItemStack>> cir){
  if(cir.getReturnValue().isEmpty()){BlockPos target=targetPosition();if(target!=null)LitematicaRestock.requestMissing(getRequiredItems(),target,"printer");}
 }
 private BlockPos targetPosition(){
  try{Object state=findField(this.getClass(),"state").get(this);if(state==null)return null;Object pos=findField(state.getClass(),"blockPos").get(state);return pos instanceof BlockPos b?b:null;}
  catch(ReflectiveOperationException|RuntimeException ignored){return null;}
 }
 private static Field findField(Class<?> type,String name)throws NoSuchFieldException{for(Class<?> c=type;c!=null;c=c.getSuperclass())try{Field f=c.getDeclaredField(name);f.setAccessible(true);return f;}catch(NoSuchFieldException ignored){}throw new NoSuchFieldException(name);}
}
